package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.gen.Fronts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The stairs of a house (IN-03): two flights side by side with their landings, a metre wide as they are, in a well of their own
 * that goes on up to the terrace and comes out in a little cabin; in the small houses one straight flight along a wall; where
 * there is no room for either the spiral of two blocks by two, or a ladder.
 * <p>
 * A flight climbs a block a step. Under a floor only three blocks higher one would hit one's head: there the steps are half as
 * high and twice as many.
 */
public final class Stairs {
	public enum Kind {
		NONE, DOGLEG, STRAIGHT, SPIRAL, LADDER
	}

	/** What a column is to the stairs: a step or the space over it, the landing at each floor, the one halfway, the wall round them. */
	static final byte FLIGHT = 1, LANDING = 2, HALFWAY = 3, RING = 4;
	/** How far from the door the stairs are looked for, in steps, and how long a flight may be. */
	private static final int REACH = 18, LONGEST = 6;

	private final Plot p;
	public final Kind kind;
	/** The first column, the way the first flight climbs, the way to the second one, the columns of a flight without the landings. */
	final int origin, up, across, run;
	/** Whether they go on to the terrace. */
	final boolean roof;
	final byte[] role;
	/** The column behind the door they serve. */
	final int gate;
	/** Where the cabin on the terrace opens: the column of its door and the way out; -1 where the stairs stop at the last floor. */
	final int cabin, cabinWay;

	/** What they take from the house; the less the better. */
	private double cost;

	private static final Try NONE = new Try(Kind.NONE, 0, 0, 1, 0, 0);

	private record Try(Kind kind, int origin, int up, int across, int run, double cost) {
	}

	private Stairs(Plot p, Try t, int gate) {
		this.p = p;
		this.kind = t.kind;
		this.origin = t.origin;
		this.up = t.up;
		this.across = t.across;
		this.run = t.run;
		this.gate = gate;
		role = new byte[p.kind.length];
		switch (kind) {
			case DOGLEG -> {
				for (int v = 0; v < 2; v++) {
					for (int u = 0; u <= run + 1; u++) {
						role[at(u, v)] = u == 0 ? LANDING : u <= run ? FLIGHT : HALFWAY;
					}
				}
				for (int i = 0; i < role.length; i++) {
					if (p.kind[i] == Plot.ROOM && role[i] == 0 && touches(i)) {
						role[i] = RING;
					}
				}
			}
			case STRAIGHT -> {
				for (int u = 1; u <= run; u++) {
					role[at(u, 0)] = FLIGHT;
				}
			}
			case SPIRAL -> {
				for (int k = 0; k < 4; k++) {
					role[turn(k)] = FLIGHT;
				}
			}
			case LADDER -> role[origin] = FLIGHT;
			default -> {
			}
		}
		int door = -1, way = -1;
		for (int[] e : kind == Kind.DOGLEG && p.height - p.floors[p.levels - 1] <= 2 * run && rises(p.height - p.floors[p.levels - 1]) <= run ? exits() : new int[0][]) {
			if (p.kind[e[0] + p.step[e[1]]] == Plot.ROOM) {
				door = e[0];
				way = e[1];
				break;
			}
		}
		cabin = door;
		cabinWay = way;
		roof = door >= 0;
	}

	/** Whether they are where they should: near the door, and the house still in one piece. */
	public boolean good() {
		return kind != Kind.NONE && cost < 40;
	}

	public double cost() {
		return cost;
	}

	/** Whether they go on up to the terrace. */
	public boolean terrace() {
		return roof;
	}

	/** What stands behind each column of a front: 0 the rooms, 1 the stairs or the wall round them, 2 their landings halfway up. */
	public byte[] behind(Fronts.Front f) {
		byte[] out = new byte[f.length()];
		for (int c = 0; c < out.length; c++) {
			int x = f.x(c) - f.side.dx, z = f.z(c) - f.side.dz;
			byte r = p.inside(x, z) ? role[p.index(x, z)] : 0;
			out[c] = (byte) (r == 0 ? 0 : r == HALFWAY && Plot.DX[up] == f.side.dx && Plot.DZ[up] == f.side.dz ? 2 : 1);
		}
		return out;
	}

	/** The heights over the street of the windows that light the landings halfway up. */
	public int[] landings() {
		int[] out = new int[kind == Kind.DOGLEG ? p.levels - 1 : 0];
		for (int k = 0; k < out.length; k++) {
			out[k] = halfway(k);
		}
		return out;
	}

