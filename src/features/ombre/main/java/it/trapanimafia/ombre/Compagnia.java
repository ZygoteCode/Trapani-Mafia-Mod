package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.Comitiva;
import it.trapanimafia.ombre.Catalogo.Sostanza;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.ombre.Serata.No;
import it.trapanimafia.ombre.Serata.Offerte;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The evening itself (phase 30 [DD-7]): one of those one is out with, or one of a group on the sea front, comes up and speaks low. One says no in one of three ways, and is liked more for it; where one may, one says yes. Whoever has said yes is
 * looked for, by the same person, wherever they are. Nobody who is not of age is ever near. Server thread.
 */
final class Compagnia {
	private static final String T = PaginaSerata.T;
	/** How far they come from; how far one can walk away while they speak; how long they wait. */
	private static final double GRUPPO = 18, LASCIA = 14;
	private static final int SALGONO = 420, ASPETTANO = 1_800, BIMBI = 12;

	private enum Passo {
		ARRIVA, PARLA, ASPETTA, DETTO
	}

	private static final class Incontro {
		final UUID chi;
		final String nome;
		final boolean cercato;
		final int frase;
		final String cosa;
		Passo passo = Passo.ARRIVA;
		long quando;
		No detto;

		Incontro(Resident r, boolean wanted, int phrase, String what, long now) {
			chi = r.id();
			nome = r.identity().firstName();
			cercato = wanted;
			frase = phrase;
			cosa = what;
			quando = now;
		}
	}

	private static final Map<UUID, Incontro> ORA = new HashMap<>();

	private Compagnia() {
	}

	static void clear() {
		ORA.clear();
	}

