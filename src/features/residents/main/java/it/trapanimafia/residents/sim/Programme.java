package it.trapanimafia.residents.sim;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.Fresco;
import it.trapanimafia.world.live.Opening;
import it.trapanimafia.world.live.RoadWorks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The days that are not like the others, citizen by citizen (NC-16, NC-17, NC-19): who has a stall at the Thursday market, at the
 * feasts and at Christmas, always the same one, and who goes there to buy; who sits before the door on a summer evening, and with which neighbours; who
 * works at the road works, plays and listens at the concert, goes to the opening of the exhibition, strikes; who goes to the beach (Bathers). What somebody has to
 * do here comes before their habits ({@link RoutinePlanner}). Worked out from the census, the same every time. Server thread only.
 */
public final class Programme {
	/** What somebody does now instead of what they always do, and the column where they do it. */
	public record Duty(Activity activity, int x, int z) {
	}

	/** What another feature asks of somebody at a moment; null when it asks nothing. */
	@FunctionalInterface
	public interface Asking {
		Duty of(Resident r, long day, double hour);
	}

	private static final List<Asking> ASKING = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** The door {x, z} somebody comes out of for some days instead of their own, when their house is shut (phase 26 [VF-27]); null for their own. */
	public static volatile java.util.function.Function<Resident, int[]> altrove = r -> null;

	/** A feature that gives some citizens something to do: asked after the fairs and the events of the day. */
	public static void register(Asking feature) {
		ASKING.add(feature);
	}

	/** How far one comes from to the market, and to sit before a neighbour's door. */
	private static final double MARKET_REACH = 2600, NEXT_DOOR = 45;

	private static java.util.function.Supplier<Census> source = ResidentsFeature::census;
	private static Census of;
	/** How the census was when the day was worked out ({@link Census#changes}). */
	private static int size = -1;

	/** The people of the town, or null before there are any. */
	static Census people() {
		return source.get();
	}

	/** Who sells what: a stall for each fair one has a part in, and the stalls that have somebody. */
	private static final Map<Fair, Map<UUID, Fair.Stall>> SELLERS = new HashMap<>();
	private static final Map<Fair, Set<Integer>> MANNED = new HashMap<>();

	private static long evening = Long.MIN_VALUE;
	private static final List<int[]> DOORS = new ArrayList<>();
	private static final Map<UUID, int[]> SITTING = new HashMap<>();

	private Programme() {
	}

	/** The census the day is worked out from: that of the game, or of a test. */
	public static Census census() {
		return source.get();
	}

	/** Where the citizens come from: the tests have their own. */
	public static void census(java.util.function.Supplier<Census> from) {
		source = from;
	}

	public static void register() {
		for (Fair f : Fair.all()) {
			if (f.paese != null) {
				continue; // the towns have their own traders (Ambulanti)
			}
			f.manned(n -> read() && MANNED.getOrDefault(f, Set.of()).contains(n));
		}
		Fresco.hosts(day -> {
			read();
			sit(day);
			return DOORS;
		});
	}

	/** The same number from 0 to 99 for somebody on a day. */
	static int roll(Resident r, long day, int salt) {
		long h = r.id().getMostSignificantBits() * 17 ^ r.id().getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L ^ salt * 0x51ED27L;
		h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
		return (int) Math.floorMod(h ^ h >>> 33, 100L);
	}