	/** Whether a column touches the well, corners included. */
	private boolean touches(int i) {
		for (int dz = -p.w; dz <= p.w; dz += p.w) {
			for (int dx = -1; dx <= 1; dx++) {
				byte r = role[i + dz + dx];
				if (r == FLIGHT || r == LANDING || r == HALFWAY) {
					return true;
				}
			}
		}
		return false;
	}

	private int at(int u, int v) {
		return origin + u * p.step[up] + v * p.step[across];
	}

	/** The columns of the spiral in the order of its steps: north-west, north-east, south-east, south-west. */
	private int turn(int k) {
		return origin + (k == 1 || k == 2 ? 1 : 0) + (k >= 2 ? p.w : 0);
	}

	/** The columns a flight takes to climb half of {@code high} blocks. */
	private static int rises(int high) {
		return high == 3 ? 3 : (high + 1) / 2;
	}

	/** The ways off the landing of a well: {the column in the wall round it, the way out}, the best first. */
	int[][] exits() {
		int back = up + 2 & 3;
		return new int[][] {{at(0, 1) + p.step[back], back}, {at(0, 0) + p.step[back], back}, {at(0, 1) + p.step[across], across}, {at(0, 0) + p.step[across + 2 & 3], across + 2 & 3}};
	}

	/** Whether a column is of the stairs at a storey, and not of the rooms. */
	boolean takes(int storey, int i) {
		byte r = role[i];
		if (r == 0) {
			return false;
		}
		if (kind == Kind.STRAIGHT && storey == p.levels - 1) {
			return hole(i);
		}
		return true;
	}

	/** Whether the floors are open over a column, for the head of who climbs. */
	private boolean hole(int i) {
		if (kind != Kind.STRAIGHT) {
			return role[i] == FLIGHT || role[i] == HALFWAY;
		}
		for (int u = 1; u <= run; u++) {
			if (at(u, 0) == i) {
				return u >= first();
			}
		}
		return false;
	}

	/** The first step of a straight flight that has no floor over it. */
	private int first() {
		int low = Integer.MAX_VALUE;
		for (int k = 0; k < p.levels - 1; k++) {
			int high = p.floors[k + 1] - p.floors[k];
			low = Math.min(low, high == 3 ? 1 : Math.max(1, high - 3));
		}
		return low;
	}

	// ------------------------------------------------------------------ where they stand

	/**
	 * Finds the place of the stairs: near the door, off the windows, along a blind wall, where they cut the house up the least.
	 *
	 * @param gate  the column behind the door they serve
	 * @param flats whether each floor is a dwelling of its own, so that the stairs want their well
	 */
	public static Stairs place(Plot p, int gate, boolean flats) {
		if (p.levels < 2 || gate < 0 || p.rooms < 5) {
			return new Stairs(p, NONE, gate); // a cupboard with a window
		}
		boolean[] free = p.free(0);
		free[gate] = true;
		int[] dist = p.walk(gate, free);
		List<Try> tries = new ArrayList<>();
		int steep = 0, tall = 0;
		for (int k = 0; k < p.levels - 1; k++) {
			int high = p.floors[k + 1] - p.floors[k];
			steep = Math.max(steep, rises(high));
			tall = Math.max(tall, high == 3 ? 6 : high);
		}
		int last = rises(p.height - p.floors[p.levels - 1]);
		if (steep <= LONGEST) {
			doglegs(p, free, dist, Math.max(steep, Math.min(last, LONGEST)), flats, tries);
			if (last > steep) {
				doglegs(p, free, dist, steep, flats, tries); // shorter, and no way up to the terrace
			}
		}
		if (p.levels <= 3 && tall <= LONGEST + 1) {
			straights(p, free, dist, tall, flats ? 7 : 0, tries);
		}
		Stairs best = best(p, tries, free, gate, flats, null);
		if (best == null || best.cost > 20) {
			tries.clear();
			spirals(p, free, dist, tries);
			best = best(p, tries, free, gate, flats, best);
		}
		if (best == null) {
			tries.clear();
			ladders(p, free, dist, tries);
			best = best(p, tries, free, gate, flats, null);
		}
		return best != null ? best : new Stairs(p, NONE, gate);
	}

