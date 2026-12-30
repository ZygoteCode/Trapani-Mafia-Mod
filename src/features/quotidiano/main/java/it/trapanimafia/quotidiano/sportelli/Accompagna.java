package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An old neighbour to be taken to the post office (phase 32 [AD-7]): on the day of their letter they stand before the door with the handbag held tight. One walks slowly, takes the number, goes to the window with them, and walks them
 * home; on the way somebody very polite would like to check the banknotes. Nobody ever takes anything from them: if the player does not say so, they say it. For thanks there is something to eat and a story. Server thread.
 */
final class Accompagna implements DialogueOptions.Provider {
	enum Passo {
		ANDATA, SPORTELLO, RITORNO
	}

	/** A walk under way. */
	private static final class Giro {
		final UUID chi;
		final int casaX, casaZ;
		final Sede posta;
		final long giorno;
		Passo passo = Passo.ANDATA;
		boolean fermati, chiesto;
		int persi, parole;

		Giro(UUID chi, int casaX, int casaZ, Sede posta, long giorno) {
			this.chi = chi;
			this.casaX = casaX;
			this.casaZ = casaZ;
			this.posta = posta;
			this.giorno = giorno;
		}
	}

	private static final String T = "trapani_mafia.pensione.", KEY = "pensione/", SCONOSCIUTO = "sconosciuto/";
	/** How far from the post office whoever asks lives, how old they are at least, how often one is asked. */
	private static final int LONTANO = 280, ETA = 72, OGNI = 5;
	private static final Oggi FATTO = new Oggi("pensione_accompagnata");
	private static final Map<UUID, Giro> GIRI = new HashMap<>();
	/** Who waits before their door for whom, on a day. */
	private static final Map<UUID, UUID> ASPETTA = new HashMap<>();
	private static final Map<UUID, Sede> DOVE = new HashMap<>();

	private Accompagna() {
	}

	static void clear() {
		GIRI.clear();
		ASPETTA.clear();
		DOVE.clear();
	}

	static void register() {
		DialogueOptions.register(new Accompagna());
	}

	private static String key(ServerPlayer p) {
		return KEY + p.getUUID();
	}

	private static int[] fuori(int x, int z) {
		CityRepository.Loaded l = CityRepository.at(x, z);
		return l == null ? null : CityTerrain.doorSide(l.data(), l.index(), x, z);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		for (ServerPlayer p : city.players()) {
			Giro g = GIRI.get(p.getUUID());
			if (g != null) {
				cammina(city, p, g, day, hour);
			} else if (hour >= 8.2 && hour < 11.6 && city.getGameTime() % 100 < 20) {
				cerca(city, p, day);
			}
			UUID who = g == null ? ASPETTA.get(p.getUUID()) : null;
			if (who != null) {
				Resident r = ResidentsFeature.resident(who);
				int[] out = r == null || hour >= 11.9 || !Pensioni.oggi(r.identity().lastName(), day) ? null : fuori(r.home().doorX(), r.home().doorZ());
				if (out == null) {
					ASPETTA.remove(p.getUUID());
					Custodi.lascia(key(p));
				} else {
					int way = it.trapanimafia.armi.Largo.verso(out[0] - r.home().doorX(), out[1] - r.home().doorZ());
					CittadinoEntity e = Custodi.tieni(city, key(p), r, out[0], CityTerrain.standY(out[0], out[1]), out[1], way, null, null, Accessorio.BORSA_SPESA, null);
					if (e != null && e.distanceTo(p) < 14 && !e.speaking() && city.getGameTime() % 240 < 20) {
						e.face(p, 80);
						Vita.dice(e, "pensione.chiama." + (int) Math.floorMod(who.getLeastSignificantBits(), 3L));
					}
				}
			}
		}
	}

