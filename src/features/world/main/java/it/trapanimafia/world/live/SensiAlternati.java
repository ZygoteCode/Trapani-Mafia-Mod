package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Crossings;
import it.trapanimafia.world.signals.SignalPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * The road works that take half a street (phase 19 [UL-19]): four to six in a cycle of the town, each for two to six days, never two near each other at the
 * same time; a water pipe, a cable or the asphalt done again. One half of the carriageway is closed for eighteen metres, with cones along the middle and
 * barriers at the ends; those who drive take turns on the other half, at two traffic lights on wheels: green for one way, time for the last to come out, green
 * for the other. The streets are real two-way streets of the town with a straight, flat stretch clear of crossings, stops and lights. Where and when is a pure
 * function of the dataset and of the calendar, the same for everybody.
 */
public final class SensiAlternati {
	public enum Lavoro {
		ASFALTO, TUBO, CAVO
	}

	/** Which lamp is on. */
	public enum Luce {
		VERDE, GIALLO, ROSSO
	}

	/** How long the closed part is; from how far before it one goes over to the other half, where one waits, how much of the street the whole takes on each side. */
	public static final double CLOSED = 18, SHIFT = 13, LINE = 17, ROOM = 20;
	/** The seconds of green for each way, of amber after them, and in all until the other way has its green: the last one in has time to come out. */
	public static final int GREEN = 16, AMBER = 3, CLEAR = 13, TURN = 2 * (GREEN + CLEAR);
	/** Two sites open together are at least so far from each other. */
	static final double APART = 500;
	/** The part of the map where the works of the Comune are: the town, not the countryside. */
	private static final int WEST = -900, EAST = 3600, NORTH = -1700, SOUTH = 1700;
	/** What {@link #hand} says where the lights go by themselves. */
	public static final int AUTOMATIC = 9;
	/** Who runs the lights of a site by hand: 1 or -1, the way that has the green, 0 while both wait, {@link #AUTOMATIC} when nobody does. */
	public static volatile ToIntFunction<Sito> hand = s -> AUTOMATIC;

	/** A stretch of a street where there is room: the point of its axis where the closed part begins, the way it goes, half the width of the carriageway. */
	public record Tratto(int road, String name, double x, double z, double ux, double uz, double half) {
	}

	/**
	 * A site: its stretch, the half that is closed (1 the one on the right of who goes along the stretch, -1 the other), what they do, from which day and for
	 * how many.
	 */
	public record Sito(Tratto tratto, int side, Lavoro lavoro, long from, int days) {
		public boolean on(long day) {
			return day >= from && day < from + days;
		}

		public long last() {
			return from + days - 1;
		}

		/** How far along the stretch a point is, 0 where the closed part begins. */
		public double along(double px, double pz) {
			return (px - tratto.x) * tratto.ux + (pz - tratto.z) * tratto.uz;
		}

		/** How far to the right of the axis a point is. */
		public double across(double px, double pz) {
			return (pz - tratto.z) * tratto.ux - (px - tratto.x) * tratto.uz;
		}

		/** The point so far along and so far to the right. */
		public double[] point(double s, double t) {
			return new double[] {tratto.x + tratto.ux * s - tratto.uz * t, tratto.z + tratto.uz * s + tratto.ux * t};
		}

		public int[] cell(double s, double t) {
			double[] p = point(s, t);
			return new int[] {(int) Math.floor(p[0]), (int) Math.floor(p[1])};
		}

		/** Which way somebody going (fx, fz) goes along the stretch: 1, -1, or 0 across it. */
		public int way(double fx, double fz) {
			double d = fx * tratto.ux + fz * tratto.uz;
			return d > 0.7 ? 1 : d < -0.7 ? -1 : 0;
		}

		/** How far somebody going a way still has to the closed part; negative inside it and after. */
		double before(int way, double px, double pz) {
			double s = along(px, pz);
			return way > 0 ? -s : s - CLOSED;
		}
	}

	private static volatile CityData cachedFor;
	private static volatile List<Tratto> stretches = List.of();
	private static volatile long cachedDay = Long.MIN_VALUE;
	private static volatile List<Sito> now = List.of();

	private SensiAlternati() {
	}

