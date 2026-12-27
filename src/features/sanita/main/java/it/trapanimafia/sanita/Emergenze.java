package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Those of the town who are unwell in the street (phase 27 [OS-17, OS-18, OS-30, OS-31]): the cases of the day, when their hour comes. Near a player one sees who it is, who stops, who telephones; anybody
 * may call the 118 before them. Far from everybody an ambulance goes out all the same, and for a while it is not at its post. Server thread.
 */
final class Emergenze {
	/** One of them: who, with what, where. */
	record Una(UUID chi, String condizione, double x, double z) {
	}

	/** Somebody unwell before the eyes of a player. */
	static final class Scena {
		final String id, tipo, condizione;
		final UUID chi;
		final int x, y, z;
		final long da;
		final boolean ambulanza, aTerra;
		BarellaEntity letto;
		Soccorso soccorso;
		boolean chiamato, finita;
		UUID aiuto;
		int detto;

		Scena(String id, String tipo, String condition, UUID who, int[] at, boolean called, long now) {
			this.id = id;
			this.tipo = tipo;
			this.condizione = condition;
			this.chi = who;
			this.x = at[0];
			this.y = at[1];
			this.z = at[2];
			this.ambulanza = called;
			this.aTerra = Condizione.di(condition).aTerra();
			this.da = now;
		}

		String chiave() {
			return "casi/" + id;
		}
	}

	/** How near a case must be for one to see it; after how many ticks each thing happens. */
	private static final double VEDE = 125;
	private static final int PARLA = 50, RISPONDE = 130, TELEFONA = 420, SI_ALZA = 700;
	private static final Map<UUID, Scena> APERTE = new HashMap<>();
	/** The cases of the day already dealt with. */
	private static final Set<String> VISTI = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private Emergenze() {
	}

	static void clear() {
		APERTE.clear();
		VISTI.clear();
		giorno = Long.MIN_VALUE;
	}

	/** What is going on with somebody, or null. */
	static Scena di(UUID who) {
		return APERTE.get(who);
	}

	/** The nearest one to a player that nobody has called for yet, or null. */
	static Una presso(ServerPlayer p, double within) {
		return APERTE.values().stream().filter(s -> !s.chiamato && !s.finita && Math.hypot(s.x - p.getX(), s.z - p.getZ()) < within).min(Comparator.comparingDouble(s -> Math.hypot(s.x - p.getX(), s.z - p.getZ())))
				.map(s -> new Una(s.chi, s.condizione, s.x + 0.5, s.z + 0.5)).orElse(null);
	}

