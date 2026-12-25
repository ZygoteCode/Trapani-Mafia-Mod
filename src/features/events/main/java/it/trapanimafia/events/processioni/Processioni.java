package it.trapanimafia.events.processioni;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.Closures;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The processions in the streets: {@link Corteo} says where each vara is, here they are put where somebody sees them, with the people who carry them, always
 * the same ones for the same group, and those who walk before with the banner, the drums, the candles. During the solemn ones nobody jokes and the
 * organisations ask for nothing. No sacred image: covered shapes on real vare (docs/EVENTS.md).
 */
public final class Processioni {
	/** From how far one sees a vara come, and beyond how far it is taken away. */
	private static final double SIGHT = 92, GONE = 112;
	/** Who carries is there only near the players; farther off the model has its own figures. */
	private static final double PEOPLE = 52, NOBODY = 68;
	private static final int MANNED_AT_MOST = 3;
	/** A slow march for the feasts: note-block pitches (0-24), sixteen beats and a rest. */
	private static final int[] MARCH = {12, 12, 16, 19, 17, 16, 14, 12, 11, 12, 14, 16, 14, 12, 11, 7};

	private static final Map<Rito, Corso> RUNNING = new HashMap<>();
	/** The day on which each was last seen to its end, or stopped by hand. */
	private static final Map<Rito, Long> DONE = new HashMap<>();

	private Processioni() {
	}

	/** Who takes part in a vara, always the same: the men under the poles, who gives the orders, who walks before it. */
	private static final class Squadra {
		final List<UUID> bearers = new ArrayList<>(), before = new ArrayList<>(), others = new ArrayList<>();
		boolean here;
		final Map<VaraEntity.Fila, VaraEntity> rows = new EnumMap<>(VaraEntity.Fila.class);
	}

	/** A procession that is out. */
	private static final class Corso {
		final Rito rito;
		final long day;
		/** The clock at which a forced one left, or the least number. */
		final long forced;
		final Corteo corteo;
		final List<Squadra> squadre = new ArrayList<>();
		final Map<Integer, VaraEntity> vare = new HashMap<>();
		final double[] height;
		final Set<String> told = new HashSet<>();
		double last = Double.NaN;

		Corso(Rito rito, long day, long forced, Corteo corteo) {
			this.rito = rito;
			this.day = day;
			this.forced = forced;
			this.corteo = corteo;
			height = new double[corteo.vare().size()];
			java.util.Arrays.fill(height, Double.NaN);
		}

		double hour(long clock) {
			return forced != Long.MIN_VALUE ? rito.orario.leaves() + (clock - forced) / 1000.0 : (clock + 6000) / 1000.0 - day * 24.0;
		}
	}

	// ------------------------------------------------------------------ out and back

