package it.trapanimafia.residents.sim;

import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Appearance;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.signals.Linee;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Who is in Trapani and does not live there (NC-23): the passengers of a cruise ship, for a day; those who stay some nights in a hotel
 * or in a room, who come from the station or from the airport with a suitcase and leave with it; the children of the town who live far away, home for some days; those who come from the towns nearby to study and to
 * work, and go back in the afternoon. They are never saved: the same day always has the same ones, made from the day and a number.
 * They are people like the others, with a name and somewhere to go; nobody laughs at them.
 */
public final class Visitors {
	public enum Kind {
		CRUISE, STAYING, COMMUTER,
		/** Who was born here, lives far away and is at home for some days (Lontani). */
		RETURNING
	}

	/** Something somebody does from an hour on, and where. */
	record Stop(double from, Activity activity, int x, int z) {
	}

	/** @param town the comune a commuter comes from, and {@code run} the coach or the train they come with; empty for the others */
	private record Guest(Resident who, Kind kind, List<Stop> stops, double[][] luggage, String town, String run) {
		Guest(Resident who, Kind kind, List<Stop> stops, double[][] luggage) {
			this(who, kind, stops, luggage, "", "");
		}
	}

	/** The sights one goes to, in the order of a walk from the port to the sea beyond the walls; those farther off need the bus. */
	private static final List<String> OLD_TOWN = List.of("corso", "cattedrale", "purgatorio", "torre_di_ligny", "bastione_conca", "mura_tramontana", "mercato_pesce", "torre_orologio", "palazzo_senatorio",
			"via_garibaldi", "collegio", "fontana_saturno", "san_pietro", "giudecca", "villa_margherita", "fontana_tritone");
	private static final List<String> FARTHER = List.of("annunziata", "museo_pepoli", "lungomare", "san_giuliano", "funivia", "museo_sale", "saline", "via_fardella");
	private static final int CRUISE = 84, COMMUTERS = 46, RETURNING = 56;

	private static final String[][] NAMES = {
			// first names of men, first names of women, family names: common ones of the countries people come from, put together by chance
			{"Luca", "Andrea", "Matteo", "Davide", "Marco", "Paolo", "Simone", "Giorgio", "Fabio", "Tommaso", "Enrico", "Stefano"}, {"Chiara", "Giulia", "Elena", "Marta", "Sara", "Francesca", "Silvia", "Laura", "Alice", "Paola", "Irene", "Federica"},
			{"Brambilla", "Ferrari", "Galli", "Conti", "Moretti", "Rinaldi", "Fontana", "Marchetti", "Villa", "Colombo", "Bruni", "Sartori"},
			{"Lukas", "Jonas", "Felix", "Paul", "Max", "Jan", "Matthias", "Stefan", "Klaus", "Moritz", "Uwe", "Tobias"}, {"Anna", "Lena", "Katrin", "Sabine", "Julia", "Hannah", "Petra", "Monika", "Greta", "Ute", "Clara", "Birgit"},
			{"Müller", "Schneider", "Weber", "Hofmann", "Becker", "Wagner", "Schulz", "Koch", "Richter", "Klein", "Neumann"},
			{"Thomas", "Julien", "Hugo", "Pierre", "Antoine", "Lucas", "Mathieu", "Olivier", "Étienne", "Nicolas", "Gabriel", "Louis"}, {"Camille", "Claire", "Sophie", "Léa", "Manon", "Élise", "Juliette", "Hélène", "Marion", "Anaïs", "Louise", "Agathe"},
			{"Martin", "Bernard", "Dubois", "Laurent", "Moreau", "Girard", "Lefèvre", "Mercier", "Blanc", "Garnier", "Chevalier"},
			{"James", "Oliver", "Harry", "George", "Jack", "Thomas", "Henry", "William", "Samuel", "Edward", "Daniel", "Peter"}, {"Emily", "Charlotte", "Lucy", "Grace", "Amelia", "Sophie", "Alice", "Hannah", "Rose", "Eleanor", "Megan", "Ruth"},
			{"Smith", "Taylor", "Walker", "Hughes", "Wood", "Harris", "Bennett", "Cooper", "Ward", "Palmer", "Fletcher"},
			{"Pablo", "Javier", "Diego", "Sergio", "Álvaro", "Miguel", "Andrés", "Jorge", "Iván", "Rafael", "Hugo", "Manuel"}, {"Lucía", "Carmen", "Marta", "Elena", "Paula", "Ana", "Sofía", "Irene", "Pilar", "Clara", "Alba", "Rocío"},
			{"García", "Navarro", "Ortega", "Molina", "Vidal", "Serrano", "Castro", "Romero", "Iglesias", "Cano", "Prieto"}};