	private static boolean read() {
		Census census = source.get();
		if (census == null) {
			return false;
		}
		if (census != of || census.changes() != size) {
			of = census;
			size = census.changes();
			evening = Long.MIN_VALUE;
			SELLERS.clear();
			MANNED.clear();
			for (Fair f : Fair.all()) {
				if (f.paese == null) {
					sellers(census, f);
				}
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ the fairs

	/** Gives every stall somebody of its trade: the greengrocers and the fishmongers, and one shopkeeper in two. */
	private static void sellers(Census census, Fair fair) {
		Map<UUID, Fair.Stall> selling = new HashMap<>();
		Set<Integer> manned = new HashSet<>();
		SELLERS.put(fair, selling);
		MANNED.put(fair, manned);
		// the same shopkeepers do not do every fair
		int half = fair == Fairs.MARKET || fair == Fairs.MARKET_SOUTH ? 1 : 0;
		List<Resident> fruit = new ArrayList<>(), fish = new ArrayList<>(), others = new ArrayList<>(), spare = new ArrayList<>(), sea = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (!r.alive || r.identity().age() < 18) {
				continue;
			}
			switch (r.profession()) {
				case FRUTTIVENDOLO -> fruit.add(r);
				case PESCIVENDOLO -> fish.add(r);
				case PESCATORE -> sea.add(r);
				case COMMERCIANTE -> (Math.floorMod(r.id().getLeastSignificantBits(), 2L) == half ? others : spare).add(r);
				default -> {
				}
			}
		}
		// first who leaves somebody else in the shop
		Comparator<Resident> free = Comparator.comparingInt(r -> r.work().poiRef() == 0 || r.colleghi > 1 && r.turno > 0 ? 0 : 1);
		fruit.sort(free);
		fish.sort(free);
		others.sort(free);
		spare.sort(free.reversed());
		for (Fair.Stall s : fair.stalls()) {
			List<Resident> trade = s.goods().equals("pescato") ? sea : switch (s.kind()) {
				case GREENGROCER -> fruit;
				case FISHMONGER -> fish;
				default -> others;
			};
			Resident who = !trade.isEmpty() ? trade.removeFirst() : !others.isEmpty() ? others.removeFirst() : !spare.isEmpty() ? spare.removeLast() : null; // in a small town the others give a hand
			if (who != null) {
				selling.put(who.id(), s);
				manned.add(s.number());
			}
		}
	}

	/** The stall somebody has at a fair, or null. */
	public static Fair.Stall stall(Fair fair, UUID who) {
		return read() ? SELLERS.getOrDefault(fair, Map.of()).get(who) : null;
	}

	/** One of the lanes of a fair, the longer the more often. */
	private static Duty lane(Fair fair, int roll) {
		int all = 0;
		List<Fair.Lane> lanes = fair.lanes();
		for (Fair.Lane lane : lanes) {
			all += lane.stalls();
		}
		int which = roll * all / 100;
		for (Fair.Lane lane : lanes) {
			which -= lane.stalls();
			if (which < 0) {
				return new Duty(Activity.MARKET, lane.x(), lane.z());
			}
		}
		return null;
	}

	/** Who walks among the stands of a feast, or the huts of Christmas, in the evening: an hour, with the family. */
	private static Duty strolls(Fair fair, Resident r, long day, double hour) {
		Fair.Lane first = fair.lanes().isEmpty() ? null : fair.lanes().getFirst();
		if (first == null || r.identity().age() < 4 || Math.hypot(r.home().doorX() - first.x(), r.home().doorZ() - first.z()) > MARKET_REACH) {
			return null;
		}
		// a household goes out together
		long h = it.trapanimafia.world.gen.CityHash.mix(r.home().household() * 131L + day * 7 + fair.id.hashCode());
		double from = Math.max(fair.opens, 17) + Math.floorMod(h, 100L) / 100.0 * (Math.min(fair.closes, 22.5) - Math.max(fair.opens, 17) - 1);
		return Math.floorMod(h >>> 20, 100L) >= 38 || hour < from || hour >= from + 1 ? null : lane(fair, (int) Math.floorMod(h >>> 30, 100L));
	}

	/** Who does the shopping at the market this morning: whoever does not work, for an hour or two. */
	private static Duty buys(Resident r, long day, double hour) {
		int[] place = Fairs.marketPlace(day);
		if (r.identity().age() < 18 || Math.hypot(r.home().doorX() - place[0], r.home().doorZ() - place[1]) > MARKET_REACH) {
			return null;
		}
		boolean free = switch (r.profession()) {
			case PENSIONATO, CASALINGO, DISOCCUPATO -> roll(r, day, 1) < 62;
			// who works in the afternoon, or is on the late shift
			default -> r.profession().schedule() == Profession.Schedule.SHOP_EARLY && !Turni.alBanco(r, day, hour) && roll(r, day, 1) < 45;
		};
		double from = 7.6 + roll(r, day, 2) / 100.0 * 3.6;
		if (!free || hour < from || hour >= from + 1.2 + roll(r, day, 3) / 100.0) {
			return null;
		}
		return lane(Fairs.market(day), roll(r, day, 4));
	}

	/** Who goes down to the quay for the fish that has just come ashore: who has the time, and who cooks for others. */
	private static Duty fresh(Resident r, long day, double hour) {
		boolean cook = r.profession() == Profession.RISTORATORE;
		if (r.identity().age() < 18 || Math.hypot(r.home().doorX() - Fairs.QUAY_X, r.home().doorZ() - Fairs.QUAY_Z) > 1500) {
			return null;
		}
		boolean free = cook || switch (r.profession()) {
			case PENSIONATO, CASALINGO, DISOCCUPATO -> true;
			default -> false;
		};
		double from = Fairs.LANDING.opens + roll(r, day, 21) / 100.0 * (cook ? 0.6 : 2.2);
		return free && roll(r, day, 20) < (cook ? 45 : 16) && hour >= from && hour < from + 0.7 ? lane(Fairs.LANDING, roll(r, day, 22)) : null;
	}

	// ------------------------------------------------------------------ before the door

	/** Who sits before which door tonight: the old people of the house first, then the neighbours without a door of their own. */
	private static void sit(long day) {
		if (evening == day) {
			return;
		}
		evening = day;
		DOORS.clear();
		SITTING.clear();
		if (!Fresco.evening(day)) {
			return;
		}
		List<Resident> old = new ArrayList<>();
		for (Resident r : of.residents()) {
			if (r.alive && r.identity().age() >= 60 && roll(r, day, 5) < 80) {
				old.add(r);
			}
		}
		old.sort(Comparator.comparing(Resident::id));
		for (Resident host : old) {
			if (SITTING.containsKey(host.id())) {
				continue;
			}
			Fresco.Doorstep step = Fresco.before(host.home().doorX(), host.home().doorZ());
			if (step == null || step.chairs().isEmpty() || DOORS.stream().anyMatch(d -> d[0] == step.doorX() && d[1] == step.doorZ())) {
				continue;
			}
			int[] at = {step.x(), step.z()};
			int room = step.chairs().size();
			for (int round = 0; round < 2 && room > 0; round++) {
				for (Resident r : old) {
					double far = Math.hypot(r.home().doorX() - host.home().doorX(), r.home().doorZ() - host.home().doorZ());
					if (room > 0 && !SITTING.containsKey(r.id()) && (round == 0 ? far == 0 : far < NEXT_DOOR)) {
						SITTING.put(r.id(), at);
						room--;
					}
				}
			}
			DOORS.add(new int[] {host.home().doorX(), host.home().doorZ()});
		}
	}

	// ------------------------------------------------------------------ the events of the day

	private static long staged = Long.MIN_VALUE;
	private static DailyEvents.Event stagedFor = DailyEvents.Event.NONE;
	/** The men of the road works and the musicians of the concert: some of the town, others every time. */
	private static final Set<UUID> CREW = new HashSet<>();

	private static void crew(long day, DailyEvents.Event event) {
		if (staged == day && stagedFor == event) {
			return;
		}
		staged = day;
		stagedFor = event;
		CREW.clear();
		int wanted = event == DailyEvents.Event.LAVORI ? 5 : event == DailyEvents.Event.CONCERTO ? 4 : 0;
		if (wanted == 0) {
			return;
		}
		List<Resident> fit = new ArrayList<>();
		for (Resident r : of.residents()) {
			boolean right = event == DailyEvents.Event.LAVORI ? r.profession() == Profession.OPERAIO || r.profession() == Profession.MURATORE
					: r.identity().age() >= 18 && r.identity().age() < 60 && (r.profession() == Profession.STUDENTE || r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.ARTIGIANO);
			if (r.alive && right) {
				fit.add(r);
			}
		}
		fit.sort(Comparator.comparingLong(r -> it.trapanimafia.world.gen.CityHash.mix(r.id().getLeastSignificantBits() ^ day * 7919)));
		for (Resident r : fit.subList(0, Math.min(wanted, fit.size()))) {
			CREW.add(r.id());
		}
	}

	private static double far(Resident r, int x, int z) {
		return Math.hypot(r.home().doorX() - x, r.home().doorZ() - z);
	}

	private static Duty event(Resident r, long day, double hour) {
		DailyEvents.Event event = DailyEvents.of(day);
		switch (event) {
			case SCIOPERO -> {
				// the drivers on strike are at the bar, or at home, out of the hours they have to work
				if (r.profession() == Profession.AUTISTA && hour >= 7 && hour < 19 && !DailyEvents.guaranteed(hour)) {
					return hour < 12.5 || hour >= 16 ? new Duty(Activity.BAR, r.habits().barX(), r.habits().barZ()) : new Duty(Activity.LUNCH, r.home().doorX(), r.home().doorZ());
				}
			}
			case LAVORI -> {
				crew(day, event);
				int[] site = CREW.contains(r.id()) ? RoadWorks.middle() : null;
				if (site != null && (hour >= 7.4 && hour < 12.3 || hour >= 13.4 && hour < 17.5)) {
					return new Duty(Activity.WORK, site[0], site[1]);
				}
			}
			case CONCERTO -> {
				crew(day, event);
				if (CREW.contains(r.id()) && hour >= 20.3 && hour < Concert.ENDS + 0.2) {
					return new Duty(Activity.WORK, Concert.X, Concert.Z);
				}
				int age = r.identity().age();
				int likes = age < 8 ? 0 : age < 35 ? 55 : age < 65 ? 34 : 15;
				if (hour >= 20.6 + roll(r, day, 8) / 100.0 && hour < Concert.ENDS + roll(r, day, 9) / 300.0 && roll(r, day, 10) < likes && far(r, Concert.X, Concert.Z) < 2400
						&& r.profession().schedule() != Profession.Schedule.BAKERY && r.profession().schedule() != Profession.Schedule.FISHING && r.profession().schedule() != Profession.Schedule.SHIFT) {
					return new Duty(Activity.PASSEGGIATA, Concert.CROWD_X, Concert.CROWD_Z);
				}
			}
			case MOSTRA -> {
				int[] door = hour >= Opening.STARTS && hour < Opening.ENDS ? Opening.place() : null;
				int keen = switch (r.profession()) {
					case INSEGNANTE, AVVOCATO, MEDICO, GIORNALISTA, MAGISTRATO, ARTIGIANO -> 45;
					case IMPIEGATO, PENSIONATO, STUDENTE -> 9;
					default -> 2;
				};
				double from = Opening.STARTS + roll(r, day, 11) / 100.0 * 1.8;
				if (door != null && r.identity().age() >= 14 && roll(r, day, 12) < keen && hour >= from && hour < from + 1) {
					return new Duty(Activity.PASSEGGIATA, door[0], door[1]);
				}
			}
			default -> {
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what one has to do

	/** What somebody has to do now, or null when it is a moment like any other. */
	public static Duty of(Resident r, long clock) {
		return of(r, clock, null);
	}

	private static Duty of(Resident r, long clock, Asking but) {
		if (!read()) {
			return null;
		}
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Fair fair : Fair.all()) {
			if (fair.paese != null || !fair.on(day) || hour < fair.opens - 0.6 || hour >= fair.closes + 0.2) {
				continue;
			}
			Fair.Stall stall = SELLERS.getOrDefault(fair, Map.of()).get(r.id());
			if (stall != null) {
				return new Duty(Activity.WORK, stall.seller().x(), stall.seller().z());
			}
			Duty there = !fair.open(day, hour) ? null : fair == Fairs.MARKET || fair == Fairs.MARKET_SOUTH ? buys(r, day, hour) : fair == Fairs.LANDING ? fresh(r, day, hour) : strolls(fair, r, day, hour);
			if (there != null) {
				return there;
			}
		}
		Duty event = event(r, day, hour);
		if (event != null) {
			return event;
		}
		Duty sea = Bathers.duty(of, r, day, hour);
		if (sea != null) {
			return sea;
		}
		for (Asking a : ASKING) {
			Duty asked = a == but ? null : a.of(r, day, hour);
			if (asked != null) {
				return asked;
			}
		}
		if (hour >= Fresco.FROM && hour < Fresco.TO && r.identity().age() >= 60) {
			sit(day);
			int[] at = SITTING.get(r.id());
			if (at != null && hour >= Fresco.FROM + 0.1 + roll(r, day, 6) / 100.0 * 1.6 && hour < Fresco.TO - roll(r, day, 7) / 100.0 * 1.1) {
				return new Duty(Activity.FRESCO, at[0], at[1]);
			}
		}
		return null;
	}

	/** Whether nobody else asks anything of somebody at a moment, neither a fair nor the events of the day: for who is looking for somebody free. */
	public static boolean libero(Resident r, long day, double hour, Asking but) {
		return of(r, Math.round((day * 24 + hour - 6) * 1000), but) == null;
	}

	/** How long each feature takes to say what it asks of some people at a moment, in nanoseconds, by its name: for the tests that measure. */
	public static Map<String, Long> tempi(List<Resident> people, long clock) {
		Map<String, Long> out = new java.util.TreeMap<>();
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Asking a : ASKING) {
			long began = System.nanoTime();
			for (Resident r : people) {
				a.of(r, day, hour);
			}
			out.merge(a.getClass().getName().replaceAll("^.*\\.([A-Za-z]+)\\$\\$Lambda.*$", "$1"), System.nanoTime() - began, Long::sum);
		}
		long began = System.nanoTime();
		people.forEach(r -> event(r, day, hour));
		out.put("(eventi)", System.nanoTime() - began);
		began = System.nanoTime();
		people.forEach(r -> Bathers.duty(of, r, day, hour));
		out.put("(bagnanti)", System.nanoTime() - began);
		began = System.nanoTime();
		people.forEach(r -> of(r, clock));
		out.put("(tutto)", System.nanoTime() - began);
		return out;
	}

	/** The market, the doors: for the tests and the commands. */
	public static String summary(long day) {
		read();
		sit(day);
		return SELLERS.getOrDefault(Fairs.MARKET, Map.of()).size() + " venditori, " + DOORS.size() + " porte con " + SITTING.size() + " persone";
	}
}