	/** The least costly of the first few tries, once what each takes from the house is counted too; {@code known} if none beats it. */
	private static Stairs best(Plot p, List<Try> tries, boolean[] free, int gate, boolean flats, Stairs known) {
		tries.sort(Comparator.comparingDouble(Try::cost));
		Stairs best = known;
		for (int k = 0, tried = 0; k < tries.size() && tried < 12; k++) {
			Try t = tries.get(k);
			if (best != null && t.cost >= best.cost) {
				break;
			}
			Stairs s = new Stairs(p, t, gate);
			if (p.hall >= 0 && p.hall != gate && s.role[p.hall] != 0) {
				continue; // the stairs of the dwellings over a shop do not stand behind the door of the shop
			}
			if (!flats && s.role[gate] != 0 || s.role[gate] == FLIGHT || s.role[gate] == HALFWAY) {
				continue; // one comes in through a room, not through the wall of the stairs; in the flats the hall goes by them
			}
			tried++;
			s.cost = t.cost + s.waste(free, flats);
			if (s.cost < 400 && (best == null || s.cost < best.cost)) {
				best = s;
			}
		}
		return best;
	}

	/** Every well of two flights near the door, with what it costs. */
	private static void doglegs(Plot p, boolean[] free, int[] dist, int run, boolean flats, List<Try> out) {
		int long1 = run + 1;
		for (int up = 0; up < 4; up++) {
			int s = p.step[up], back = up + 2 & 3;
			for (int turn = 1; turn <= 3; turn += 2) {
				int across = up + turn & 3, t = p.step[across];
				next:
				for (int o = 0; o < free.length; o++) {
					if (!free[o] || dist[o] < 0 || dist[o] > REACH || !free[o + t]) {
						continue;
					}
					int x = o % p.w + Plot.DX[up] * long1, z = o / p.w + Plot.DZ[up] * long1;
					if (x < 1 || z < 1 || x >= p.w - 1 || z >= p.h - 1) {
						continue;
					}
					for (int u = long1; u > 0; u--) {
						if (!free[o + u * s] || !free[o + u * s + t]) {
							continue next;
						}
					}
					// the landing opens onto a room, not onto a wall
					int ways = 0;
					for (int[] e : new int[][] {{o + p.step[back], back}, {o + t + p.step[back], back}, {o - t, across + 2 & 3}, {o + 2 * t, across}}) {
						ways += free[e[0]] && free[e[0] + p.step[e[1]]] ? 1 : 0;
					}
					if (ways == 0) {
						continue;
					}
					int taken = 2 * (run + 2), windows = 0, slivers = 0;
					for (int u = 0; u <= long1; u++) {
						for (int v = 0; v < 2; v++) {
							int flank = v == 0 ? across + 2 & 3 : across, i = o + u * s + v * t, n = i + p.step[flank];
							if (free[n]) {
								taken++;
								slivers += !free[n + p.step[flank]] ? 1 : 0;
							} else if ((p.open[n] & 1 << flank) != 0) {
								windows++;
							}
						}
					}
					boolean front = false;
					for (int v = 0; v < 2; v++) {
						int n = o + long1 * s + v * t + s;
						if (free[n]) {
							taken++;
						} else if ((p.open[n] & 1 << up) != 0) {
							front = true;
							windows++;
						}
					}
					// the blocks of flats show their stairs on the front, with a window at each landing
					double light = flats && front && p.levels >= 4 ? windows * 1.2 - 8 : windows * 1.2;
					double cost = taken * 0.55 + dist[o] * 0.5 + light + slivers * 1.5 - ways * 0.4 - (flats ? 4 : 0) + (p.rooms < 40 ? 4 : 0);
					out.add(new Try(Kind.DOGLEG, o, up, across, run, cost));
				}
			}
		}
	}

	/** Every straight flight along a wall near the door. */
	private static void straights(Plot p, boolean[] free, int[] dist, int run, double more, List<Try> out) {
		for (int up = 0; up < 4; up++) {
			int s = p.step[up];
			for (int turn = 1; turn <= 3; turn += 2) {
				int across = up + turn & 3, wall = p.step[across];
				next:
				for (int o = 0; o < free.length; o++) {
					if (!free[o] || dist[o] < 0 || dist[o] > REACH) {
						continue;
					}
					int x = o % p.w + Plot.DX[up] * (run + 1), z = o / p.w + Plot.DZ[up] * (run + 1);
					if (x < 1 || z < 1 || x >= p.w - 1 || z >= p.h - 1) {
						continue;
					}
					int along = 0, windows = 0;
					for (int u = 1; u <= run + 1; u++) {
						int i = o + u * s;
						if (!free[i] || !free[i - wall]) {
							continue next; // one must be able to walk beside it
						}
						if (!free[i + wall]) {
							along++;
							windows += (p.open[i + wall] & 1 << across) != 0 ? 1 : 0;
						}
					}
					if (along < run) {
						continue;
					}
					out.add(new Try(Kind.STRAIGHT, o, up, across, run, (run + 2) * 0.55 + dist[o] * 0.5 + windows * 1.2 + more + (p.levels - 2) * 4));
				}
			}
		}
	}

