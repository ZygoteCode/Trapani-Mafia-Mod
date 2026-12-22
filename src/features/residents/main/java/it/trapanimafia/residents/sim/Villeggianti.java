package it.trapanimafia.residents.sim;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.Marine;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The visitors of the towns of the province (phase 20 [PV-18]): as many as the crowd of the day says ({@link Folla}). In the seaside towns those who have a house or a room for the summer,
 * with the beach in the morning and in the afternoon, lunch in the shade and the walk after dinner, and those who come for the day with the cool bag and go home at sunset; elsewhere and out
 * of season a few couples who look at the churches. They are made when a player comes near a town, always the same ones on the same day, and nobody saves them. They are people like the
 * others, with a name and somewhere to go; nobody laughs at them.
 */
public final class Villeggianti {
	record Ospite(Resident who, List<Visitors.Stop> stops, double[][] luggage, String town, boolean giornata) {
	}

	/** Those of a place on a day. */
	private record Arrivo(long day, List<Ospite> all) {
	}

	/**
	 * Where they are: the town, and, where the beach is miles from it, its village by the sea too.
	 *
	 * @param quota how many of the crowd of the comune, of a hundred; {@code mare} whether one bathes there
	 */
	record Posto(String nome, Comuni.Profilo comune, int x, int z, int quota, boolean mare) {
	}

	/** How near the middle of a town a player has to be, how far from it they sleep, how many there are for every hundred of crowd, how many towns are kept. */
	private static final double VICINO = 4_200, DORMONO = 1_500;
	private static final int PER_CENTO = 220, TENUTI = 4;
	private static final Map<String, Arrivo> MADE = new LinkedHashMap<>(8, 0.75f, true);
	private static final Map<UUID, Ospite> BY_ID = new HashMap<>();

	private Villeggianti() {
	}

	static void clear() {
		MADE.clear();
		BY_ID.clear();
	}

	public static Resident get(UUID id) {
		Ospite o = BY_ID.get(id);
		return o == null ? Ambulanti.get(id) : o.who;
	}

	/** The town one of them is in, or null for whoever is not one of them. */
	public static String town(UUID id) {
		Ospite o = BY_ID.get(id);
		return o == null ? null : o.town;
	}

