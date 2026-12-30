package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.signals.Incroci;
import it.trapanimafia.world.signals.Incroci.Incrocio;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The traffic officers at the crossings without lights ({@link Incroci}, P-18), on working days when everybody goes to work, to school and home: cap, white gloves, paddle; who sees his front or
 * his back waits, who sees his side goes, and before each change he blows the whistle. The traffic does as he says ({@link #stops}).
 */
public final class Vigili {
	/** The hours of the crossings. */
	private static final double[][] HOURS = {{7.6, 9.2}, {12.6, 14.1}, {17.6, 19.4}};
	private static final Map<UUID, Incrocio> AT = new HashMap<>();
	private static long shift = Long.MIN_VALUE;
	private static Object of;
	/** The crossings where the officer is really there, in the middle. */
	private static List<Incrocio> held = List.of();
	/** The crossings whose officer a player has relieved, and who goes where a player directs: the main street, the other, nobody (phase 19 [UL-44]). */
	private static final java.util.Set<Incrocio> RELIEVED = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private static final Map<Incrocio, java.util.Optional<Boolean>> DIRECTED = new java.util.concurrent.ConcurrentHashMap<>();

	private Vigili() {
	}

	static void register() {
		Programme.register(Vigili::duty);
		Premises.open(Vigili::place);
		it.trapanimafia.world.Preparativi.aggiungi("incroci", city -> Incroci.of(city.data(), city.index()));
	}

	/** Whether the officers are at the crossings. */
	public static boolean hours(long day, double hour) {
		if (CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || DailyEvents.feast(day)) {
			return false;
		}
		for (double[] h : HOURS) {
			if (hour >= h[0] && hour < h[1]) {
				return true;
			}
		}
		return false;
	}

	/** The crossing of an officer now, or null. */
	public static Incrocio crossing(UUID officer) {
		return AT.get(officer);
	}

	/** A player takes the place of the officer at a crossing, who goes off it. */
	public static void relieve(Incrocio c) {
		RELIEVED.add(c);
	}

	/** Who goes at a crossing a player directs: the main street (true), the other (false), nobody (null). */
	public static void direct(Incrocio c, Boolean go) {
		DIRECTED.put(c, java.util.Optional.ofNullable(go));
	}

	/** Nobody in the middle for a moment: the traffic does as at any other crossing. */
	public static void leave(Incrocio c) {
		DIRECTED.remove(c);
	}

	/** The crossing back to its officer. */
	public static void back(Incrocio c) {
		DIRECTED.remove(c);
		RELIEVED.remove(c);
	}

	private static List<Incrocio> crossings() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : Incroci.of(city.data(), city.index());
	}

	private static void choose(long day) {
		var census = ResidentsFeature.census();
		if (census == null || census == of && shift == day) {
			return;
		}
		of = census;
		shift = day;
		AT.clear();
		List<Resident> officers = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.VIGILE).sorted(java.util.Comparator.comparing(Resident::id)).toList();
		List<Incrocio> where = crossings();
		for (int k = 0; k < where.size() && k < officers.size(); k++) {
			AT.put(officers.get((int) Math.floorMod(k + day, (long) officers.size())).id(), where.get(k));
		}
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() != Profession.VIGILE || !hours(day, hour)) {
			return null;
		}
		choose(day);
		Incrocio at = AT.get(r.id());
		return at == null || RELIEVED.contains(at) ? null : new Programme.Duty(Activity.WORK, at.x(), at.z());
	}

	private static Premises.Place place(int x, int z) {
		for (Incrocio c : crossings()) {
			if (c.x() == x && c.z() == z) {
				return new Premises.Place(0, List.of(new Premises.Spot(x, CityTerrain.streetY(x, z) + 1, z, 0, false)), List.of());
			}
		}
		return null;
	}

	/** Whether an officer makes a driver at (x, z) going that way wait. */
	public static boolean stops(ServerLevel level, double x, double z, double fx, double fz) {
		for (Map.Entry<Incrocio, java.util.Optional<Boolean>> d : DIRECTED.entrySet()) {
			if (d.getKey().stops(x, z, fx, fz, d.getValue().orElse(null))) {
				return true;
			}
		}
		for (Incrocio c : held) {
			if (c.stops(x, z, fx, fz, level.getGameTime() / 20)) {
				return true;
			}
		}
		return false;
	}

	/** Once a second: turned to those who wait, the arm up for them and the other one calling those who go. */
	static void tick(ServerLevel city) {
		List<Incrocio> now = new java.util.ArrayList<>();
		long second = city.getGameTime() / 20;
		for (Map.Entry<UUID, Incrocio> at : AT.entrySet()) {
			CittadinoEntity e = ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(at.getKey());
			if (e == null) {
				continue;
			}
			Incrocio c = at.getValue();
			boolean there = !RELIEVED.contains(c) && e.activity() == Activity.WORK && e.inPlace() && Math.hypot(e.getX() - c.x() - 0.5, e.getZ() - c.z() - 0.5) < 1.5;
			if (!there) {
				if (e.occasion() == Abito.VIGILE) {
					CitizenAccessories.release(e);
				}
				continue;
			}
			now.add(c);
			CitizenAccessories.part(e, Abito.VIGILE, Accessorio.BERRETTO_VIGILE, Accessorio.PALETTA_VIGILE, null, null);
			Boolean main = c.mainGoes(second), next = c.mainGoes(second + Incroci.CHANGE);
			// he faces the street that waits: the other one while the main goes
			boolean mainWaits = main != null ? !main : next != null && !next;
			double fx = mainWaits ? c.ax() : -c.az(), fz = mainWaits ? c.az() : c.ax();
			e.turn((float) (Mth.atan2(-fx, fz) * Mth.RAD_TO_DEG), 30);
			long step = Math.floorMod(second + c.x() * 7L + c.z() * 3L, (long) Incroci.PHASE);
			if (step == 0) {
				e.gesture(Gesto.FISCHIA);
				city.playSound(null, e.blockPosition(), it.trapanimafia.personaggi.PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 0.9f, 1.0f);
			} else if (step == 1) {
				e.gesture(Gesto.ALT);
			} else if (step == 5 || step == 9) {
				e.gesture(Gesto.AVANTI);
			}
		}
		held = List.copyOf(now);
	}

	static void clear() {
		AT.clear();
		RELIEVED.clear();
		DIRECTED.clear();
		held = List.of();
		shift = Long.MIN_VALUE;
		of = null;
	}
}