	private static void spirals(Plot p, boolean[] free, int[] dist, List<Try> out) {
		for (int o = 0; o < free.length; o++) {
			if (free[o] && dist[o] >= 0 && dist[o] <= REACH && free[o + 1] && free[o + p.w] && free[o + p.w + 1]) {
				int walls = (free[o - 1] ? 0 : 1) + (free[o - p.w] ? 0 : 1) + (free[o + 2] ? 0 : 1) + (free[o + 2 * p.w + 1] ? 0 : 1);
				out.add(new Try(Kind.SPIRAL, o, 0, 1, 2, 12 + dist[o] * 0.5 - walls));
			}
		}
	}

	private static void ladders(Plot p, boolean[] free, int[] dist, List<Try> out) {
		for (int o = 0; o < free.length; o++) {
			for (int d = 0; d < 4 && free[o] && dist[o] >= 0; d++) {
				if (!free[o + p.step[d]]) {
					out.add(new Try(Kind.LADDER, o, d, d + 1 & 3, 1, dist[o] == 0 ? 30 : dist[o]));
				}
			}
		}
	}

	/** Where the last step of the spiral lets one off, by its column: {x, z} from the north-west one. */
	private static final int[][][] STEP_OFF = {{{-1, 0}, {0, -1}}, {{1, -1}, {2, 0}}, {{2, 1}, {1, 2}}, {{0, 2}, {-1, 1}}};

	/** The columns where one sets foot on a storey, coming up: outside the well, beyond the wall round it. */
	/** Where one gets on and off at a storey: the columns that must stay free. */
	int[] steps(int storey) {
		if (storey == 0) {
			return feet();
		}
		int[] off = arrivals(storey);
		if (kind != Kind.STRAIGHT || storey >= p.levels - 1) {
			return off;
		}
		// the next flight starts where the one below does, at the other end
		return new int[] {off[0], feet()[0]};
	}

	int[] arrivals(int storey) {
		switch (kind) {
			case DOGLEG -> {
				int[][] exits = exits();
				int[] out = new int[4];
				for (int k = 0; k < 4; k++) {
					out[k] = exits[k][0] + p.step[exits[k][1]];
				}
				return out;
			}
			case STRAIGHT -> {
				return new int[] {at(run + 1, 0)};
			}
			case SPIRAL -> {
				int[][] off = STEP_OFF[(p.floors[storey] - 1) % 4];
				return new int[] {origin + off[0][0] + off[0][1] * p.w, origin + off[1][0] + off[1][1] * p.w};
			}
			case LADDER -> {
				return new int[] {origin + p.step[up + 2 & 3], origin + p.step[across], origin + p.step[across + 2 & 3]};
			}
			default -> {
				return new int[0];
			}
		}
	}

	/** The columns from which one starts to climb at the street. */
	int[] feet() {
		return switch (kind) {
			case DOGLEG -> new int[] {at(0, 0), at(0, 1)};
			case STRAIGHT -> new int[] {at(0, 0)};
			case SPIRAL -> new int[] {turn(3) - 1, turn(3) + p.w};
			case LADDER -> new int[] {origin + p.step[up + 2 & 3], origin + p.step[across], origin + p.step[across + 2 & 3]};
			case NONE -> new int[0];
		};
	}