	/** Some of those of a town that is known now, of those that will do: always the same for the same number. */
	public static List<Resident> di(String comune, java.util.function.Predicate<Resident> fit, long seed, int most) {
		Arrivo now = MADE.getOrDefault(comune + "/mare", MADE.get(comune));
		return now == null ? List.of() : now.all.stream().map(Ospite::who).filter(fit).sorted(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ seed * 0x9E3779B9L))).limit(most).toList();
	}

	/** Whether one of them has come for the day and goes home in the evening. */
	public static boolean giornata(UUID id) {
		Ospite o = BY_ID.get(id);
		return o != null && o.giornata;
	}

	static Programme.Duty plan(UUID id, long clock) {
		Ospite o = BY_ID.get(id);
		return o == null ? Ambulanti.plan(id, clock) : Visitors.at(o.stops, CityCalendar.hour(clock));
	}

	static boolean carrying(UUID id, double hour) {
		Ospite o = BY_ID.get(id);
		for (double[] span : o == null ? new double[0][] : o.luggage) {
			if (hour >= span[0] && hour < span[1]) {
				return true;
			}
		}
		return false;
	}

	/** Those of the towns near a place, made if they are not there yet. Server thread; the beaches are looked for aside, and until they are known nobody bathes. */
	static List<Resident> near(double x, double z, long day) {
		List<Resident> out = new ArrayList<>();
		for (Posto c : posti()) {
			if (Math.abs(c.x - x) > VICINO || Math.abs(c.z - z) > VICINO) {
				continue;
			}
			Arrivo now = MADE.get(c.nome);
			if (now == null || now.day != day) {
				CityRepository.Loaded data = CityRepository.ready(c.x, c.z);
				List<Lidi.Stretch> sand = c.mare && Lidi.bathing(day) ? Lidi.note(c.x, c.z) : List.of();
				if (data == null || sand == null) {
					continue;
				}
				now = new Arrivo(day, make(c, data, sand, day));
				Arrivo before = MADE.put(c.nome, now);
				if (before != null) {
					before.all.forEach(o -> BY_ID.remove(o.who.id()));
				}
				now.all.forEach(o -> BY_ID.put(o.who.id(), o));
				for (Iterator<Map.Entry<String, Arrivo>> i = MADE.entrySet().iterator(); MADE.size() > TENUTI && i.hasNext(); ) {
					i.next().getValue().all.forEach(o -> BY_ID.remove(o.who.id()));
					i.remove();
				}
			}
			now.all.forEach(o -> out.add(o.who));
		}
		return out;
	}

	private static volatile List<Posto> posti;

	/** The places of the province where there are some. */
	static List<Posto> posti() {
		List<Posto> all = posti;
		if (all == null) {
			all = new ArrayList<>();
			for (Comuni.Profilo c : Comuni.all()) {
				if (c.id().equals("trapani")) {
					continue; // the city has its own (Visitors)
				}
				var m = Mappa.get().confini(c.istat());
				Marine.Marina sea = c.id().equals("erice") ? null : Marine.di(c.id()); // the beach of Erice is that of the city
				boolean far = sea != null && Math.hypot(sea.x() - m.x(), sea.z() - m.z()) > 3_000;
				all.add(new Posto(c.id(), c, m.x(), m.z(), far ? 30 : 100, sea != null && !far));
				if (far) {
					all.add(new Posto(c.id() + "/mare", c, sea.x(), sea.z(), 70, true));
				}
			}
			posti = all = List.copyOf(all);
		}
		return all;
	}

	/** Those of a place on a day. Pure, but for the map. */
	static List<Ospite> make(Posto where, CityRepository.Loaded data, List<Lidi.Stretch> sand, long day) {
		Comuni.Profilo c = where.comune;
		int[] middle = {where.x, where.z};
		int most = Folla.di(c, day) * PER_CENTO * where.quota / 10_000, r = (int) DORMONO, salt = 40 + 2 * Comuni.IDS.indexOf(c.id()) + (where.nome.endsWith("/mare") ? 1 : 0);
		List<int[]> rooms = new ArrayList<>(), bars = new ArrayList<>(), tables = new ArrayList<>(), sights = new ArrayList<>();
		for (int k : data.index().pois(middle[0] - r, middle[1] - r, middle[0] + r, middle[1] + r)) {
			Poi p = data.data().pois().get(k);
			int[] at = {p.blockX(), p.blockZ()};
			switch (p.kind()) {
				case HOTEL, GUEST_HOUSE -> rooms.add(at);
				case BAR, CAFE, ICE_CREAM, PASTRY -> bars.add(at);
				case RESTAURANT, FAST_FOOD -> tables.add(at);
				default -> {
				}
			}
			if (List.of(PoiKind.PLACE_OF_WORSHIP, PoiKind.MUSEUM, PoiKind.TOWNHALL, PoiKind.THEATRE).contains(p.kind())) {
				sights.add(Visitors.near(data.data(), data.index(), at[0], at[1]));
			}
		}
		// the houses for the summer: one door in so many
		for (int b : data.index().buildings(middle[0] - r, middle[1] - r, middle[0] + r, middle[1] + r)) {
			Building bd = data.data().buildings().get(b);
			for (Lot l : bd.lots()) {
				if (l.doorX() != Integer.MIN_VALUE && Math.floorMod(CityHash.mix(l.doorX() * 31L + l.doorZ()), 14L) == 0) {
					rooms.add(new int[] {l.doorX(), l.doorZ()});
				}
			}
		}
		int[] square = Visitors.near(data.data(), data.index(), middle[0], middle[1]);
		if (where.nome.endsWith("/mare")) { // the middle of a village by the sea is its bar, not the sand
			square = !bars.isEmpty() ? nearest(bars, middle) : !tables.isEmpty() ? nearest(tables, middle) : !rooms.isEmpty() ? nearest(rooms, middle) : square;
		}
		int[] heart = square;
		if (sights.isEmpty()) {
			sights.add(square);
		}
		if (rooms.isEmpty()) {
			rooms.add(square);
		}
		int[] stop = Fermate.all().stream().filter(f -> f.comune().equals(c.id()) && Math.hypot(f.x() - where.x, f.z() - where.z) < 2_500).findFirst().map(f -> Visitors.near(data.data(), data.index(), f.x(), f.z())).orElse(heart);
		boolean sea = !sand.isEmpty();
		Marine.Marina full = Marine.di(c.id());
		int[] shore = full == null ? middle : new int[] {full.x(), full.z()};
		List<Ospite> out = new ArrayList<>();
		Set<UUID> known = new HashSet<>();
		for (int n = 0; out.size() < most && n < 400; n++) {
			boolean giornata = sea && n % 5 < 2;
			// who sleeps here stays a week: seven groups of them, one that arrives and one that leaves each day
			long came = day - Math.floorMod(day + n, 7L), left = came + 6;
			SplittableRandom rng = Visitors.random(giornata ? day : came, salt, n), today = Visitors.random(day, 60 + salt, n);
			int[] bed = giornata ? stop : rooms.get(rng.nextInt(rooms.size()));
			List<Resident> party = Visitors.party("paese:" + where.nome + ":" + (giornata ? "g" + day : came) + ":" + n, 5_000 + n, 1 + rng.nextInt(giornata ? 5 : 4), bed, rng);
			List<Visitors.Stop> stops = new ArrayList<>();
			double[][] luggage = {};
			double from = 8.6 + today.nextDouble() * 1.4;
			boolean arrives = !giornata && came == day, leaves = !giornata && left == day;
			if (giornata) {
				from += 0.7;
				stops.add(new Visitors.Stop(from - 0.3, Activity.PASSEGGIATA, stop[0], stop[1]));
			} else if (arrives) {
				from = 11 + today.nextDouble() * 4;
				stops.add(new Visitors.Stop(from, Activity.PASSEGGIATA, stop[0], stop[1]));
				stops.add(new Visitors.Stop(from + 0.3, Activity.HOME, bed[0], bed[1]));
				luggage = new double[][] {{from, from + 1.2}};
				from += 1.6;
			} else {
				stops.add(new Visitors.Stop(0, Activity.SLEEP, bed[0], bed[1]));
				int[] bar = Visitors.about(bars, bed, today, 3);
				stops.add(new Visitors.Stop(from - 0.6, Activity.BAR, bar[0], bar[1]));
			}
			if (leaves) {
				stops.add(new Visitors.Stop(from + 0.6, Activity.HOME, bed[0], bed[1]));
				stops.add(new Visitors.Stop(from + 1.2, Activity.PASSEGGIATA, stop[0], stop[1]));
				stops.add(new Visitors.Stop(from + 2.2, Activity.SLEEP, stop[0], stop[1]));
				luggage = new double[][] {{from + 1.1, from + 2.2}};
			} else {
				giornata(stops, sand, sights, bars, tables, square, stop, bed, from, giornata, sea, shore, today);
			}
			for (Resident who : party) {
				if (known.add(who.id())) {
					out.add(new Ospite(who, stops, luggage, c.id(), giornata));
				}
			}
		}
		return out;
	}

	/** Those of the towns round a place on a day, made here and now with what they do at an hour: for the previews, never for the game. */
	public static Map<Resident, Programme.Duty> intorno(double x, double z, long day, double hour) {
		Map<Resident, Programme.Duty> out = new LinkedHashMap<>();
		for (Posto p : posti()) {
			CityRepository.Loaded data = Math.abs(p.x - x) > VICINO || Math.abs(p.z - z) > VICINO ? null : CityRepository.at(p.x, p.z);
			if (data != null) {
				make(p, data, p.mare && Lidi.bathing(day) ? Lidi.all(data.data(), data.index()) : List.of(), day).forEach(o -> out.put(o.who, Visitors.at(o.stops, hour)));
			}
		}
		return out;
	}

	/** Where one lays the towel: people go where people are, so the fullest beach and what is beside it, seldom far along the shore. */
	private static Lidi.Stretch spiaggia(List<Lidi.Stretch> sand, int[] full, int roll) {
		double all = 0;
		double[] worth = new double[sand.size()];
		for (int k = 0; k < worth.length; k++) {
			Lidi.Stretch s = sand.get(k);
			double far = Math.hypot(s.x - full[0], s.z - full[1]) / 230;
			worth[k] = far > 12 ? 0 : s.umbrellas() / (1 + far * far);
			all += worth[k];
		}
		double at = roll / 10_000.0 * all;
		for (int k = 0; k < worth.length; k++) {
			at -= worth[k];
			if (at < 0) {
				return sand.get(k);
			}
		}
		return null;
	}

	private static int[] nearest(List<int[]> places, int[] from) {
		return places.stream().min(java.util.Comparator.comparingDouble(p -> Math.hypot(p[0] - from[0], p[1] - from[1]))).orElse(from);
	}

	/** From an hour on: the sea or the sights, lunch, the hot hours in the shade, the sea again, the square, dinner, an ice cream. */
	private static void giornata(List<Visitors.Stop> stops, List<Lidi.Stretch> sand, List<int[]> sights, List<int[]> bars, List<int[]> tables, int[] square, int[] stop, int[] bed, double from, boolean giornata, boolean sea,
								 int[] mare, SplittableRandom rng) {
		Lidi.Stretch beach = sea ? spiaggia(sand, mare, rng.nextInt(10_000)) : null;
		int[] last = square, shore = beach == null ? square : new int[] {beach.x, beach.z};
		if (from < 12.4) {
			int[] to = beach != null ? shore : sights.get(rng.nextInt(sights.size()));
			stops.add(new Visitors.Stop(from, beach != null ? Activity.MARE : Activity.PASSEGGIATA, to[0], to[1]));
			last = to;
			if (beach == null && from < 11) {
				last = sights.get(rng.nextInt(sights.size()));
				stops.add(new Visitors.Stop(from + 1.3, Activity.PASSEGGIATA, last[0], last[1]));
			}
		}
		if (from < 13.2 && !(giornata && rng.nextInt(3) > 0)) { // who has come for the day has lunch under the umbrella, from the cool bag
			int[] table = Visitors.about(tables, last, rng, 6);
			stops.add(new Visitors.Stop(12.9 + rng.nextDouble() * 0.5, Activity.RESTAURANT, table[0], table[1]));
			if (!giornata) {
				stops.add(new Visitors.Stop(14.4, Activity.HOME, bed[0], bed[1]));
			} else {
				stops.add(new Visitors.Stop(14.5, beach == null ? Activity.PASSEGGIATA : Activity.MARE, shore[0], shore[1]));
			}
		}
		if (!giornata && from < 17) {
			boolean again = beach != null && rng.nextInt(100) < 70;
			int[] to = again ? shore : sights.get(rng.nextInt(sights.size()));
			stops.add(new Visitors.Stop(Math.max(from, 16.2 + rng.nextDouble() * 0.7), again ? Activity.MARE : Activity.PASSEGGIATA, to[0], to[1]));
		}
		if (giornata) {
			double home = 17.6 + rng.nextDouble() * 1.8;
			int[] bar = Visitors.about(bars, square, rng, 6);
			stops.add(new Visitors.Stop(home, Activity.BAR, bar[0], bar[1]));
			stops.add(new Visitors.Stop(home + 0.7, Activity.PASSEGGIATA, stop[0], stop[1]));
			stops.add(new Visitors.Stop(home + 1.3, Activity.SLEEP, stop[0], stop[1]));
			return;
		}
		stops.add(new Visitors.Stop(18.7 + rng.nextDouble() * 0.5, Activity.HOME, bed[0], bed[1]));
		stops.add(new Visitors.Stop(19.5 + rng.nextDouble() * 0.6, Activity.PASSEGGIATA, square[0], square[1]));
		int[] table = Visitors.about(tables, square, rng, 10);
		stops.add(new Visitors.Stop(20.3 + rng.nextDouble() * 0.7, Activity.RESTAURANT, table[0], table[1]));
		int[] late = Visitors.about(bars, square, rng, 8);
		stops.add(new Visitors.Stop(21.8 + rng.nextDouble() * 0.6, rng.nextInt(3) == 0 ? Activity.BAR : Activity.PASSEGGIATA, late[0], late[1]));
		stops.add(new Visitors.Stop(23.2 + rng.nextDouble() * 0.6, Activity.SLEEP, bed[0], bed[1]));
	}
}