	/** Somebody has called for them. */
	static Soccorso chiama(ServerLevel city, Una one, UUID caller) {
		Scena s = APERTE.get(one.chi());
		Soccorso out = Soccorsi.chiama(city, one.chi(), false, caller, one.condizione(), one.x(), one.z(), s == null || s.aTerra);
		if (out != null && s != null) {
			s.chiamato = true;
			s.soccorso = out;
			if (caller != null && city.getPlayerByUUID(caller) instanceof ServerPlayer p) {
				s.aiuto = caller;
				if (Malori.sa.test(p)) {
					out.chiara();
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ the hour comes

	/** Every second. */
	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			VISTI.clear();
		}
		for (Caso c : GeneratoreCasi.giorno(day)) {
			if (c.ora() > hour) {
				break;
			}
			if (hour - c.ora() < 0.5 && VISTI.add(c.id())) {
				succede(city, c, day, hour);
			}
		}
		for (Iterator<Scena> i = APERTE.values().iterator(); i.hasNext(); ) {
			Scena s = i.next();
			if (va(city, s)) {
				Volontari.congeda(s.chiave());
				if (s.letto != null) {
					s.letto.discard();
				}
				i.remove();
			}
		}
	}

	private static void succede(ServerLevel city, Caso c, long day, double hour) {
		if (c.eta0() >= 16 || c.tipo().equals("mare")) { // a child who is ill is never a show: their family takes them there
			for (ServerPlayer p : city.players()) {
				Comuni.Profilo here = Comuni.at(p.getX(), p.getZ());
				if (here == null || !here.id().equals(c.comune()) || p.isSpectator() || !APERTE.isEmpty()) {
					continue;
				}
				int[] at = dove(city, c, p);
				if (at != null && Math.hypot(at[0] - p.getX(), at[2] - p.getZ()) < VEDE && apre(city, c, at)) {
					return;
				}
			}
		}
		if (c.ambulanza()) {
			Uscite.parte(city, c, day, hour);
		}
	}

	/** Where it is seen: on the pavement near the place; on the beach, the stretch nearest to who looks. {x, y, z}, or null. */
	private static int[] dove(ServerLevel city, Caso c, ServerPlayer p) {
		int x = c.x(), z = c.z();
		if (c.dove().equals("spiaggia")) {
			List<Lidi.Stretch> all = Lidi.note(p.getBlockX(), p.getBlockZ());
			Lidi.Stretch s = all == null || !Lidi.bathing(c.giorno()) ? null : all.stream().filter(o -> Math.hypot(o.x - p.getX(), o.z - p.getZ()) < 110).min(Comparator.comparingDouble(o -> Math.hypot(o.x - p.getX(), o.z - p.getZ()))).orElse(null);
			if (s == null) {
				return null;
			}
			x = s.post != null ? s.post.x() + 2 : s.x;
			z = s.post != null ? s.post.z() + 1 : s.z;
		} else if (Math.hypot(x - p.getX(), z - p.getZ()) > VEDE + 40) {
			return null;
		}
		return suolo(city, x, z);
	}

	/** The nearest free column where somebody stands, some blocks about. */
	static int[] suolo(ServerLevel city, int x, int z) {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		for (int r = 0; r <= 26 && data != null; r++) {
			for (int k = 0; k < Math.max(1, r * 6); k++) {
				double a = Math.PI * 2 * k / Math.max(1, r * 6);
				int px = x + (int) Math.round(Math.cos(a) * r), pz = z + (int) Math.round(Math.sin(a) * r);
				if (city.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null || !Posto.libero(data, px, pz) || CityTerrain.built(data.data(), data.index(), px, pz)) {
					continue;
				}
				BlockPos at = new BlockPos(px, (int) Math.round(CityTerrain.surfaceY(city, px + 0.5, pz + 0.5)), pz);
				if (city.getBlockState(at).getCollisionShape(city, at).isEmpty() && city.getFluidState(at).isEmpty() && city.getBlockState(at.above()).isAir()) {
					return new int[] {px, at.getY(), pz};
				}
			}
		}
		return null;
	}

	/** Who it is: somebody who lives about there, of the right age, always the same for the same case. */
	private static Resident chi(Caso c, int x, int z) {
		List<Resident> near = Paesani.neighbours(x, z, c.dove().equals("spiaggia") ? 5_000 : 900, r -> r.identity().age() >= Math.max(18, c.eta0()) && r.identity().age() <= Math.max(26, c.eta1()) && (!c.donna() || r.identity().female() && r.family().spouse() != null) && r.faction.isEmpty()
				&& !r.profession().lawEnforcement() && Ricoveri.di(r.id()) == null && Turni.ruolo(r.id()) == null, 40);
		return near.stream().min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ c.seme()))).orElse(null);
	}

	private static boolean apre(ServerLevel city, Caso c, int[] at) {
		Resident r = chi(c, at[0], at[2]);
		return r != null && apre(city, c.id(), c.tipo(), c.condizione(), r, at, c.ambulanza());
	}

	/** Somebody is unwell there, now. */
	static boolean apre(ServerLevel city, String id, String kind, String condition, Resident r, int[] at, boolean called) {
		if (Condizione.di(condition) == null || APERTE.containsKey(r.id())) {
			return false;
		}
		CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
		if (e != null && (e.isPassenger() || e.occasion() != null)) {
			return false;
		}
		if (e == null || e.distanceToSqr(at[0] + 0.5, at[1], at[2] + 0.5) > 26 * 26) {
			e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(at[0], at[1], at[2]), 1_200);
		}
		if (e == null) {
			return false;
		}
		Scena s = new Scena(id, kind, condition, r.id(), e.distanceToSqr(at[0] + 0.5, at[1], at[2] + 0.5) < 9 ? at : new int[] {e.getBlockX(), e.getBlockY(), e.getBlockZ()}, called, city.getGameTime());
		APERTE.put(r.id(), s);
		e.setTarget(s.x, s.z, r.activity, 0);
		if (kind.equals("scooter")) { // the moped on its side, the helmet beside it
			int[] beside = suolo(city, s.x + 2, s.z + 1);
			if (beside != null) {
				Motorino.mette(city, beside[0], beside[1], beside[2], s.chiave());
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ how it goes

	/** @return whether it is over */
	private static boolean va(ServerLevel city, Scena s) {
		long now = city.getGameTime(), gone = now - s.da;
		CittadinoEntity e = ResidentsFeature.director().entityOf(s.chi);
		if (s.soccorso != null) {
			boolean theirs = s.soccorso.fase.ordinal() >= Intervento.Fase.CARICO.ordinal();
			if (theirs || !Soccorsi.ATTIVI.contains(s.soccorso)) { // in the hands of the crew
				Motorino.leva(city, s.chiave());
				return true;
			}
		}
		if (s.finita || e == null || gone > 6_000 || city.getNearestPlayer(s.x, s.y, s.z, 190, false) == null) {
			Motorino.leva(city, s.chiave());
			return true;
		}
		e.pinnedUntil = Math.max(e.pinnedUntil, now + 200);
		if (s.aTerra) {
			if (s.letto == null || s.letto.isRemoved()) {
				s.letto = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
				if (s.letto != null) {
					s.letto.snapTo(s.x + 0.5, s.y, s.z + 0.5, Math.floorMod(s.chi.hashCode(), 360), 0);
					s.letto.come(BarellaEntity.Come.TERRA);
					city.addFreshEntity(s.letto);
				}
			}
			if (s.letto != null) {
				s.letto.resta();
				if (e.getVehicle() != s.letto) {
					e.startRiding(s.letto, true, true);
				}
			}
		} else {
			CitizenAccessories.part(e, null, null, null, null, s.tipo.equals("caldo") ? Gesto.SVENTOLA : Gesto.GINOCCHIA);
			if (e.distanceToSqr(s.x + 0.5, s.y, s.z + 0.5) > 6) {
				e.setTarget(s.x, s.z, e.activity(), 0);
			}
		}
		boolean calls = s.ambulanza && !s.chiamato && gone > TELEFONA - 80;
		Volontari.tiene(city, s.chiave(), s.x + 1, s.z + 1, 2, true, (o, k) -> {
			if (o == e) {
				return;
			}
			int tx = s.x + (k == 0 ? 1 : -1), tz = s.z + (k == 0 ? 1 : 2);
			if (o.distanceToSqr(tx + 0.5, o.getY(), tz + 0.5) > 5) {
				o.setTarget(tx, tz, o.activity(), 0);
			}
			CitizenAccessories.part(o, null, null, null, null, k == 0 && calls ? Gesto.TELEFONO : k == 0 && gone < 300 ? Gesto.PORGE : Gesto.BRACCIA_CONSERTE);
			o.getLookControl().setLookAt(s.x + 0.5, s.y + (s.aTerra ? 0.3 : 1.4), s.z + 0.5);
		});
		if (gone > PARLA && s.detto == 0) {
			s.detto = 1;
			if (!s.aTerra) {
				dice(e, "trapani_mafia.casi." + s.tipo + "." + Math.floorMod(s.chi.hashCode(), 2));
			}
		}
		CittadinoEntity first = Volontari.chi(s.chiave()).stream().map(id -> ResidentsFeature.director().entityOf(id)).filter(o -> o != null && o != e).findFirst().orElse(null);
		if (gone > RISPONDE && s.detto == 1) {
			s.detto = 2;
			if (first != null) {
				dice(first, "trapani_mafia.casi.passante." + (s.aTerra ? "terra." : "") + Math.floorMod(s.chi.hashCode() >> 3, 3));
			}
		}
		if (s.ambulanza && !s.chiamato && gone > TELEFONA) {
			if (chiama(city, new Una(s.chi, s.condizione, s.x + 0.5, s.z + 0.5), first == null ? null : first.residentId()) != null && first != null) {
				dice(first, "trapani_mafia.sanita.passante." + Math.floorMod(s.chi.hashCode(), 3));
			}
		}
		if (!s.ambulanza && !s.chiamato && gone > SI_ALZA) { // it was nothing much: somebody takes them to have it looked at
			dice(e, "trapani_mafia.casi.meglio." + Math.floorMod(s.chi.hashCode(), 3));
			s.finita = true;
			Presidio to = Presidio.vicino(s.x, s.z, "generale");
			if (to != null && !Condizione.di(s.condizione).segno().isEmpty()) {
				Ricoveri.entra(city.getServer(), s.chi, s.condizione, to.id(), s.aiuto);
			}
			CitizenAccessories.release(e);
			e.pinnedUntil = now + 100;
		}
		return false;
	}

	/** Somebody has brought them some water, or stayed by: for a light thing it is enough. */
	static void acqua(ServerPlayer p, Scena s) {
		s.aiuto = p.getUUID();
	}

	static void dice(CittadinoEntity e, String key) {
		e.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 100);
	}

	/** Whoever has got a knock in a crash with a player: they sit down a moment, and somebody has a look at them. */
	static void ferito(ServerLevel city, UUID who, double x, double z) {
		Resident r = ResidentsFeature.resident(who);
		int[] at = suolo(city, (int) Math.floor(x), (int) Math.floor(z));
		if (r != null && at != null) {
			apre(city, "incidente/" + city.getGameTime(), "incidente", "botta", r, at, true);
		}
	}
}