	/** What is lost of the house once the stairs are there: the columns one cannot reach any more, at the street and upstairs. */
	private double waste(boolean[] free, boolean flats) {
		boolean[] ground = free.clone(), above = free.clone();
		int rest = 0;
		for (int i = 0; i < role.length; i++) {
			if (role[i] == FLIGHT || role[i] == HALFWAY || role[i] == RING && !flats) {
				ground[i] = false; // in the flats the hall goes by the flights, elsewhere their wall is in the way
			}
			if (role[i] == FLIGHT && hole(i) || role[i] == HALFWAY || role[i] == LANDING || role[i] == RING) {
				above[i] = false;
			}
			rest += above[i] ? 1 : 0;
		}
		if (kind == Kind.DOGLEG && !flats) {
			for (int[] e : exits()) {
				ground[e[0]] = free[e[0]] && free[e[0] + p.step[e[1]]];
			}
		}
		int[] walk = p.walk(gate, ground);
		int foot = Integer.MAX_VALUE, street = 0;
		for (int f : feet()) {
			foot = walk[f] >= 0 ? Math.min(foot, walk[f]) : foot;
		}
		if (foot == Integer.MAX_VALUE) {
			return 1000;
		}
		for (int i = 0; i < walk.length; i++) {
			street += ground[i] && walk[i] < 0 ? 1 : 0;
		}
		boolean[] reached = new boolean[above.length];
		int seen = 0, wings = 0;
		for (int s : arrivals(1)) {
			if (above[s] && !reached[s]) {
				int[] d = p.walk(s, above);
				int size = 0;
				for (int i = 0; i < d.length; i++) {
					if (d[i] >= 0) {
						reached[i] = true;
						size++;
					}
				}
				seen += size;
				wings += size >= 25 ? 1 : 0;
			}
		}
		return seen == 0 ? 1000 : (rest - seen) * 0.7 + street * 0.4 + foot * 0.2 - (wings > 1 ? 1 : 0);
	}

	// ------------------------------------------------------------------ what they are made of

	/**
	 * Writes the steps, the landings and the holes in the floors, over what the rooms have written.
	 *
	 * @param stuff the stone of the steps: a block with its half slab and its stairs
	 * @param inner the plaster of the inner walls, under the flights of the ground floor
	 */
	void build(Voxels out, String stuff, String inner) {
		switch (kind) {
			case DOGLEG -> {
				for (int k = 0; k < (roof ? p.levels : p.levels - 1); k++) {
					for (int u = 1; u <= run + 1; u++) {
						out.set(at(u, 0), p.floors[k + 1], AIR);
						out.set(at(u, 1), p.floors[k + 1], AIR);
					}
				}
				for (int k = 0; k < (roof ? p.levels : p.levels - 1); k++) {
					flights(out, stuff, k);
				}
			}
			case STRAIGHT -> {
				for (int k = 0; k < p.levels - 1; k++) {
					int floor = p.floors[k], high = p.floors[k + 1] - floor, steps = high == 3 ? 6 : high;
					for (int u = first(); u <= steps; u++) {
						out.set(at(u, 0), p.floors[k + 1], AIR);
					}
					for (int s = 1; s <= steps; s++) {
						if (high == 3) {
							out.set(at(s, 0), floor + (s + 1) / 2, half(stuff, s % 2 == 0));
						} else {
							out.set(at(s, 0), floor + s, step(stuff, up));
						}
					}
				}
				rails(out);
			}
			case SPIRAL -> {
				for (int k = 1; k < p.levels; k++) {
					for (int c = 0; c < 4; c++) {
						out.set(turn(c), p.floors[k], AIR);
					}
				}
				for (int m = 0; m < p.floors[p.levels - 1]; m++) {
					out.set(turn(m % 4), 1 + m, step(stuff, m % 4)); // north, east, south, west: the way one goes
				}
			}
			case LADDER -> {
				for (int y = 1; y <= p.floors[p.levels - 1]; y++) {
					out.set(origin, y, "minecraft:ladder[facing=" + Plot.WAY[up + 2 & 3] + "]");
				}
			}
			default -> {
			}
		}
		// under the steps of the ground floor the wall is full
		for (int i = 0; i < role.length; i++) {
			if (kind != Kind.LADDER && (role[i] == FLIGHT || role[i] == HALFWAY) && !(kind == Kind.SPIRAL && i == turn(3))) {
				int y = 1;
				while (y < p.height && (out.empty(i, y) || AIR.equals(out.get(i, y)))) {
					y++;
				}
				for (int under = 1; under < y && y <= p.floors[1]; under++) {
					out.set(i, under, inner);
				}
			}
		}
	}