	static void register() {
		Custodi.veduta("ombre", 64, 12);
		Pagine.register("serata", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Incontro i = ORA.get(p.getUUID());
				if (i == null || i.passo == Passo.ARRIVA) {
					return null;
				}
				return i.detto == null ? PaginaSerata.offerta(i.nome, i.frase, i.cercato, nome(i.cosa)) : PaginaSerata.dopo(i.nome, i.detto, Taccuino.offerte(p).detti());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Incontro i = ORA.get(p.getUUID());
				if (i == null || i.detto != null || i.passo == Passo.ARRIVA) {
					return;
				}
				if (action.startsWith("no/")) {
					for (No n : No.values()) {
						if (action.endsWith("/" + n.id())) {
							no(p, i, n);
						}
					}
				} else if (action.equals("si")) {
					si(p, i);
				}
			}
		});
	}

	/** The name of the thing where one may say yes to it. */
	private static String nome(String what) {
		Sostanza s = Regole.permesso(Cosa.USO) ? Catalogo.di(what) : null;
		return s == null ? null : s.nome();
	}

	private static CittadinoEntity entita(UUID who) {
		return ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(who);
	}

	private static void dice(CittadinoEntity c, String key, int ticks) {
		Spoken.key(T + key).aloud(c, ticks);
	}

	// ------------------------------------------------------------------ by the clock

	/** Every second, for each player of the town. */
	static void tick(ServerPlayer p, ServerLevel city) {
		long now = city.getGameTime();
		Incontro i = ORA.get(p.getUUID());
		if (i != null) {
			if (!segue(p, i, now)) {
				ORA.remove(p.getUUID());
				CittadinoEntity c = entita(i.chi);
				if (c != null) {
					c.stopFollowing();
				}
			}
			return;
		}
		if (!Regole.permesso(Cosa.INCONTRI) || p.isCreative() || p.isSpectator() || Taccuino.comunita(p).dentro()) { // out there nobody comes looking for one
			return;
		}
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		Offerte o = Taccuino.offerte(p);
		Stato s = Ombre.di(p);
		boolean wanted = Regole.permesso(Cosa.USO) && Serata.cercato(o, s, day);
		if (o.ultima() == day || !Serata.ora(day, hour, wanted) || !Serata.tocca(p.getUUID(), day, Serata.quanto(o, s, day) >> (Taccuino.programma(p).patto() == Programma.STRADA ? 1 : 0)) || hour < Serata.quando(p.getUUID(), day, wanted) || s.fase(Ombre.ora(p)).storto() || !fuori(p, city)) {
			return;
		}
		if (Serata.vietato(CityRepository.ready(p.getBlockX(), p.getBlockZ()), p.getX(), p.getZ()) || !vicini(p, city, BIMBI).stream().allMatch(c -> c.resident().identity().age() >= 18)) {
			return;
		}
		CittadinoEntity c = wanted ? conoscente(p, city, o.chi()) : amico(p, city);
		if (c == null) {
			return;
		}
		List<Sostanza> all = Catalogo.tutte();
		long seed = CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 0x51ED27L);
		Incontro one = new Incontro(c.resident(), wanted, (int) Math.floorMod(seed >>> 7, 997L), all.isEmpty() ? "" : all.get((int) Math.floorMod(seed >>> 21, (long) all.size())).id(), now);
		ORA.put(p.getUUID(), one);
		c.follow(p, 1.05, SALGONO);
	}

	private static boolean fuori(ServerPlayer p, ServerLevel city) {
		return p.level().dimension() == TrapaniWorld.LEVEL && p.getVehicle() == null && city.canSeeSky(p.blockPosition().above());
	}

	/** Those who are near, and who they are is known. */
	private static List<CittadinoEntity> vicini(ServerPlayer p, ServerLevel city, double reach) {
		return city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(reach, 5, reach), c -> c.resident() != null && !c.isRemoved());
	}

	/** One of those one is out with; or one of a group: at least three people of age about, out for the evening. */
	private static CittadinoEntity amico(ServerPlayer p, ServerLevel city) {
		for (UUID id : Comitiva.con(p)) {
			CittadinoEntity c = entita(id);
			if (c != null && c.resident() != null && Serata.adatto(c.resident()) && c.distanceTo(p) < GRUPPO) {
				return c;
			}
		}
		List<CittadinoEntity> group = vicini(p, city, GRUPPO).stream().filter(c -> c.activity() == Activity.PASSEGGIATA && Serata.adatto(c.resident()) && Custodi.chiave(c.resident().id()) == null).toList();
		return group.size() < 3 ? null : group.stream().max(Comparator.comparingInt((CittadinoEntity c) -> {
			Resident.Relation rel = c.resident().relationOrNull(p.getUUID());
			return rel == null ? 0 : rel.affinity;
		}).thenComparingDouble(c -> -c.distanceTo(p))).orElse(null);
	}

	/** Whoever it was the last time: they are about, or they come round a corner, behind one's back. */
	private static CittadinoEntity conoscente(ServerPlayer p, ServerLevel city, String who) {
		Resident r;
		try {
			r = ResidentsFeature.resident(UUID.fromString(who));
		} catch (IllegalArgumentException e) {
			return null;
		}
		if (r == null || !Serata.adatto(r)) {
			return null;
		}
		CittadinoEntity c = entita(r.id());
		if (c != null) {
			return c.distanceTo(p) < 40 ? c : null;
		}
		double a = Math.toRadians(p.getYRot());
		List<int[]> at = Largo.di(p.getBlockX() + (int) Math.round(Math.sin(a) * 12), p.getBlockZ() - (int) Math.round(Math.cos(a) * 12), 1, 7, Largo.mondo(city));
		if (at.isEmpty()) {
			return null;
		}
		int[] w = at.getFirst();
		String key = "ombre/" + p.getUUID().toString().substring(0, 8);
		c = Custodi.tieni(city, key, r, w[0], w[1], w[2], w[3], null, null, null, null);
		if (c != null) {
			Custodi.lascia(key); // from here on they go on their own legs
		}
		return c;
	}

	/** @return whether it goes on */
	private static boolean segue(ServerPlayer p, Incontro i, long now) {
		CittadinoEntity c = entita(i.chi);
		if (c == null || c.isRemoved() || c.level() != p.level()) {
			return false;
		}
		long gone = now - i.quando;
		switch (i.passo) {
			case ARRIVA -> {
				if (gone > SALGONO) {
					return false; // another time: nobody has said anything yet
				}
				if (c.distanceTo(p) < 3.4) {
					c.stopFollowing();
					c.face(p, 200);
					dice(c, i.cercato ? "vieni_ancora" : "vieni", 60);
					i.passo = Passo.PARLA;
					i.quando = now;
					Taccuino.salva(p, Taccuino.offerte(p).offre(i.chi.toString(), Ombre.giorno(p)));
				}
			}
			case PARLA -> {
				if (gone >= 50) {
					i.passo = Passo.ASPETTA;
					i.quando = now;
					Pagine.mostra(p, "serata:");
				}
			}
			case ASPETTA -> {
				if (gone > ASPETTANO || c.distanceTo(p) > LASCIA) {
					dice(c, "niente", 60);
					Pagine.chiudi(p);
					return false;
				}
				c.face(p, 60);
			}
			case DETTO -> {
				return gone < 400 && c.distanceTo(p) < LASCIA;
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ what one says

	private static void no(ServerPlayer p, Incontro i, No how) {
		i.detto = how;
		i.passo = Passo.DETTO;
		i.quando = p.level().getGameTime();
		Ombre.salva(p, Ombre.di(p).rifiuta());
		Taccuino.salva(p, Taccuino.offerte(p).dettoNo(how));
		CittadinoEntity c = entita(i.chi);
		Resident r = ResidentsFeature.resident(i.chi);
		if (r != null) {
			Resident.Relation rel = r.relation(p.getUUID());
			rel.knowsName = true;
			rel.changeTrust(how == No.SINCERO ? 5 : 3);
			rel.changeAffinity(how == No.IRONICO ? 4 : how == No.SINCERO ? 3 : 1);
			rel.remember("ombre_no");
		}
		if (c != null) {
			c.face(p, 100);
			dice(c, "risposta." + how.id(), 90);
			for (CittadinoEntity o : vicini(p, (ServerLevel) p.level(), 8)) {
				if (!o.resident().id().equals(i.chi) && Serata.adatto(o.resident())) {
					o.resident().relation(p.getUUID()).changeAffinity(1);
				}
			}
		}
		ResidentsFeature.markDirty();
	}

	private static void si(ServerPlayer p, Incontro i) {
		Sostanza what = Regole.permesso(Cosa.USO) ? Catalogo.di(i.cosa) : null;
		if (what == null) {
			return;
		}
		ORA.remove(p.getUUID());
		Taccuino.salva(p, Taccuino.offerte(p).dettoSi());
		Pagine.chiudi(p);
		p.closeContainer();
		// those who were there have seen it, and are sorry
		for (CittadinoEntity o : vicini(p, (ServerLevel) p.level(), 10)) {
			if (!o.resident().id().equals(i.chi)) {
				o.resident().relation(p.getUUID()).changeAffinity(-3);
			}
		}
		ResidentsFeature.markDirty();
		Ombre.si(p, what);
	}

	/** For the tests of the game, and for who wants to see it now: somebody near comes up. @return whether there was anybody */
	static boolean prova(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel city) || ORA.containsKey(p.getUUID()) || !Regole.permesso(Cosa.INCONTRI)) {
			return false;
		}
		CittadinoEntity c = vicini(p, city, 30).stream().filter(o -> Serata.adatto(o.resident())).min(Comparator.comparingDouble(o -> o.distanceTo(p))).orElse(null);
		if (c == null) {
			return false;
		}
		List<Sostanza> all = Catalogo.tutte();
		ORA.put(p.getUUID(), new Incontro(c.resident(), false, p.getRandom().nextInt(997), all.isEmpty() ? "" : all.get(p.getRandom().nextInt(all.size())).id(), city.getGameTime()));
		c.follow(p, 1.05, SALGONO);
		return true;
	}
}