	private static long made = Long.MIN_VALUE;
	private static DailyEvents.Event madeFor;
	private static List<Resident> here = List.of();
	private static final Map<UUID, Guest> BY_ID = new HashMap<>();
	/** The open ground about the points one goes to, once it has been found: it takes some thousandths each, and there are dozens. */
	private static final it.trapanimafia.world.Derivato<Map<Long, int[]>> VICINO = new it.trapanimafia.world.Derivato<>((data, index) -> new java.util.concurrent.ConcurrentHashMap<>());

	private Visitors() {
	}

	/** Those of a day: made the first time they are asked for. Server thread. */
	public static List<Resident> of(long day) {
		CityRepository.Loaded city = CityRepository.get();
		DailyEvents.Event event = DailyEvents.of(day);
		if (city == null) {
			return List.of();
		}
		if (day != made || event != madeFor) {
			made = day;
			madeFor = event;
			BY_ID.clear();
			List<Guest> all = new ArrayList<>();
			if (event == DailyEvents.Event.CROCIERA) {
				cruise(city, day, all);
			}
			staying(city, day, all);
			commuters(city, day, all);
			returning(city, day, all);
			List<Resident> list = new ArrayList<>();
			for (Guest g : all) {
				BY_ID.put(g.who.id(), g);
				list.add(g.who);
			}
			here = List.copyOf(list);
		}
		return here;
	}

	/** One of those of today, or null. */
	public static Resident get(UUID id) {
		Guest g = BY_ID.get(id);
		return g == null ? Villeggianti.get(id) : g.who;
	}

	public static Kind kind(UUID id) {
		Guest g = BY_ID.get(id);
		return g == null ? Villeggianti.town(id) == null ? null : Kind.STAYING : g.kind;
	}

	/** What one of them does at a moment, and where; before they come and after they leave they are nowhere to be seen. */
	public static Programme.Duty plan(UUID id, long clock) {
		Guest g = BY_ID.get(id);
		return g == null ? Villeggianti.plan(id, clock) : at(g.stops, CityCalendar.hour(clock));
	}

	/** The one of some stops that is on at an hour. */
	static Programme.Duty at(List<Stop> stops, double hour) {
		Stop now = new Stop(0, Activity.SLEEP, stops.getFirst().x, stops.getFirst().z);
		for (Stop s : stops) {
			if (hour >= s.from) {
				now = s;
			}
		}
		return new Programme.Duty(now.activity, now.x, now.z);
	}