	/**
	 * The railing of a straight flight, on the side where it is open to a room, and round its well on the last floor: nobody falls
	 * in. The low storeys, whose steps are half as high, go without on the flight.
	 */
	private void rails(Voxels out) {
		int side = 0;
		for (int d : new int[] {1, 3}) {
			int n = at(1, 0) + p.step[up + d & 3];
			side = side == 0 && p.kind[n] == Plot.ROOM ? d : side;
		}
		String mod = "trapani_mafia:ringhiera_";
		for (int k = 0; k < p.levels - 1 && side != 0; k++) {
			int floor = p.floors[k], high = p.floors[k + 1] - floor;
			for (int s = 1; s < high && high != 3; s++) {
				if (out.empty(at(s, 0), floor + s + 1) || AIR.equals(out.get(at(s, 0), floor + s + 1))) {
					out.set(at(s, 0), floor + s + 1, mod + (side == 1 ? "rampa" : "rampa_sinistra") + "[facing=" + Plot.WAY[up] + "]");
				}
			}
		}
		int top = p.floors[p.levels - 1], steps = top - p.floors[p.levels - 2], back = up + 2 & 3, open = up + side & 3;
		steps = steps == 3 ? 6 : steps;
		for (int u = first(); u < steps; u++) {
			String rail;
			if (u > first()) {
				rail = side == 0 ? null : "vano[facing=" + Plot.WAY[open];
			} else if (side == 0) {
				rail = "vano[facing=" + Plot.WAY[back];
			} else {
				// the corner piece stands along the side it looks at and the one on its right
				rail = "vano_angolo[facing=" + Plot.WAY[(back + 1 & 3) == open ? back : open];
			}
			if (rail != null && (out.empty(at(u, 0), top + 1) || AIR.equals(out.get(at(u, 0), top + 1)))) {
				out.set(at(u, 0), top + 1, mod + rail + "]");
			}
		}
	}

	static final String AIR = "minecraft:air";

	private static String step(String stuff, int way) {
		return stuff + "_scala[facing=" + Plot.WAY[way] + ",half=bottom,shape=straight]";
	}

	private static String half(String stuff, boolean top) {
		return stuff + "_lastra[type=" + (top ? "top" : "bottom") + "]";
	}

	/** The two flights from a floor to the next, and the landing between them. */
	private void flights(Voxels out, String stuff, int k) {
		int floor = p.floors[k], high = p.floors[k + 1] - floor, rise = rises(high), back = up + 2 & 3;
		if (high == 3) {
			String rest = half(stuff, false);
			for (int u = 1; u <= run + 1; u++) {
				out.set(at(u, 0), floor + (u == 1 || u == 2 ? 1 : 2), half(stuff, u == 2));
				out.set(at(u, 1), floor + (u >= 4 || u == 3 ? 2 : 3), u >= 4 ? rest : half(stuff, u != 2));
			}
			return;
		}
		for (int u = 1; u <= run + 1; u++) {
			out.set(at(u, 0), floor + Math.min(u, rise), u <= rise ? step(stuff, up) : half(stuff, true));
			int down = high - rise; // the steps of the flight that comes back
			out.set(at(u, 1), floor + rise + Math.max(0, down + 1 - u), u <= down ? step(stuff, back) : half(stuff, true));
		}
	}

	/** The height over the landing halfway up from a floor at which a window gives it light, in the wall at the end of the well. */
	int halfway(int k) {
		int high = p.floors[k + 1] - p.floors[k];
		return p.floors[k] + (high == 3 ? 1 : rises(high)) + 2;
	}

	/**
	 * The cabin over the well on a flat roof (AR-18): the walls of the house round it, a roof with its edge of stone, the door
	 * onto the terrace.
	 */
	void cabin(Voxels out, String wall, String roofing, String edge, String[] door) {
		if (!roof) {
			return;
		}
		int y = p.height;
		for (int i = 0; i < role.length; i++) {
			if (role[i] == FLIGHT || role[i] == LANDING || role[i] == HALFWAY) {
				for (int k = 1; k <= 3; k++) {
					out.set(i, y + k, AIR);
				}
				out.set(i, y + 4, roofing);
			} else if (p.kind[i] != Plot.OUT && touches(i)) {
				for (int k = 1; k <= 3; k++) {
					out.set(i, y + k, i == cabin && k <= 2 ? door[k - 1] : wall);
				}
				out.set(i, y + 4, edge);
			}
		}
	}

	/** Whether the cabin stands on a column, or one walks out of it there. */
	boolean cabinNear(int i) {
		return roof && (role[i] != 0 || p.kind[i] != Plot.OUT && touches(i) || i == cabin + p.step[cabinWay] || i == cabin + 2 * p.step[cabinWay]);
	}
}