	/** Somebody of these streets whose letter it is today. */
	private static void cerca(ServerLevel city, ServerPlayer p, long day) {
		if (ASPETTA.containsKey(p.getUUID()) || day - FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < OGNI || ResidentsFeature.census() == null) {
			return;
		}
		Sede post = Sede.vicine(p.getX(), p.getZ(), LONTANO).stream().filter(s -> s.tipo() == Tipo.POSTA && s.ore(day).length > 0).min(Comparator.comparingDouble(s -> Math.hypot(s.x() - p.getX(), s.z() - p.getZ()))).orElse(null);
		if (post == null) {
			return;
		}
		ResidentsFeature.census().residents().stream()
				.filter(r -> r.alive && r.profession() == Profession.PENSIONATO && r.identity().age() >= ETA && r.faction.isEmpty() && Pensioni.oggi(r.identity().lastName(), day) && Math.hypot(r.home().doorX() - post.x(), r.home().doorZ() - post.z()) < LONTANO
						&& Math.hypot(r.home().doorX() - post.x(), r.home().doorZ() - post.z()) > 40 && Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ()) < 70 && Custodi.chiave(r.id()) == null)
				.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day))).ifPresent(r -> {
					ASPETTA.put(p.getUUID(), r.id());
					DOVE.put(p.getUUID(), post);
				});
	}

	private static void cammina(ServerLevel city, ServerPlayer p, Giro g, long day, double hour) {
		Resident r = ResidentsFeature.resident(g.chi);
		CittadinoEntity e = r == null ? null : Custodi.accompagna(city, key(p), p, null, null, Accessorio.BORSA_SPESA);
		if (e == null || day != g.giorno) {
			if (++g.persi > 12 || day != g.giorno) {
				GIRI.remove(p.getUUID());
				Custodi.lascia(key(p));
				Vita.scrive(p, ChatFormatting.GRAY, "pensione.perso", r == null ? "" : r.identity().firstName());
			}
			return;
		}
		g.persi = 0;
		if (e.distanceTo(p) > 12 && city.getGameTime() % 120 < 20) {
			Vita.dice(e, "pensione.piano");
		}
		switch (g.passo) {
			case ANDATA -> {
				if (Math.hypot(p.getX() - g.posta.x(), p.getZ() - g.posta.z()) < 14) {
					g.passo = Passo.SPORTELLO;
					Vita.dice(e, "pensione.arrivati");
					Vita.sotto(p, ChatFormatting.AQUA, "pensione.numero");
				} else if (!e.speaking() && city.getGameTime() % 300 < 20 && g.parole < 3) {
					Vita.dice(e, "pensione.strada." + g.parole++);
				}
			}
			case SPORTELLO -> {
				double[] open = g.posta.ore(day);
				if (open.length == 0 || hour > open[open.length - 1] + 1) { // too late: another day
					GIRI.remove(p.getUUID());
					Custodi.lascia(key(p));
					Vita.scrive(p, ChatFormatting.GRAY, "pensione.tardi", r.identity().firstName());
				}
			}
			case RITORNO -> {
				double home = Math.hypot(e.getX() - g.casaX, e.getZ() - g.casaZ), post = Math.hypot(e.getX() - g.posta.x(), e.getZ() - g.posta.z());
				if (!g.fermati && post > 26 && home > 18) {
					g.fermati = true;
					gentile(city, p, g, e);
				}
				if (g.fermati && !g.chiesto) {
					sconosciuto(city, p, e);
				}
				if (home < 5 && p.distanceTo(e) < 9) {
					aCasa(p, g, e, r, day);
				}
			}
		}
	}

	// ------------------------------------------------------------------ at the window

	/** What the page of the post office says of who has been brought. */
	static void voce(ServerPlayer p, Pagina.Penna w) {
		Giro g = GIRI.get(p.getUUID());
		Resident r = g == null || g.passo != Passo.SPORTELLO ? null : ResidentsFeature.resident(g.chi);
		if (r != null) {
			w.buono(Component.translatable(T + "sportello", r.fullName())).tasto(Component.translatable(T + "riscuoti"), AllaPosta.KIND + ":pensione");
		}
	}

	static void riscuote(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		CittadinoEntity e = g == null || g.passo != Passo.SPORTELLO ? null : ResidentsFeature.director().entityOf(g.chi);
		if (e == null || e.distanceTo(p) > 9) {
			Vita.sotto(p, ChatFormatting.GOLD, "pensione.dove");
			return;
		}
		g.passo = Passo.RITORNO;
		Vita.suona(p, QuotidianoSuoni.TIMBRO, 0.8f, 1);
		e.gesture(Gesto.SCRIVE);
		Vita.dice(e, "pensione.contato");
		Vita.scrive(p, ChatFormatting.AQUA, "pensione.a_casa");
		Pagine.chiudi(p);
		Pagine.portami(p, Component.translatable(T + "casa", e.resident().identity().firstName()), g.casaX, g.casaZ);
	}

	// ------------------------------------------------------------------ somebody very polite

	private static void sconosciuto(ServerLevel city, ServerPlayer p, CittadinoEntity e) {
		Custodi.tiene(city, SCONOSCIUTO + p.getUUID(), 3_000, r -> Custodi.ADULTI.test(r) && !r.identity().female() && r.identity().age() < 55, e.getBlockX() + 2, e.getBlockY(), e.getBlockZ() + 1, it.trapanimafia.armi.Largo.verso(-2, -1), it.trapanimafia.residents.model.Abito.ABITO_SCURO,
				null, Accessorio.BORSA_AVVOCATO, Gesto.PORGE);
	}

	private static void gentile(ServerLevel city, ServerPlayer p, Giro g, CittadinoEntity e) {
		sconosciuto(city, p, e);
		int which = (int) Math.floorMod(g.chi.getLeastSignificantBits() + g.giorno, 3L);
		Scelte.chiedi(p, Component.translatable(T + "gentile"), Component.translatable(T + "gentile." + which), List.of(
				Scelte.Opzione.esce(Component.translatable(T + "gentile.no"), q -> via(q, g, "no")),
				new Scelte.Opzione(Component.translatable(T + "gentile.112"), q -> via(q, g, "112")),
				new Scelte.Opzione(Component.translatable(T + "gentile.si"), q -> via(q, g, "si"))));
	}

	/** However one answers, the money stays in the bag. */
	private static void via(ServerPlayer p, Giro g, String how) {
		if (g.chiesto) {
			return;
		}
		g.chiesto = true;
		CittadinoEntity him = Vita.al(SCONOSCIUTO + p.getUUID()), her = ResidentsFeature.director().entityOf(g.chi);
		Vita.dice(how.equals("si") ? her : him, "pensione.gentile." + how + ".dice");
		if (him != null) {
			him.scappa(p.position(), 200);
		}
		Custodi.lascia(SCONOSCIUTO + p.getUUID());
		Vita.scrive(p, how.equals("si") ? ChatFormatting.GOLD : ChatFormatting.GREEN, "pensione.gentile." + how + ".fine");
	}

	private static void aCasa(ServerPlayer p, Giro g, CittadinoEntity e, Resident r, long day) {
		GIRI.remove(p.getUUID());
		FATTO.put(p.getUUID(), day);
		Vita.affetto(p, r, 9);
		e.gesture(Gesto.ABBRACCIA);
		int story = (int) Math.floorMod(CityHash.mix(g.chi.getMostSignificantBits() ^ day), 4L);
		Vita.dice(e, "pensione.grazie." + story);
		ItemStack sweet = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cassatella")), 2);
		if (!p.getInventory().add(sweet)) {
			p.drop(sweet, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		Vita.scrive(p, ChatFormatting.GREEN, "pensione.fine", r.identity().firstName());
		it.trapanimafia.core.TrapaniScheduler.later(120, server -> Custodi.lascia(KEY + p.getUUID()));
	}

	// ------------------------------------------------------------------ before the door

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(ASPETTA.get(p.getUUID())) && !GIRI.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("pensione/andiamo", Component.translatable(T + "opzione.andiamo"), 1));
			out.add(new DialogueOptions.Option("pensione/perche", Component.translatable(T + "opzione.perche"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("pensione/") || !r.id().equals(ASPETTA.get(p.getUUID()))) {
			return null;
		}
		if (id.equals("pensione/perche")) {
			return DialogueOptions.Reply.of(Spoken.key(T + "perche", String.valueOf(Pensioni.iniziale(r.identity().lastName()))));
		}
		Sede post = DOVE.get(p.getUUID());
		ASPETTA.remove(p.getUUID());
		GIRI.put(p.getUUID(), new Giro(r.id(), r.home().doorX(), r.home().doorZ(), post, Vita.giorno(p)));
		Pagine.portami(p, Tipo.POSTA.nome(), post.x(), post.z());
		return new DialogueOptions.Reply(Spoken.key(T + "andiamo"), true);
	}
}