	/** Sends one out now, whatever the day is. */
	public static boolean start(ServerLevel city, Rito rito) {
		return begin(city, rito, it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime()), city.getOverworldClockTime());
	}

	private static boolean begin(ServerLevel city, Rito rito, long day, long forced) {
		CityRepository.Loaded loaded = rito.paese == null ? CityRepository.get() : null;
		if (loaded == null && rito.paese == null || RUNNING.containsKey(rito)) {
			return false;
		}
		Percorso percorso = Percorso.of(loaded, rito.itinerary());
		if (percorso == null) {
			TrapaniMafiaMod.LOGGER.warn("Processione {}: percorso non trovato", rito);
			DONE.put(rito, day);
			return false;
		}
		Corteo corteo = new Corteo(percorso, rito.orario, rito.gruppi, g -> loaded == null ? List.of() : percorso.saluti(loaded, g.botteghe, rito == Rito.MISTERI ? 3 : 4));
		Corso c = new Corso(rito, day, forced, corteo);
		people(c);
		if (rito.paese != null && c.squadre.getFirst().bearers.size() < 6) {
			return false; // the people of the town are not there yet: in a moment
		}
		RUNNING.put(rito, c);
		double hour = c.hour(city.getOverworldClockTime());
		corteo.place(hour);
		TrapaniMafiaMod.LOGGER.info("Processione {}: in strada alle {}, percorso di {} blocchi", rito, String.format(java.util.Locale.ROOT, "%.1f", hour), Math.round(percorso.length()));
		if (hour < rito.orario.leaves() + 0.5) {
			double[] at = percorso.point(6, 0);
			city.playSound(null, at[0], CityTerrain.streetStandY(at[0], at[1]) + 8, at[1], SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 4f, 0.8f);
			for (ServerPlayer p : city.players()) {
				if (rito.paese != null) {
					if (Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 2_500) {
						p.sendSystemMessage(rito.patronale() ? Component.translatable("trapani_mafia.event.patrono.announce", rito.paese.nome(), rito.paese.patrono().nome()) : Component.translatable("trapani_mafia.event." + rito.key() + ".announce"));
					}
					continue;
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.event." + rito.key() + ".announce" + (rito == Rito.MISTERI && Rito.collegio() ? "_collegio" : "")));
			}
		}
		return true;
	}

	/** Puts one back in church at once. */
	public static void stop(ServerLevel city, Rito rito) {
		Corso c = RUNNING.remove(rito);
		if (c == null) {
			return;
		}
		for (int k = 0; k < c.squadre.size(); k++) {
			dismiss(c, k);
		}
		c.vare.values().forEach(v -> v.discard());
		c.vare.clear();
		DONE.put(rito, c.day);
		if (RUNNING.isEmpty()) {
			Closures.passing(Set.of());
		}
		Folla.clear();
		TrapaniMafiaMod.LOGGER.info("Processione {}: rientrata", rito);
	}

	public static void stopAll(ServerLevel city) {
		for (Rito r : List.copyOf(RUNNING.keySet())) {
			stop(city, r);
		}
	}

	/** Forgets everything: another world. */
	public static void clear() {
		RUNNING.clear();
		DONE.clear();
		Closures.passing(Set.of());
		Folla.clear();
		Affacciati.clear();
	}

	public static boolean running(Rito rito) {
		return RUNNING.containsKey(rito);
	}

	/** Whether a solemn one is in the streets: no moment for jokes. */
	public static boolean mourning() {
		for (Rito r : RUNNING.keySet()) {
			if (r.mourning()) {
				return true;
			}
		}
		return false;
	}

	/** The procession as it is now, or null. */
	public static Corteo corteo(Rito rito) {
		Corso c = RUNNING.get(rito);
		return c == null ? null : c.corteo;
	}

	/** The vara of that number, if somebody is there to see it. */
	public static VaraEntity vara(Rito rito, int number) {
		Corso c = RUNNING.get(rito);
		return c == null ? null : c.vare.get(number);
	}

	/** How many people of the town are carrying or walking with a procession now. */
	public static int people(Rito rito) {
		Corso c = RUNNING.get(rito);
		int n = 0;
		if (c != null) {
			for (VaraEntity v : c.vare.values()) {
				n += v.getPassengers().size();
			}
			for (Squadra s : c.squadre) {
				for (VaraEntity v : s.rows.values()) {
					n += v.getPassengers().size();
				}
			}
		}
		return n;
	}

	static Map<Rito, Corteo> all() {
		Map<Rito, Corteo> out = new HashMap<>();
		RUNNING.forEach((r, c) -> out.put(r, c.corteo));
		return out;
	}

	/** Who has a part in the procession of a group, or an empty list: "u nostru gruppu". */
	public static List<UUID> ceto(Rito rito, int number) {
		Corso c = RUNNING.get(rito);
		return c == null || number >= c.squadre.size() ? List.of() : List.copyOf(c.squadre.get(number).bearers);
	}

	// ------------------------------------------------------------------ the people of each group

	private static void people(Corso c) {
		double[] door = c.corteo.percorso().point(0, 0);
		String town = c.rito.paese == null ? null : c.rito.paese.id();
		for (Squadre.Squadra of : town == null ? Squadre.of(ResidentsFeature.census(), c.rito) : Squadre.of(Paesani.neighbours(door[0], door[1], c.rito.patronale() ? 1_600 : 6_500, r -> town.equals(Paesani.town(r.id())), c.rito.patronale() ? 500 : 900), c.rito)) {
			Squadra s = new Squadra();
			s.bearers.addAll(of.bearers());
			s.before.addAll(of.before());
			s.others.addAll(of.others());
			c.squadre.add(s);
		}
	}

	// ------------------------------------------------------------------ tick by tick

	public static void tick(ServerLevel city) {
		long now = city.getGameTime(), clock = city.getOverworldClockTime();
		if (now % 20 == 3) {
			schedule(city, clock);
		}
		for (Corso c : List.copyOf(RUNNING.values())) {
			tick(city, c, now, clock);
		}
		if (now % 40 == 9 && !RUNNING.isEmpty()) {
			streets();
		}
		if (now % 20 == 13 && (!RUNNING.isEmpty() || Affacciati.out() > 0)) {
			List<VaraEntity> near = new ArrayList<>();
			for (Corso c : RUNNING.values()) {
				for (VaraEntity v : c.rito.paese != null ? List.<VaraEntity>of() : c.vare.values()) { // the balconies are those of the city
					if (nearest(city, v.getX(), v.getZ()) < PEOPLE) {
						near.add(v);
					}
				}
			}
			Affacciati.tick(city, near);
		}
	}

	private static void schedule(ServerLevel city, long clock) {
		long day = it.trapanimafia.core.CityCalendar.day(clock);
		List<Rito> all = new ArrayList<>(Rito.values());
		for (Rito r : Rito.deiPaesi()) {
			if (r.on(day)) { // only where somebody is there to see it
				double[] door = Percorso.of(null, r.itinerary()).point(0, 0);
				if (nearest(city, door[0], door[1]) < 1_500) {
					all.add(r);
				}
			}
		}
		for (Rito r : all) {
			if (RUNNING.containsKey(r)) {
				continue;
			}
			for (long d = day; d >= day - 2; d--) {
				double hour = (clock + 6000) / 1000.0 - d * 24.0;
				if (r.on(d) && hour >= r.orario.leaves() && hour < r.orario.over(r.gruppi.size()) + 0.2 && DONE.getOrDefault(r, Long.MIN_VALUE) != d && !city.players().isEmpty()) {
					begin(city, r, d, Long.MIN_VALUE);
					break;
				}
			}
		}
	}

	private static double nearest(ServerLevel city, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		}
		return best;
	}

	private static void tick(ServerLevel city, Corso c, long now, long clock) {
		double hour = c.hour(clock);
		if (!Double.isNaN(c.last) && Math.abs(hour - c.last) > 0.2) {
			c.corteo.place(hour); // the clock has jumped
		}
		c.last = hour;
		c.corteo.tick(hour, now, (x, z) -> nearest(city, x, z) < SIGHT);
		Percorso way = c.corteo.percorso();
		List<int[]> near = new ArrayList<>();
		for (Corteo.Vara v : c.corteo.vare()) {
			int k = v.number();
			double[] at = way.point(v.way(), 0);
			double far = v.out() ? nearest(city, at[0], at[1]) : Double.MAX_VALUE;
			VaraEntity e = c.vare.get(k);
			if (far > (e == null ? SIGHT : GONE)) {
				if (e != null) {
					dismiss(c, k);
					e.discard();
					c.vare.remove(k);
					c.height[k] = Double.NaN;
				}
				continue;
			}
			if (e == null || e.isRemoved()) {
				e = make(city, at);
				if (e == null) {
					continue;
				}
				e.group(v.gruppo);
				c.vare.put(k, e);
			}
			float yaw = way.yaw(v.way());
			if (v.greets() != null) {
				Percorso.Saluto to = v.greets();
				float towards = (float) Math.toDegrees(Math.atan2(-(to.x() + 0.5 - at[0]), to.z() + 0.5 - at[1]));
				yaw += Mth.wrapDegrees(towards - yaw) * (float) v.turned() * 0.8f;
			}
			double y = CityTerrain.surfaceY(city, at[0], at[1]);
			c.height[k] = Double.isNaN(c.height[k]) ? y : c.height[k] + (y - c.height[k]) * 0.15;
			// it turns as slowly as those who carry it can step round
			e.keep(at[0], c.height[k], at[1], e.tickCount < 2 ? yaw : Mth.approachDegrees(e.getYRot(), yaw, 2.4f));
			boolean going = v.stato() == Corteo.Stato.PASSO || v.stato() == Corteo.Stato.VUTATA;
			e.state(v.lifted(), going, v.manned());
			rows(city, c, k, v, going);
			heard(city, c, v, e, now);
			near.add(new int[] {k, (int) far});
		}
		if (now % 10 == 4) {
			near.sort(Comparator.comparingInt(n -> n[1]));
			for (int i = 0; i < near.size(); i++) {
				int k = near.get(i)[0], far = near.get(i)[1];
				Squadra s = c.squadre.get(k);
				if (!s.here && far < PEOPLE && i < MANNED_AT_MOST) {
					s.here = true;
				} else if (s.here && (far > NOBODY || i > MANNED_AT_MOST)) {
					dismiss(c, k);
				}
				if (s.here) {
					gather(city, c, k);
				}
			}
			tell(city, c);
			whisper(city, c, now);
		}
		if (c.corteo.over() && hour > c.rito.orario.leaves() + 0.5) {
			stop(city, c.rito);
		}
	}

	private static VaraEntity make(ServerLevel city, double[] at) {
		VaraEntity e = EventsFeature.VARA.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.snapTo(at[0], CityTerrain.streetStandY(at[0], at[1]), at[1], 0f, 0f);
		return city.addFreshEntity(e) ? e : null;
	}

	/** How far before the vara, or behind it, each row walks. */
	private static double before(VaraEntity.Fila f, Gruppo g) {
		return switch (f) {
			case CERI -> 7.2;
			case TAMBURI -> 10.6;
			case STENDARDO -> 13;
			case FUNI -> 8.2;
			case FIATI -> g.cart() ? -5.2 : -6;
			case CASSA -> -9.2;
		};
	}

	private static List<VaraEntity.Fila> walking(Corso c, int k) {
		Gruppo g = c.rito.gruppi.get(k);
		List<VaraEntity.Fila> out = new ArrayList<>();
		out.add(g.cart() ? VaraEntity.Fila.FUNI : VaraEntity.Fila.CERI);
		if (!g.mourning() && g != Gruppo.RISORTO) {
			out.add(VaraEntity.Fila.FIATI);
			out.add(VaraEntity.Fila.CASSA);
		} else if (k == 0) {
			out.add(VaraEntity.Fila.TAMBURI);
			out.add(VaraEntity.Fila.STENDARDO);
		}
		return out;
	}

	/** The rows that walk with a vara keep their distance along the way, round the corners too. */
	private static void rows(ServerLevel city, Corso c, int k, Corteo.Vara v, boolean going) {
		Squadra s = c.squadre.get(k);
		Percorso way = c.corteo.percorso();
		for (Map.Entry<VaraEntity.Fila, VaraEntity> row : s.rows.entrySet()) {
			double w = Math.clamp(v.way() + before(row.getKey(), v.gruppo), 0.5, way.length() - 0.5);
			double[] at = way.point(w, 0);
			VaraEntity e = row.getValue();
			double y = CityTerrain.surfaceY(city, at[0], at[1]);
			e.keep(at[0], Math.abs(e.getY() - y) > 2 ? y : e.getY() + (y - e.getY()) * 0.2, at[1], way.yaw(w));
			e.state(going, going, true);
		}
	}

	// ------------------------------------------------------------------ who is there

	private static CittadinoEntity bring(ServerLevel city, UUID id, VaraEntity to) {
		CittadinoEntity e = ResidentsFeature.director().entityOf(id);
		if (e != null && e.getVehicle() == to) {
			return e;
		}
		Resident r = ResidentsFeature.resident(id);
		if (r == null || !r.alive) {
			return null;
		}
		if (e == null) {
			e = ResidentsFeature.director().materializeAt(city, r, to.blockPosition(), 1200);
		}
		if (e == null) {
			return null;
		}
		e.standUp();
		e.getNavigation().stop();
		return e.startRiding(to, true, true) ? e : null;
	}

	/** Brings whoever is missing, and dresses them: one at a time, as they come out of the side streets. */
	private static void gather(ServerLevel city, Corso c, int k) {
		Squadra s = c.squadre.get(k);
		VaraEntity vara = c.vare.get(k);
		Corteo.Vara v = c.corteo.vare().get(k);
		Gruppo g = v.gruppo;
		int brought = 0;
		for (int i = 0; i < s.bearers.size(); i++) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(s.bearers.get(i));
			if (e == null || e.getVehicle() != vara) {
				// in order, or the places would change: who is not there yet waits for those before
				if (vara.getPassengers().size() != i || brought++ >= 4) {
					break;
				}
				e = bring(city, s.bearers.get(i), vara);
				if (e == null) {
					s.bearers.remove(i);
					break;
				}
			}
			e.pinnedUntil = city.getGameTime() + 400;
			boolean boss = i == VaraEntity.CAPORALE;
			CitizenAccessories.part(e, boss ? Abito.ABITO_SCURO : g.mourning() ? Abito.MASSARO : Abito.PROCESSIONANTE, boss || !g.mourning() ? null : Accessorio.COPPOLA, boss ? Accessorio.CIACCULA : null, null,
					boss ? null : !v.manned() ? Gesto.BRACCIA_CONSERTE : g.cart() ? null : i % 2 == 0 ? Gesto.ASTA_SINISTRA : Gesto.ASTA_DESTRA);
		}
		int before = 0, others = 0;
		for (VaraEntity.Fila f : walking(c, k)) {
			VaraEntity row = s.rows.get(f);
			if (row == null || row.isRemoved()) {
				row = make(city, c.corteo.percorso().point(Math.max(0.5, v.way() + before(f, g)), 0));
				if (row == null) {
					continue;
				}
				row.row(f);
				s.rows.put(f, row);
			}
			boolean first = f == VaraEntity.Fila.CERI || f == VaraEntity.Fila.FUNI;
			List<UUID> from = first ? s.before : s.others;
			int at = first ? before : others;
			for (int i = 0; i < f.people() && at + i < from.size(); i++) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(from.get(at + i));
				if (e == null || e.getVehicle() != row) {
					if (row.getPassengers().size() != i || brought++ >= 6) {
						break;
					}
					e = bring(city, from.get(at + i), row);
					if (e == null) {
						from.remove(at + i);
						break;
					}
				}
				e.pinnedUntil = city.getGameTime() + 400;
				dress(e, f, i, v.stato() == Corteo.Stato.PASSO);
			}
			if (first) {
				before += f.people();
			} else {
				others += f.people();
			}
		}
	}

	private static void dress(CittadinoEntity e, VaraEntity.Fila f, int i, boolean going) {
		switch (f) {
			case CERI -> CitizenAccessories.part(e, Abito.PROCESSIONANTE, null, Accessorio.CERO, null, Gesto.CERO);
			case STENDARDO -> CitizenAccessories.part(e, Abito.PROCESSIONANTE, null, Accessorio.STENDARDO, null, Gesto.STENDARDO);
			case TAMBURI -> CitizenAccessories.part(e, Abito.PROCESSIONANTE, null, Accessorio.BACCHETTA, Accessorio.TAMBURO, going ? Gesto.TAMBURO : null);
			case FUNI -> CitizenAccessories.part(e, Abito.CIVILE, null, null, null, Gesto.IN_SPALLA);
			case FIATI -> {
				boolean trumpet = i % 3 == 1;
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, trumpet ? Accessorio.TROMBA : Accessorio.CLARINETTO, null, !going ? null : trumpet ? Gesto.TROMBA : Gesto.CLARINETTO);
			}
			case CASSA -> {
				boolean big = i == 0;
				CitizenAccessories.part(e, Abito.BANDISTA, Accessorio.BERRETTO_BANDA, big ? Accessorio.MAZZA : Accessorio.BACCHETTA, big ? Accessorio.GRANCASSA : Accessorio.TAMBURO, !going ? null : big ? Gesto.GRANCASSA : Gesto.TAMBURO);
			}
		}
	}

	/** Who was with a vara goes home on foot. */
	private static void dismiss(Corso c, int k) {
		Squadra s = c.squadre.get(k);
		s.here = false;
		for (List<UUID> some : List.of(s.bearers, s.before, s.others)) {
			for (UUID id : some) {
				CittadinoEntity e = ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(id);
				if (e != null && e.getVehicle() instanceof VaraEntity) {
					e.stopRiding();
					e.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(e);
				}
			}
		}
		s.rows.values().forEach(VaraEntity::discard);
		s.rows.clear();
	}

	// ------------------------------------------------------------------ what one hears and reads

	/** The basin of the fishing boats, before which the patron of who goes to sea stops. */
	private static final int[] BOATS = {-1262, 236};

	/** Santu Patri before the boats: they answer with their horns, a wreath goes on the water for who did not come back, and when he leaves the fireworks. */
	private static void blessing(ServerLevel city, Corteo.Vara v, long now) {
		var r = city.getRandom();
		if (v.stato() == Corteo.Stato.RIPOSO) {
			if (now % 46 == 0 && r.nextInt(3) != 0) {
				double x = BOATS[0] + r.nextInt(110) - 55, z = BOATS[1] + r.nextInt(60) - 30;
				city.playSound(null, x, CityTerrain.streetStandY(BOATS[0], BOATS[1]) + 2, z, EventsFeature.TROMBA, SoundSource.AMBIENT, 6f, 0.86f + r.nextFloat() * 0.3f);
			}
		} else if (v.way() > 1 && now % 9 == 0 && city.getOverworldClockTime() % 24000 > 13_500 && city.getOverworldClockTime() % 24000 < 14_100) {
			EventsFeature.launchFirework(city, BOATS);
		}
	}

	private static void heard(ServerLevel city, Corso c, Corteo.Vara v, VaraEntity e, long now) {
		if (v.gruppo == Gruppo.PAOLA) {
			blessing(city, v, now);
		}
		Corteo.Segno segno = v.segno();
		if (segno != null) {
			city.playSound(null, e.getX(), e.getY() + 1.6, e.getZ(), EventsFeature.CIACCULA, SoundSource.RECORDS, 2.2f, segno == Corteo.Segno.AISATA ? 1.06f : 0.96f);
			if (e.getPassengers().size() > VaraEntity.CAPORALE && e.getPassengers().get(VaraEntity.CAPORALE) instanceof CittadinoEntity boss) {
				boss.gesture(Gesto.CIACCULA);
			}
		}
		if (v.stato() != Corteo.Stato.PASSO) {
			return;
		}
		if (v.gruppo.mourning()) {
			// only the drums, muffled: a stroke to a step, and now and then a roll; the marches of the bands are not reproduced
			if (v.number() == 0 || v.number() % 5 == 0) {
				int beat = (int) (now % (VaraEntity.SWAY * 4L));
				double[] at = c.corteo.percorso().point(v.way() + (v.number() == 0 ? 10.6 : 7), 0);
				if (beat % (VaraEntity.SWAY / 2) == 0) {
					city.playSound(null, at[0], e.getY() + 1, at[1], EventsFeature.TAMBURO, SoundSource.RECORDS, beat % VaraEntity.SWAY == 0 ? 1.7f : 1.0f, beat % VaraEntity.SWAY == 0 ? 0.94f : 1.02f);
				} else if (beat == VaraEntity.SWAY * 4 - 14) {
					city.playSound(null, at[0], e.getY() + 1, at[1], EventsFeature.RULLO, SoundSource.RECORDS, 1.1f, 1f);
				}
			}
		} else if (v.gruppo != Gruppo.RISORTO && now % 10 == 0) {
			int beat = (int) ((now / 10) % (MARCH.length + 4));
			if (beat < MARCH.length) {
				double[] at = c.corteo.percorso().point(v.way() - 6.5, 0);
				city.playSound(null, at[0], e.getY() + 1, at[1], SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 1.6f, (float) Math.pow(2.0, (MARCH[beat] - 12) / 12.0));
				if (beat % 4 == 0) {
					city.playSound(null, at[0], e.getY() + 1, at[1], SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.RECORDS, 1.4f, 1f);
				}
			}
		}
	}

	/** Tells each player, the first time they have it before them, what a vara is and who carries it; and the shopkeeper it turns to bows. */
	private static void tell(ServerLevel city, Corso c) {
		for (Map.Entry<Integer, VaraEntity> entry : c.vare.entrySet()) {
			VaraEntity e = entry.getValue();
			Gruppo g = c.rito.gruppi.get(entry.getKey());
			for (ServerPlayer p : city.players()) {
				if (p.distanceToSqr(e) < 15 * 15 && c.told.add(p.getUUID() + g.key())) {
					p.sendOverlayMessage(c.rito.patronale() ? Component.translatable("trapani_mafia.vara.patrono", c.rito.paese.patrono().nome(), c.rito.paese.nome()) : Component.translatable("trapani_mafia.vara." + g.key()).append(" · ").append(Component.translatable(c.rito.paese != null ? "trapani_mafia.vara.di_erice" : "trapani_mafia.ceto." + g.key())));
				}
			}
			Corteo.Vara v = c.corteo.vare().get(entry.getKey());
			Percorso.Saluto to = v.greets();
			if (to != null && v.turned() > 0.9 && c.told.add("grazie" + g.key() + (int) to.way())) {
				thanks(city, v.gruppo, to, e);
			}
		}
	}

	/** Now and then somebody who watches says something under their breath: not who carries, who has no breath for it. */
	private static void whisper(ServerLevel city, Corso c, long now) {
		if (now % 120 != 34 || c.vare.isEmpty()) {
			return;
		}
		List<VaraEntity> there = List.copyOf(c.vare.values());
		VaraEntity e = there.get((int) (now / 120 % there.size()));
		for (CittadinoEntity who : city.getEntitiesOfClass(CittadinoEntity.class, e.getBoundingBox().inflate(13), w -> !w.isPassenger() && w.occasion() == null && !w.speaking() && w.resident() != null)) {
			if (who.getRandom().nextInt(3) == 0) {
				who.face(e, 120);
				Dialogue.say(who, who.resident(), null, c.rito.patronale() ? "patrono_spettatore" : c.rito.paese != null ? "erice_spettatore" : c.rito == Rito.PAOLA ? "paola_spettatore" : c.rito == Rito.ALBERTO ? "alberto_spettatore" : c.rito == Rito.RISORTO ? "risorto_spettatore" : c.rito.mourning() ? "misteri_spettatore" : "madonna_spettatore", null);
				return;
			}
		}
	}

	/** Whoever keeps that shop is at the door, and thanks with a bow: the vara has turned to them. */
	private static void thanks(ServerLevel city, Gruppo g, Percorso.Saluto to, VaraEntity vara) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return;
		}
		Resident keeper = null;
		double best = 60;
		for (Resident r : census.residents()) {
			double d = !r.alive || !r.work().hasPlace() ? Double.MAX_VALUE : Math.hypot(r.work().x() - to.x(), r.work().z() - to.z());
			if (d < best && r.identity().age() >= 18) {
				best = d;
				keeper = r;
			}
		}
		if (keeper == null) {
			return;
		}
		double dx = vara.getX() - to.x() - 0.5, dz = vara.getZ() - to.z() - 0.5, d = Math.max(1, Math.hypot(dx, dz));
		CittadinoEntity e = ResidentsFeature.director().materializeAt(city, keeper, BlockPos.containing(vara.getX() - dx / d * Math.min(4.5, d), vara.getY(), vara.getZ() - dz / d * Math.min(4.5, d)), 240);
		if (e != null) {
			e.face(vara, 200);
			e.gesture(Gesto.INCHINO);
		}
	}

	// ------------------------------------------------------------------ the streets

	/** No car drives into a procession: the legs of the streets where it is going by are closed for the traffic. */
	private static void streets() {
		CityRepository.Loaded city = CityRepository.get();
		Set<Long> legs = new HashSet<>();
		if (city != null) {
			CityData data = city.data();
			for (Corso c : RUNNING.values()) {
				for (VaraEntity v : c.rito.paese != null ? List.<VaraEntity>of() : c.vare.values()) {
					int x = v.getBlockX(), z = v.getBlockZ(), reach = 24;
					for (int ri : city.index().roads(x - reach, z - reach, x + reach, z + reach)) {
						Polyline2 l = data.roads().get(ri).line();
						for (int i = 1; i < l.size(); i++) {
							if (near(l.x(i - 1) / 10.0, l.z(i - 1) / 10.0, l.x(i) / 10.0, l.z(i) / 10.0, x, z) < reach) {
								legs.add(Closures.key(ri, i - 1));
							}
						}
					}
				}
			}
		}
		Closures.passing(legs);
	}

	private static double near(double ax, double az, double bx, double bz, double x, double z) {
		double dx = bx - ax, dz = bz - az, l = dx * dx + dz * dz, t = l == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / l, 0, 1);
		return Math.hypot(ax + dx * t - x, az + dz * t - z);
	}
}