	/** Whether somebody has a suitcase in the hand: on the way to where they stay, or back to the train. */
	public static boolean carrying(UUID id, double hour) {
		Guest g = BY_ID.get(id);
		if (g == null) {
			return Villeggianti.carrying(id, hour);
		}
		for (double[] span : g.luggage) {
			if (hour >= span[0] && hour < span[1]) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ where one goes

	/** The free ground about a place of the atlas, {x, z}; null when there is none. */
	private static int[] sight(CityRepository.Loaded city, String meta) {
		Atlante.Meta m = Atlante.get(meta);
		return m == null ? null : near(city.data(), city.index(), m.x(), m.z());
	}

	/** Before anybody comes: where they will go. Aside, when the map has been read. */
	public static void register() {
		it.trapanimafia.world.Preparativi.aggiungi("mete dei visitatori", city -> {
			OLD_TOWN.forEach(m -> sight(city, m));
			FARTHER.forEach(m -> sight(city, m));
			sight(city, "stazione");
			near(city.data(), city.index(), Linee.TERMINAL_X - 3, Linee.TERMINAL_Z + 2);
			near(city.data(), city.index(), Linee.TERMINAL_X, Linee.TERMINAL_Z);
		});
	}

	static int[] near(CityData data, CityIndex index, int x, int z) {
		return VICINO.of(data, index).computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> cerca(data, index, x, z)).clone();
	}

	private static int[] cerca(CityData data, CityIndex index, int x, int z) {
		for (int r = 0; r < 50; r++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && OpenGround.free(data, index, x + dx, z + dz, OpenGround.Where.PEOPLE)) {
						return new int[] {x + dx, z + dz};
					}
				}
			}
		}
		return new int[] {x, z};
	}

	private static int[] poi(CityRepository.Loaded city, PoiKind kind, int skip) {
		List<int[]> all = pois(city, kind);
		return all.isEmpty() ? null : all.get(Math.floorMod(skip, all.size()));
	}

	private static List<int[]> pois(CityRepository.Loaded city, PoiKind... kinds) {
		List<int[]> out = new ArrayList<>();
		for (Poi p : city.data().pois()) {
			if ((p.flags() & CityEnums.FLAG_IN_COMUNE) != 0 && List.of(kinds).contains(p.kind())) {
				out.add(new int[] {p.blockX(), p.blockZ()});
			}
		}
		return out;
	}

	/** One of the nearest places of some kinds to a point. */
	static int[] about(List<int[]> places, int[] from, SplittableRandom rng, int among) {
		if (places.isEmpty()) {
			return from;
		}
		List<int[]> sorted = new ArrayList<>(places);
		sorted.sort(java.util.Comparator.comparingDouble(p -> Math.hypot(p[0] - from[0], p[1] - from[1])));
		return sorted.get(rng.nextInt(Math.min(among, sorted.size())));
	}

	// ------------------------------------------------------------------ who they are

	static SplittableRandom random(long day, int salt, int n) {
		return new SplittableRandom(CityHash.mix(day * 1_000_003L + salt * 7919L + n));
	}

	static Resident person(String tag, boolean female, int age, String first, String last, Profession job, int[] home, int[] work, String place, int household, SplittableRandom rng) {
		UUID id = UUID.nameUUIDFromBytes(("trapani_mafia:visitor:" + tag).getBytes(StandardCharsets.UTF_8));
		int look = job == Profession.TURISTA && age >= 14 ? Appearance.TOURIST + (female ? 4 : 0) + rng.nextInt(4) : Appearance.pick(job, female, age, rng);
		float scale = age < 12 ? 0.6f + age * 0.025f : (female ? 0.94f : 0.99f) + rng.nextInt(6) * 0.01f;
		Trait[] traits = Trait.values();
		Resident.Identity identity = new Resident.Identity(id, rng.nextInt(1 << 20), first, last, "", female, age, look, scale, List.of(traits[rng.nextInt(traits.length)].name()));
		return new Resident(identity, new Resident.Home(home[0], home[1], 1, 0, "", "", -1 - household), new Resident.Work(job.name(), work == null ? Resident.Work.NONE : work[0], work == null ? Resident.Work.NONE : work[1], 0, place),
				new Resident.Habits(home[0], home[1], home[0], home[1], home[0], home[1], 0), new Resident.Family(List.of(), List.of(), List.of(), null), 0, "", 0, Map.of(), true);
	}

	/** A few people who travel together: the same family name, often the same country. */
	static List<Resident> party(String tag, int household, int size, int[] home, SplittableRandom rng) {
		int country = rng.nextInt(NAMES.length / 3) * 3;
		String last = NAMES[country + 2][rng.nextInt(NAMES[country + 2].length)];
		List<Resident> out = new ArrayList<>();
		List<String> taken = new ArrayList<>();
		for (int k = 0; k < size; k++) {
			boolean female = k == 0 ? rng.nextBoolean() : k % 2 == 1;
			int age = k < 2 ? 26 + rng.nextInt(45) : 6 + rng.nextInt(14);
			String[] names = NAMES[country + (female ? 1 : 0)];
			int pick = rng.nextInt(names.length);
			while (taken.contains(names[pick])) { // in a family everybody has a name of their own
				pick = (pick + 1) % names.length;
			}
			String first = names[pick];
			taken.add(first);
			out.add(person(tag + ":" + k, female, age, first, last, Profession.TURISTA, home, null, "", household, rng));
		}
		return out;
	}

	private static void add(List<Guest> all, List<Resident> party, Kind kind, List<Stop> stops, double[][] luggage) {
		for (Resident r : party) {
			all.add(new Guest(r, kind, stops, luggage));
		}
	}

	// ------------------------------------------------------------------ what they do

	/** Off the ship after breakfast, the old town, lunch, a granita, back on board before it sails. */
	private static void cruise(CityRepository.Loaded city, long day, List<Guest> all) {
		double[] gangway = it.trapanimafia.world.live.mare.Navigazione.gangway();
		int[] port = near(city.data(), city.index(), (int) gangway[0], (int) gangway[1] - 7);
		List<int[]> eat = pois(city, PoiKind.RESTAURANT, PoiKind.FAST_FOOD), cafes = pois(city, PoiKind.BAR, PoiKind.CAFE, PoiKind.ICE_CREAM, PoiKind.PASTRY);
		int household = 0;
		for (int n = 0; n < CRUISE && port != null; household++) {
			SplittableRandom rng = random(day, 1, household);
			int size = 2 + rng.nextInt(3);
			List<Resident> party = party("crociera:" + day + ":" + household, household, size, port, rng);
			List<Stop> stops = new ArrayList<>();
			double hour = 8.6 + rng.nextDouble() * 1.6;
			stops.add(new Stop(hour, Activity.PASSEGGIATA, port[0], port[1]));
			int at = rng.nextInt(OLD_TOWN.size());
			hour += 0.35;
			int[] last = port;
			while (hour < 12.4) {
				last = walk(city, stops, OLD_TOWN.get(at++ % OLD_TOWN.size()), hour, last);
				hour += 0.6 + rng.nextDouble() * 0.7;
			}
			int[] table = about(eat, last, rng, 6);
			stops.add(new Stop(12.4 + rng.nextDouble() * 0.5, Activity.RESTAURANT, table[0], table[1]));
			hour = 14;
			while (hour < 15.6) {
				last = walk(city, stops, OLD_TOWN.get(at++ % OLD_TOWN.size()), hour, last);
				hour += 0.6 + rng.nextDouble() * 0.5;
			}
			int[] granita = about(cafes, last, rng, 5);
			stops.add(new Stop(hour, Activity.BAR, granita[0], granita[1]));
			stops.add(new Stop(16.5 + rng.nextDouble() * 0.5, Activity.PASSEGGIATA, port[0], port[1]));
			stops.add(new Stop(17.4, Activity.SLEEP, port[0], port[1]));
			add(all, party, Kind.CRUISE, stops, new double[0][]);
			n += size;
		}
	}

	private static int[] walk(CityRepository.Loaded city, List<Stop> stops, String meta, double hour, int[] last) {
		int[] to = sight(city, meta);
		if (to == null) {
			return last;
		}
		stops.add(new Stop(hour, Activity.PASSEGGIATA, to[0], to[1]));
		return to;
	}

	/** How many parties arrive on a day: from two in January to ten in August, and more for Easter and for the feast (phase 32 [AD-24]). */
	private static int arrivals(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return Math.max((int) Math.round(1 + 8.5 * DailyEvents.turisti(day)), Math.abs(cycle - CityCalendar.FESTA_DAY) <= 1 ? 9 : Math.abs(cycle - CityCalendar.MISTERI_DAY) <= 2 ? 7 : 2);
	}

	/** How long after a flight has landed at Birgi the shuttle puts its passengers down at the terminal, and how long before one that leaves they take it, in hours. */
	private static final double SHUTTLE = 1.1, CHECK_IN = 2.2;

	/** One to three nights in a hotel or in a room: from the station or from the shuttle of the airport with a suitcase, two walks a day, dinner out. */
	private static void staying(CityRepository.Loaded city, long day, List<Guest> all) {
		int[] train_ = sight(city, "stazione"), shuttle = near(city.data(), city.index(), Linee.TERMINAL_X - 3, Linee.TERMINAL_Z + 2);
		List<int[]> beds = pois(city, PoiKind.HOTEL, PoiKind.GUEST_HOUSE), eat = pois(city, PoiKind.RESTAURANT), cafes = pois(city, PoiKind.BAR, PoiKind.CAFE, PoiKind.PASTRY);
		if (train_ == null || beds.isEmpty()) {
			return;
		}
		for (long came = Math.max(0, day - 3); came <= day; came++) {
			for (int n = 0; n < arrivals(came); n++) {
				SplittableRandom rng = random(came, 2, n);
				// two in three fly, when there are flights
				double[] flights = Voli.arrivals(came);
				boolean flies = Math.floorMod(CityHash.mix(came * 31 + n), 3L) != 0;
				int nights = 1 + rng.nextInt(3), household = 1000 + (int) (came % 50) * 20 + n;
				if (came + nights < day) {
					continue;
				}
				int[] bed = beds.get(rng.nextInt(beds.size()));
				List<Resident> party = party("soggiorno:" + came + ":" + n, household, 1 + rng.nextInt(3), bed, rng);
				SplittableRandom today = random(day, 3, (int) (came * 100 + n));
				List<Stop> stops = new ArrayList<>();
				double[][] luggage = new double[0][];
				double free = 9.2 + today.nextDouble();
				if (came == day) {
					boolean landed = flies && flights.length > 0;
					int[] station = landed ? shuttle : train_;
					double train = landed ? Math.min(20.5, flights[n % flights.length] + SHUTTLE + today.nextDouble() * 0.2) : 10.4 + today.nextDouble() * 4.5;
					stops.add(new Stop(train, Activity.PASSEGGIATA, station[0], station[1]));
					stops.add(new Stop(train + 0.25, Activity.HOME, bed[0], bed[1]));
					luggage = new double[][] {{train, train + 1.3}};
					free = train + 1.8;
				} else {
					stops.add(new Stop(0, Activity.SLEEP, bed[0], bed[1]));
				}
				if (came + nights == day) {
					// the last breakfast, and the train
					int[] bar = about(cafes, bed, today, 3);
					boolean off = flies && Voli.arrivals(day).length > 0;
					int[] station = off ? shuttle : train_;
					stops.add(new Stop(8.4, Activity.BAR, bar[0], bar[1]));
					double leave = 9.4 + today.nextDouble() * (off ? 13.7 - CHECK_IN - 9.4 + 0.6 : 1.5);
					stops.add(new Stop(leave - 0.4, Activity.HOME, bed[0], bed[1]));
					stops.add(new Stop(leave, Activity.PASSEGGIATA, station[0], station[1]));
					stops.add(new Stop(leave + 1.4, Activity.SLEEP, station[0], station[1]));
					add(all, party, Kind.STAYING, stops, new double[][] {{leave - 0.1, leave + 1.4}});
					continue;
				}
				int at = today.nextInt(OLD_TOWN.size());
				int[] last = bed;
				if (came != day) {
					int[] bar = about(cafes, bed, today, 3);
					stops.add(new Stop(8.3 + today.nextDouble() * 0.5, Activity.BAR, bar[0], bar[1]));
				}
				// in summer one party in two goes for a swim
				int[] sea = today.nextInt(2) == 0 && free < 11 ? Bathers.visitors(day, bed[0], bed[1], today.nextInt(5)) : null;
				if (sea != null) {
					stops.add(new Stop(free + 0.4, Activity.MARE, sea[0], sea[1]));
					last = sea;
				}
				for (double h = sea != null ? 13 : free; h < 12.6; h += 0.8 + today.nextDouble() * 0.7) {
					last = walk(city, stops, today.nextInt(4) == 0 ? FARTHER.get(today.nextInt(FARTHER.size())) : OLD_TOWN.get(at++ % OLD_TOWN.size()), h, last);
				}
				if (free < 12.9) {
					int[] table = about(eat, last, today, 6);
					stops.add(new Stop(12.9 + today.nextDouble() * 0.4, Activity.RESTAURANT, table[0], table[1]));
					stops.add(new Stop(14.4, Activity.HOME, bed[0], bed[1])); // the controra is for everybody
				}
				for (double h = Math.max(16.6, free) + today.nextDouble() * 0.5; h < 19.5; h += 0.9 + today.nextDouble() * 0.6) {
					last = walk(city, stops, OLD_TOWN.get(at++ % OLD_TOWN.size()), h, last);
				}
				int[] table = about(eat, last, today, 8);
				stops.add(new Stop(19.8 + today.nextDouble() * 0.8, Activity.RESTAURANT, table[0], table[1]));
				walk(city, stops, today.nextBoolean() ? "corso" : "mura_tramontana", 21.8 + today.nextDouble() * 0.5, last);
				stops.add(new Stop(23 + today.nextDouble() * 0.6, Activity.SLEEP, bed[0], bed[1]));
				add(all, party, Kind.STAYING, stops, luggage);
			}
		}
	}

	/** The parents of who is home, by the child: for who asks whose they are. */
	private static final Map<UUID, Resident> PARENTS = new HashMap<>();

	/** The parent of one of those who are home for some days, or null. */
	public static Resident parent(UUID id) {
		return PARENTS.get(id);
	}

	/** The children who live far away, for the middle of August and for Christmas: from the shuttle or the train with the suitcase, the sea, the table at home, the Corso. */
	private static void returning(CityRepository.Loaded city, long day, List<Guest> all) {
		PARENTS.clear();
		it.trapanimafia.residents.model.Census census = Programme.people();
		int[] train = sight(city, "stazione"), shuttle = near(city.data(), city.index(), Linee.TERMINAL_X - 3, Linee.TERMINAL_Z + 2), corso = sight(city, "corso"), walls = sight(city, "mura_tramontana");
		if (census == null || train == null || corso == null) {
			return;
		}
		List<int[]> bars = pois(city, PoiKind.BAR, PoiKind.CAFE, PoiKind.ICE_CREAM), eat = pois(city, PoiKind.RESTAURANT, PoiKind.FAST_FOOD);
		java.util.Set<Integer> done = new java.util.HashSet<>();
		int n = 0;
		for (Resident parent : census.residents()) {
			Lontani.Figlio f = parent.alive && n < RETURNING && Lontani.home(parent, day) ? Lontani.of(parent) : null;
			if (f == null || !done.add(parent.home().household())) {
				continue;
			}
			n++;
			SplittableRandom rng = new SplittableRandom(CityHash.mix(parent.home().household() * 977L)), today = random(day, 9, parent.home().household());
			int[] home = {parent.home().doorX(), parent.home().doorZ()};
			Resident who = person("lontano:" + parent.home().household(), f.female(), f.age(), f.name(), f.surname(), Profession.IMPIEGATO, home, null, "", parent.home().household(), rng);
			PARENTS.put(who.id(), parent);
			List<Stop> stops = new ArrayList<>();
			double[][] luggage = new double[0][];
			int[] from = rng.nextInt(3) == 0 ? train : shuttle;
			double free = 9.6 + today.nextDouble();
			if (Lontani.arrives(parent, day)) {
				double at = 9.5 + rng.nextDouble() * 6;
				stops.add(new Stop(at, Activity.PASSEGGIATA, from[0], from[1]));
				stops.add(new Stop(at + 0.3, Activity.HOME, home[0], home[1]));
				luggage = new double[][] {{at, at + 1.4}};
				free = at + 2;
			} else {
				stops.add(new Stop(0, Activity.SLEEP, home[0], home[1]));
			}
			if (Lontani.leaves(parent, day) && !Lontani.arrives(parent, day)) {
				// the last coffee at home, and the suitcase heavier than when it came
				double at = 9.2 + rng.nextDouble() * 1.6;
				stops.add(new Stop(at, Activity.PASSEGGIATA, from[0], from[1]));
				stops.add(new Stop(at + 1.5, Activity.SLEEP, from[0], from[1]));
				all.add(new Guest(who, Kind.RETURNING, stops, new double[][] {{at - 0.1, at + 1.5}}));
				continue;
			}
			int[] sea = free < 11 ? Bathers.visitors(day, home[0], home[1], today.nextInt(5)) : null;
			if (free < 11) {
				int[] bar = about(bars, home, today, 4);
				stops.add(new Stop(free, Activity.BAR, bar[0], bar[1]));
				if (sea != null) {
					stops.add(new Stop(free + 0.8, Activity.MARE, sea[0], sea[1]));
				}
			}
			if (free < 13) {
				stops.add(new Stop(13.1, Activity.LUNCH, home[0], home[1]));
			}
			stops.add(new Stop(Math.max(free, 18.2) + today.nextDouble() * 0.8, Activity.PASSEGGIATA, corso[0], corso[1]));
			if (today.nextInt(3) > 0) {
				int[] table = about(eat, corso, today, 10);
				stops.add(new Stop(20.4 + today.nextDouble() * 0.6, Activity.RESTAURANT, table[0], table[1]));
			}
			int[] late = walls == null || today.nextBoolean() ? corso : walls;
			stops.add(new Stop(22 + today.nextDouble() * 0.5, Activity.PASSEGGIATA, late[0], late[1]));
			stops.add(new Stop(23.7, Activity.SLEEP, home[0], home[1]));
			all.add(new Guest(who, Kind.RETURNING, stops, luggage));
		}
	}

	/** From Paceco, Valderice, Custonaci, Marsala: the schools and the offices of the town, and home again. */
	private static void commuters(CityRepository.Loaded city, long day, List<Guest> all) {
		int weekday = CityCalendar.weekday(day);
		List<int[]> schools = pois(city, PoiKind.SCHOOL, PoiKind.UNIVERSITY), offices = pois(city, PoiKind.OFFICE, PoiKind.BANK, PoiKind.TOWNHALL, PoiKind.COURTHOUSE, PoiKind.HOSPITAL);
		int[] buses = near(city.data(), city.index(), Linee.TERMINAL_X, Linee.TERMINAL_Z), trains = sight(city, "stazione");
		if (weekday == 6 || CityCalendar.holiday(day) || trains == null || schools.isEmpty() || offices.isEmpty()) {
			return;
		}
		// those of the census who come by coach or by train: from each town as many as they are
		List<Pendolari.Flusso> in = Pendolari.verso("trapani").stream().filter(f -> f.mezzi() > 0 && (f.treno() > 0 || Corriere.serve(f.da()))).toList();
		double people = in.stream().mapToDouble(Pendolari.Flusso::mezzi).sum();
		for (int n = 0; n < COMMUTERS; n++) {
			SplittableRandom rng = random(17, 4, n); // the same people every day
			double pick = rng.nextDouble() * people;
			Pendolari.Flusso flow = in.getLast();
			for (Pendolari.Flusso f : in) {
				pick -= f.mezzi();
				if (pick <= 0) {
					flow = f;
					break;
				}
			}
			boolean pupil = n % 5 < 3 && flow.studio() > 0, female = rng.nextBoolean();
			if (!pupil && weekday == 5) {
				continue;
			}
			boolean train = !Corriere.serve(flow.da()) || rng.nextInt(flow.corriera() + flow.treno()) < flow.treno();
			int[] from = train ? trains : buses, to = pupil ? schools.get(rng.nextInt(schools.size())) : offices.get(rng.nextInt(offices.size()));
			int age = pupil ? 14 + rng.nextInt(6) : 25 + rng.nextInt(38);
			Resident who = person("pendolare:" + n, female, age, NameBank.firstName(female, age, rng), NameBank.surname(rng), pupil ? Profession.STUDENTE : Profession.IMPIEGATO, from, to, "", 5000 + n, rng);
			double arrives = 7.2 + rng.nextDouble() * 0.5, leaves = pupil ? 13.5 + rng.nextDouble() * 0.2 : rng.nextBoolean() ? 14 + rng.nextDouble() * 0.3 : 17.5 + rng.nextDouble() * 0.4, gone = leaves + 1.1;
			String run = "treno";
			if (!train) {
				// the last coach that is in time, as late as the roads make it today; and home with the first after school, or after work
				Corriere.Corsa come = null, back = null;
				for (Corriere.Corsa c : Corriere.ritorno(flow.da(), day)) {
					come = come == null || c.arriva() <= (pupil ? 485 : 530) ? c : come;
				}
				int free = pupil ? 13 * 60 + 40 : rng.nextBoolean() ? 14 * 60 : 16 * 60 + 50;
				for (Corriere.Corsa c : Corriere.andata(flow.da(), day)) {
					back = back == null || back.parte() < free ? c : back;
				}
				if (come == null || back == null) {
					continue;
				}
				arrives = (come.arriva() + Pendolari.ritardo.applyAsInt(flow.da())) / 60.0 + rng.nextDouble() * 0.05;
				gone = back.parte() / 60.0;
				leaves = Math.max(arrives + 1, gone - 0.35 - rng.nextDouble() * 0.2);
				run = come.linea().codice();
			}
			all.add(new Guest(who, Kind.COMMUTER, List.of(new Stop(arrives, Activity.PASSEGGIATA, from[0], from[1]), new Stop(arrives + 0.3, pupil ? Activity.SCHOOL : Activity.WORK, to[0], to[1]),
					new Stop(leaves, Activity.PASSEGGIATA, from[0], from[1]), new Stop(gone, Activity.SLEEP, from[0], from[1])), new double[0][], flow.da(), run));
		}
	}

	/** The town a commuter comes from, by the id of the comune; null for everybody else. */
	public static String town(UUID id) {
		Guest g = BY_ID.get(id);
		return g == null || g.town.isEmpty() ? null : g.town;
	}

	/** The coach a commuter comes with («C5»), or "treno"; null for everybody else. */
	public static String run(UUID id) {
		Guest g = BY_ID.get(id);
		return g == null || g.run.isEmpty() ? null : g.run;
	}
}