	public static void register() {
		SetUps.register(SensiAlternati::setUps);
	}

	// ------------------------------------------------------------------ where

	private static boolean suited(CityData data, Road r) {
		boolean kind = r.kind() == RoadKind.SECONDARY || r.kind() == RoadKind.TERTIARY || r.kind() == RoadKind.UNCLASSIFIED || r.kind() == RoadKind.RESIDENTIAL;
		boolean asphalt = r.surface() == Surface.ASPHALT || r.surface() == Surface.CONCRETE || r.surface() == Surface.DEFAULT && !r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
		return kind && asphalt && r.name() >= 0 && !data.string(r.name()).isBlank() && r.layer() == 0 && r.widthDm() >= 64 && r.widthDm() <= 106 && r.line().size() > 1 && r.hasFlag(CityEnums.FLAG_IN_COMUNE)
				&& !r.hasFlag(CityEnums.FLAG_ONEWAY) && !r.hasFlag(CityEnums.FLAG_BRIDGE) && !r.hasFlag(CityEnums.FLAG_TUNNEL) && !r.hasFlag(CityEnums.FLAG_PASSAGE);
	}

	/** Every stretch of the town with the room for a site. */
	public static List<Tratto> stretches(CityData data, CityIndex index) {
		if (cachedFor == data) {
			return stretches;
		}
		List<Tratto> out = new ArrayList<>();
		for (int r = 0; r < data.roads().size(); r++) {
			Road road = data.roads().get(r);
			if (!suited(data, road)) {
				continue;
			}
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				// not one that runs askew of the blocks: the barriers would stand like steps
				if (len < 2 * ROOM + CLOSED || Math.min(Math.abs(ux), Math.abs(uz)) > 0.42 * len || ax < WEST || ax > EAST || az < NORTH || az > SOUTH) {
					continue;
				}
				ux /= len;
				uz /= len;
				for (double t = ROOM; t + CLOSED + ROOM <= len; t += 3) {
					Tratto at = new Tratto(r, data.string(road.name()), ax + ux * t, az + uz * t, ux, uz, road.widthDm() / 20.0);
					if (free(data, index, at)) {
						out.add(at);
						break;
					}
				}
			}
		}
		stretches = List.copyOf(out);
		cachedFor = data;
		return stretches;
	}

	private static double distance(Tratto t, double x, double z) {
		double s = Math.clamp((x - t.x) * t.ux + (z - t.z) * t.uz, -ROOM, CLOSED + ROOM);
		return Math.hypot(x - t.x - t.ux * s, z - t.z - t.uz * s);
	}

	/** Whether nothing comes in the way of a site: no other street, no crossing, no bus stop, no traffic light, no slope; and there are houses. */
	private static boolean free(CityData data, CityIndex index, Tratto t) {
		int level = CityTerrain.streetY((int) Math.floor(t.x), (int) Math.floor(t.z));
		for (double s = -ROOM; s <= CLOSED + ROOM; s += 4) {
			double x = t.x + t.ux * s, z = t.z + t.uz * s;
			if (CityTerrain.streetY((int) Math.floor(x), (int) Math.floor(z)) != level) {
				return false;
			}
			for (int o : index.roads((int) x - 14, (int) z - 14, (int) x + 14, (int) z + 14)) {
				Road other = data.roads().get(o);
				if (o != t.road && other.kind().carriesCars() && other.line().distance(x * 10, z * 10) < other.widthDm() / 2.0 + t.half * 10 + 10) {
					return false;
				}
			}
		}
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			if (distance(t, c.x(), c.z()) < t.half + 3) {
				return false;
			}
		}
		for (BusStops.Zone z : BusStops.zones(data, index)) {
			if (distance(t, z.x(), z.z()) < t.half + 5) {
				return false;
			}
		}
		for (SignalPlan.Signal s : SignalPlan.of(data, index)) {
			if (distance(t, s.x(), s.z()) < 12) {
				return false;
			}
		}
		double mx = t.x + t.ux * CLOSED / 2, mz = t.z + t.uz * CLOSED / 2;
		return index.buildings((int) mx - 30, (int) mz - 30, (int) mx + 30, (int) mz + 30).length >= 5 && clear(data, index, t);
	}

	/** Whether the whole width is there with its pavements: no house comes into the carriageway of the map, as in some narrow streets. */
	private static boolean clear(CityData data, CityIndex index, Tratto t) {
		for (double s = -LINE; s <= CLOSED + LINE; s += 1.5) {
			for (int side = -1; side <= 1; side += 2) {
				for (double off = t.half - 0.6; off <= t.half + 1.9; off += 0.8) {
					int x = (int) Math.floor(t.x + t.ux * s - t.uz * off * side), z = (int) Math.floor(t.z + t.uz * s + t.ux * off * side);
					for (int b : index.buildings(x, z, x, z)) {
						if (data.buildings().get(b).shape().containsBlock(x, z)) {
							return false;
						}
					}
				}
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ when

	/** The sites of a cycle of the calendar, all within it. */
	public static List<Sito> of(CityData data, CityIndex index, long cycle) {
		List<Tratto> all = new ArrayList<>(stretches(data, index));
		all.sort(Comparator.comparingLong(t -> CityHash.mix(t.road * 0x9E3779B97F4A7C15L ^ Math.round(t.x) * 31 ^ cycle * 0x51ED270B0A1L)));
		int wanted = 4 + (int) Math.floorMod(CityHash.mix(cycle * 7919 + 19), 3L);
		List<Sito> out = new ArrayList<>();
		for (Tratto t : all) {
			if (out.size() >= wanted) {
				break;
			}
			long seed = CityHash.mix(t.road * 131L ^ cycle * 65_537);
			int days = 2 + (int) Math.floorMod(seed, 5L);
			long from = cycle * CityCalendar.CYCLE + Math.floorMod(seed >>> 8, (long) CityCalendar.CYCLE - days);
			Sito s = new Sito(t, (seed >>> 20 & 1) == 0 ? 1 : -1, Lavoro.values()[(int) Math.floorMod(seed >>> 24, 3L)], from, days);
			boolean near = false;
			for (Sito o : out) {
				near |= s.from <= o.last() && o.from <= s.last() && Math.hypot(t.x - o.tratto.x, t.z - o.tratto.z) < APART || t.name.equals(o.tratto.name);
			}
			if (!near) {
				out.add(s);
			}
		}
		return List.copyOf(out);
	}

	/** The sites open on a day. */
	public static List<Sito> today(long day) {
		if (day == cachedDay) {
			return now;
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		synchronized (SensiAlternati.class) {
			if (day != cachedDay) {
				now = of(city.data(), city.index(), Math.floorDiv(day, (long) CityCalendar.CYCLE)).stream().filter(s -> s.on(day)).toList();
				cachedDay = day;
			}
			return now;
		}
	}

	/** Whether a place is taken by a site or by its approaches: no car is parked there. */
	public static boolean covers(long day, double x, double z) {
		for (Sito s : today(day)) {
			double along = s.along(x, z);
			if (along > -SHIFT && along < CLOSED + SHIFT && Math.abs(s.across(x, z)) < s.tratto.half + 2) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ who goes

	/** The lamp those who go a way (1 or -1) see at a moment, in seconds of the clock of the lights. Pure but for who runs them by hand. */
	public static Luce lamp(Sito s, int way, long seconds) {
		int by = hand.applyAsInt(s);
		if (by != AUTOMATIC) {
			return by == way ? Luce.VERDE : Luce.ROSSO;
		}
		long t = Math.floorMod(seconds + s.tratto.road * 7L + (way > 0 ? 0 : GREEN + CLEAR), (long) TURN);
		return t < GREEN ? Luce.VERDE : t < GREEN + AMBER ? Luce.GIALLO : Luce.ROSSO;
	}

	/** The site at whose line who is at (x, z) going (fx, fz) has just arrived; null where there is none. */
	public static Sito atLine(long day, double x, double z, double fx, double fz) {
		for (Sito s : today(day)) {
			int way = s.way(fx, fz);
			if (way == 0 || Math.abs(s.across(x, z)) > s.tratto.half + 1) {
				continue;
			}
			double to = s.before(way, x, z) - LINE;
			if (to >= 0 && to < 4) {
				return s;
			}
		}
		return null;
	}

	/** Whether who is at (x, z) going (fx, fz) has to wait at the light of a site: at the line, and not green. */
	public static boolean waits(long day, double x, double z, double fx, double fz, long seconds) {
		Sito s = atLine(day, x, z, fx, fz);
		return s != null && lamp(s, s.way(fx, fz), seconds) != Luce.VERDE;
	}

	/** Whether who is at (x, z) going (fx, fz) must keep to the other half of the street, because theirs is closed just ahead. */
	public static boolean aside(long day, double x, double z, double fx, double fz) {
		for (Sito s : today(day)) {
			int way = s.way(fx, fz);
			if (way == s.side && Math.abs(s.across(x, z)) <= s.tratto.half + 1) {
				double to = s.before(way, x, z);
				if (to <= SHIFT && to > -CLOSED - 3) {
					return true;
				}
			}
		}
		return false;
	}

	/** The site whose half street, from one line to the other, holds a point; null where there is none. */
	public static Sito inside(long day, double x, double z) {
		for (Sito s : today(day)) {
			double along = s.along(x, z);
			if (along > -LINE && along < CLOSED + LINE && Math.abs(s.across(x, z)) <= s.tratto.half + 1) {
				return s;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what is put there

	/** The side of the blocks one looks at going along the stretch. */
	public static int facing(Sito s) {
		Tratto t = s.tratto;
		return Math.abs(t.ux) > Math.abs(t.uz) ? t.ux > 0 ? 1 : 3 : t.uz > 0 ? 2 : 0;
	}

	/** Where the light those who go a way see may stand: on their right, at the edge of the pavement, a little after the line; where there is a tree or a pole, a step on. */
	public static List<int[]> lights(Sito s, int way) {
		return places(s, way, -1.5);
	}

	/** The places on the pavement to the right of who goes a way, so far before the line and thereabouts. */
	private static List<int[]> places(Sito s, int way, double before) {
		List<int[]> out = new ArrayList<>();
		for (double off : new double[] {0.6, 1.5}) {
			for (double step : new double[] {0, -1.2, 1.2, -2.4, 2.4}) {
				double a = LINE + before + step;
				out.add(s.cell(way > 0 ? -a : CLOSED + a, way * (s.tratto.half + off)));
			}
		}
		return out;
	}

	/** Whether the asphalt is being laid on a day: the last of a site that does it again. */
	public static boolean fresh(Sito s, long day) {
		return s.lavoro == Lavoro.ASFALTO && day == s.last();
	}

	/** A place along the closed part, measured from the end where the machine stands: the one that has the kerb on its right. */
	public static double mirrored(Sito s, double a) {
		return s.side > 0 ? a : CLOSED - a;
	}

	/** The columns of the carriageway that are dug, milled or freshly laid on a day. */
	public static List<int[]> dug(Sito s) {
		Map<Long, int[]> out = new LinkedHashMap<>();
		double from = s.lavoro == Lavoro.ASFALTO ? 0.9 : 1.75, to = s.lavoro == Lavoro.ASFALTO ? s.tratto.half - 0.4 : 1.75;
		for (double a = s.lavoro == Lavoro.ASFALTO ? 2 : 5; a <= (s.lavoro == Lavoro.ASFALTO ? CLOSED - 2 : CLOSED - 6); a += 0.5) {
			for (double t = from; t <= to; t += 0.5) {
				int[] c = s.cell(mirrored(s, a), s.side * t);
				double off = s.across(c[0] + 0.5, c[1] + 0.5) * s.side;
				// whole columns of the closed half: not the kerb, not the half that is open
				if (off >= 0.5 && off <= s.tratto.half - 0.6) {
					out.putIfAbsent((long) c[0] << 32 | c[1] & 0xFFFFFFFFL, c);
				}
			}
		}
		return List.copyOf(out.values());
	}

	private static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Sito s : today(day)) {
			site(out, s, day);
		}
		return out;
	}

	private static void site(List<SetUps.SetUp> out, Sito s, long day) {
		String id = "alternato/" + s.tratto.road + "/";
		int ahead = facing(s), back = ahead + 2 & 3;
		double half = s.tratto.half;
		// the ground: dug for a pipe or a cable, milled and then laid again for the asphalt
		boolean fresh = fresh(s, day);
		List<int[]> dug = dug(s);
		int[] first = dug.getFirst();
		out.add(new SetUps.SetUp(id + "suolo", first[0], first[1], 0, 24, () -> {
			BlockState ground = s.lavoro == Lavoro.ASFALTO ? StradaBlock.at((fresh ? Materiali.ASFALTO_FRESCO : Materiali.ASFALTO_FRESATO).defaultBlockState(), fresh ? StradaBlock.LOW : 2)
					: StradaBlock.at(Materiali.SCAVO.defaultBlockState(), 0);
			Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
			for (int[] c : dug) {
				blocks.put(new BlockPos(c[0], CityTerrain.streetY(c[0], c[1]), c[1]), ground);
			}
			return blocks;
		}));
		// the barriers across the closed half at its two ends, looking at who comes, and the cones along the middle and in a slant before the ends
		double lo = s.side > 0 ? 0.9 : -half + 0.3, hi = s.side > 0 ? half - 0.3 : -0.9;
		for (int end = 0; end < 2; end++) {
			int looks = end == 0 ? back : ahead, r = Fair.right(looks);
			int[] at = s.cell(end == 0 ? 0.6 : CLOSED - 0.6, end == 0 ? hi : lo);
			for (int k = 0; k < Math.max(1, (int) ((hi - lo + 0.6) / 2)); k++) {
				piece(out, id, "transenna", at[0] + Fair.dx(r) * 2 * k, at[1] + Fair.dz(r) * 2 * k, looks);
			}
			for (int k = 1; k <= 3; k++) {
				double off = 1.6 * k;
				cone(out, id, s.cell(end == 0 ? -off : CLOSED + off, s.side * (0.5 + (half - 0.9) * k / 4)), ahead);
			}
		}
		for (double a = 1.8; a < CLOSED - 1; a += 2) {
			cone(out, id, s.cell(a, s.side * 0.5), ahead);
		}
		if (s.lavoro != Lavoro.ASFALTO) {
			// the heaps of earth beside the hole, the pipes or the drum of cable at the end of it
			for (double a = 5; a <= CLOSED - 7; a += 2) {
				piece(out, id, "cumulo_terra", s.cell(mirrored(s, a), s.side * (half - 0.6)), ahead);
			}
			piece(out, id, s.lavoro == Lavoro.TUBO ? "tubi_cantiere" : "bobina_cavo", s.cell(mirrored(s, CLOSED - 3), s.side * (half - 0.9)), ahead);
		}
		// for who comes, each way: the men at work, the narrow street with the light, then the light
		for (int way = 1; way >= -1; way -= 2) {
			int looks = way > 0 ? back : ahead;
			anywhere(out, id, "cartello_lavori", places(s, way, 12), looks);
			anywhere(out, id, "cartello_alternato", places(s, way, 6), looks);
			anywhere(out, id, "semaforo_mobile", lights(s, way), looks);
		}
	}

	private static void cone(List<SetUps.SetUp> out, String id, int[] at, int way) {
		piece(out, id, "cono_stradale", at, way);
	}

	/** A piece at the first of some places that is free. */
	private static void anywhere(List<SetUps.SetUp> out, String id, String name, List<int[]> places, int way) {
		List<java.util.function.Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>();
		for (int[] p : places) {
			all.add(() -> new Pieces().add(name, p[0], CityTerrain.streetY(p[0], p[1]) + 1, p[1], way).blocks());
		}
		out.add(new SetUps.SetUp(id + out.size(), places.getFirst()[0], places.getFirst()[1], 0, 24, all.getFirst(), List.copyOf(all.subList(1, all.size()))));
	}

	private static void piece(List<SetUps.SetUp> out, String id, String name, int[] at, int way) {
		piece(out, id, name, at[0], at[1], way);
	}

	private static void piece(List<SetUps.SetUp> out, String id, String name, int x, int z, int way) {
		out.add(new SetUps.SetUp(id + out.size(), x, z, 0, 24, () -> new Pieces().add(name, x, CityTerrain.streetY(x, z) + 1, z, way).blocks()));
	}
}
