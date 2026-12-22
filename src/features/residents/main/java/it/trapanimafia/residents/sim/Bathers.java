package it.trapanimafia.residents.sim;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who goes to the beach in summer (E-59…E-63): a household goes together, on one of the stretches of sand not far from home, in the
 * morning until it is too hot or in the afternoon when it is no longer; on a Sunday half the town, on the other days the children,
 * the students and who does not work. A young person watches over each lido from the lifeguard's chair. Server thread only.
 */
final class Bathers {
	/** How far one goes for a swim. */
	private static final double REACH = 4200;
	private static Census of;
	private static int size = -1;
	private static List<Lidi.Stretch> stretches = List.of();
	/** Who works on the sand of the city, and where: at the lifeguard's chair, behind the cart of the granita. */
	private static final Map<UUID, int[]> GUARDS = new HashMap<>();

	private Bathers() {
	}

	private static void read(Census census) {
		List<Lidi.Stretch> all = Lidi.all();
		if (census == of && census.size() == size && all == stretches) {
			return;
		}
		of = census;
		size = census.size();
		stretches = all;
		GUARDS.clear();
		List<Resident> young = new ArrayList<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (r.alive && age >= 18 && age < 34 && (r.profession() == Profession.STUDENTE || r.profession() == Profession.DISOCCUPATO)) {
				young.add(r);
			}
		}
		young.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ 0xBA9L)));
		int n = 0;
		for (Lidi.Stretch s : all) {
			if (s.post != null && n < young.size()) {
				GUARDS.put(young.get(n++).id(), new int[] {s.x, s.z});
			}
			if (s.carretto != null && n < young.size()) {
				GUARDS.put(young.get(n++).id(), new int[] {s.carretto.x(), s.carretto.z()});
			}
		}
	}

	/** Who watches over the lidi of the towns, for each square of the people of the province; made when its beaches are known. */
	private static final Map<Paesani.Gente, Map<UUID, int[]>> GUARDIE = new java.util.WeakHashMap<>();

	private static Map<UUID, int[]> guardie(Paesani.Gente g, List<Lidi.Stretch> all) {
		return GUARDIE.computeIfAbsent(g, k -> {
			Map<UUID, int[]> out = new HashMap<>();
			for (Lidi.Stretch s : all) {
				if (s.post != null) {
					take(out, k.census(), s.x, s.z, 34);
				}
				if (s.carretto != null) {
					take(out, k.census(), s.carretto.x(), s.carretto.z(), 62);
				}
			}
			return out;
		});
	}

	/** Gives a place to the one without a job who lives nearest and is not too old for it. */
	private static void take(Map<UUID, int[]> out, Census census, int x, int z, int old) {
		Resident best = null;
		double least = REACH;
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			double far = Math.hypot(r.home().doorX() - x, r.home().doorZ() - z);
			if (far < least && r.alive && age >= 18 && age < old && (r.profession() == Profession.STUDENTE && age < 34 || r.profession() == Profession.DISOCCUPATO) && !out.containsKey(r.id())) {
				least = far;
				best = r;
			}
		}
		if (best != null) {
			out.put(best.id(), new int[] {x, z});
		}
	}

	/** What the beach asks of somebody of the towns of the province (phase 20 [PV-18]), or null: as in the city, on the sand of their own square. */
	static Programme.Duty paesano(Paesani.Gente g, Resident r, long day, double hour) {
		if (g == null || hour < 8.8 || hour >= 19.4 || !Lidi.bathing(day)) {
			return null;
		}
		List<Lidi.Stretch> all = Lidi.note(r.home().doorX(), r.home().doorZ());
		if (all == null || all.isEmpty()) {
			return null;
		}
		int[] place = guardie(g, all).get(r.id());
		return place != null ? hour >= 9 && hour < 19 ? new Programme.Duty(Activity.WORK, place[0], place[1]) : null : swim(all, r, day, hour);
	}

	/** The stretch a household likes: the nearer ones more often, the lidi with their many places more than a corner of the free beach. */
	static Lidi.Stretch likes(List<Lidi.Stretch> stretches, double x, double z, long h) {
		double all = 0;
		double[] worth = new double[stretches.size()];
		for (int k = 0; k < worth.length; k++) {
			Lidi.Stretch s = stretches.get(k);
			double far = Math.hypot(s.x - x, s.z - z);
			worth[k] = far > REACH ? 0 : s.umbrellas() * (1.15 - far / REACH);
			all += worth[k];
		}
		double at = Math.floorMod(h, 10_000L) / 10_000.0 * all;
		for (int k = 0; k < worth.length; k++) {
			at -= worth[k];
			if (at < 0) {
				return stretches.get(k);
			}
		}
		return null;
	}

	/** What the beach asks of somebody now, or null. */
	static Programme.Duty duty(Census census, Resident r, long day, double hour) {
		if (hour < 8.8 || hour >= 19.4 || !Lidi.bathing(day)) {
			return null;
		}
		read(census);
		int[] guard = GUARDS.get(r.id());
		if (guard != null) {
			return hour >= 9 && hour < 19 ? new Programme.Duty(Activity.WORK, guard[0], guard[1]) : null;
		}
		return swim(stretches, r, day, hour);
	}

	private static Programme.Duty swim(List<Lidi.Stretch> stretches, Resident r, long day, double hour) {
		boolean free = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day);
		int keen = switch (r.profession()) {
			case STUDENTE -> free ? 62 : 46;
			case DISOCCUPATO, CASALINGO -> free ? 55 : 30;
			case PENSIONATO -> free ? 26 : 16;
			case PESCATORE, PANETTIERE, MEDICO, POLIZIOTTO, CARABINIERE, GUARDIA_COSTIERA, BARISTA, PRETE -> 0;
			default -> r.identity().age() < 18 ? free ? 62 : 46 : free ? 48 : 0;
		};
		if (r.identity().age() < 3 || keen == 0) {
			return null;
		}
		// the same for who lives together: whether they go, when and where; each goes if they like it
		long h = CityHash.mix(r.home().doorX() * 73_856_093L ^ r.home().doorZ() * 19_349_663L ^ r.home().household() * 83_492_791L ^ day * 7L);
		if (Math.floorMod(h >>> 8, 100L) >= (free ? 78 : 62) || Programme.roll(r, day, 21) >= keen * 100 / (free ? 78 : 62)) {
			return null;
		}
		double own = Math.floorMod(h >>> 20, 100L) / 100.0;
		// with the scirocco one goes early, and stays in the water
		boolean morning = Math.floorMod(h >>> 30, 100L) < (CityWeather.of(day) == CityWeather.Wind.SCIROCCO ? 75 : 55);
		double from = morning ? 9.2 + own * 1.4 : 15.6 + own * 1.3, to = morning ? 12.4 + own * 0.7 : 18.2 + own;
		if (hour < from || hour >= to) {
			return null;
		}
		Lidi.Stretch s = likes(stretches, r.home().doorX(), r.home().doorZ(), h >>> 40);
		return s == null ? null : new Programme.Duty(Activity.MARE, s.x, s.z);
	}

	/** The stretch nearest to where a visitor sleeps, one of the first few; null when nobody bathes on that day. */
	static int[] visitors(long day, int x, int z, int which) {
		if (!Lidi.bathing(day)) {
			return null;
		}
		List<Lidi.Stretch> near = new ArrayList<>(Lidi.all());
		near.removeIf(s -> Math.hypot(s.x - x, s.z - z) > REACH || s.umbrellas() < 3);
		near.sort(Comparator.comparingDouble(s -> Math.hypot(s.x - x, s.z - z)));
		if (near.isEmpty()) {
			return null;
		}
		Lidi.Stretch s = near.get(Math.floorMod(which, Math.min(5, near.size())));
		return new int[] {s.x, s.z};
	}
}
