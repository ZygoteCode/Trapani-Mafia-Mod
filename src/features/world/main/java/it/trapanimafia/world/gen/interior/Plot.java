package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Storeys;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Fronts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The ground plan of one lot on the grid (TF-24): which of its columns are walls and which are room, which walls look onto the
 * open air, where one comes in. Everything inside the houses starts from here: the stairs, the rooms, the furniture. Pure.
 */
public final class Plot {
	static final byte OUT = 0, WALL = 1, ROOM = 2;
	/** The four ways on the grid, clockwise: the opposite of {@code d} is {@code d + 2 & 3}. */
	static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	static final String[] WAY = {"north", "east", "south", "west"};
	private static final Fronts.Side[] SIDES = {Fronts.Side.NORTH, Fronts.Side.EAST, Fronts.Side.SOUTH, Fronts.Side.WEST};

	public final Building building;
	public final int lot;
	public final int x0, z0, w, h;
	final byte[] kind;
	/** The ways (bits) on which a wall column looks onto the open air. */
	final byte[] open;
	/** Whether a way runs under the house there: its ground storey is not of the house. */
	final boolean[] arch;
	/** How many columns are room. */
	final int rooms;
	public final int levels, height;
	public final int[] floors;
	public final Epoch epoch;
	/** The door of the lot, the way it looks, the column behind it; -1 for none. */
	final int door, out, hall;
	/** The character of the lot: every choice about its insides comes from it. */
	final long seed;
	/** The step of each way on the grid. */
	final int[] step;

	private Plot(Grounds g, Building b, int lot, Fronts fronts) {
		this.building = b;
		this.lot = lot;
		int minX = Integer.MAX_VALUE, minZ = minX, maxX = -1, maxZ = -1;
		for (int i = 0; i < g.lot.length; i++) {
			if (g.lot[i] == lot) {
				minX = Math.min(minX, i % g.w);
				maxX = Math.max(maxX, i % g.w);
				minZ = Math.min(minZ, i / g.w);
				maxZ = Math.max(maxZ, i / g.w);
			}
		}
		if (maxX < 0) {
			minX = minZ = maxX = maxZ = 1;
		}
		x0 = g.x0 + minX - 1;
		z0 = g.z0 + minZ - 1;
		w = maxX - minX + 3;
		h = maxZ - minZ + 3;
		step = new int[] {-w, 1, w, -1};
		kind = new byte[w * h];
		open = new byte[w * h];
		arch = new boolean[w * h];
		int count = 0;
		for (int z = 1; z < h - 1; z++) {
			for (int x = 1; x < w - 1; x++) {
				int i = z * w + x, j = (z + minZ - 1) * g.w + x + minX - 1;
				if (g.lot[j] != lot) {
					continue;
				}
				arch[i] = g.arch[j];
				kind[i] = ROOM;
				for (int d = 0; d < 4; d++) {
					int n = j + DX[d] + DZ[d] * g.w;
					if (g.lot[n] != lot) {
						kind[i] = WALL;
						if (g.owner[n] < 0) {
							open[i] |= (byte) (1 << d);
						}
					}
				}
				count += kind[i] == ROOM ? 1 : 0;
			}
		}
		levels = b.lotLevels(lot);
		height = b.lotHeight(lot);
		floors = Storeys.floors(levels, height);
		epoch = b.lotEpoch(lot);
		seed = CityHash.mix(b.osmRef() * 31 + lot);
		int at = -1, side = -1, behind = -1;
		Lot l = b.lots().isEmpty() ? null : b.lots().get(lot);
		if (l != null && l.doorX() != Integer.MIN_VALUE && inside(l.doorX(), l.doorZ()) && kind[index(l.doorX(), l.doorZ())] == WALL) {
			at = index(l.doorX(), l.doorZ());
			// the order in which the generator looks for what stands in a wall
			for (int d : new int[] {0, 2, 3, 1}) {
				Fronts.Front f = side < 0 ? fronts.at(l.doorX(), l.doorZ(), SIDES[d]) : null;
				if (f != null && !f.yard) {
					side = d;
				}
			}
			behind = side < 0 ? -1 : at + step[side + 2 & 3];
			if (behind >= 0 && kind[behind] == WALL && open[behind] == 0) {
				kind[behind] = ROOM; // a party wall bends behind the door: it gives way
				count++;
			}
			if (behind >= 0 && kind[behind] != ROOM) {
				behind = -1;
			}
		}
		door = at;
		out = side;
		hall = behind;
		rooms = count;
	}

	public static Plot of(Grounds g, Building b, int lot, Fronts fronts) {
		return new Plot(g, b, lot, fronts);
	}

	/** One wing of a lot: the same grid, with the rooms of the others left out. */
	private Plot(Plot of, int[] wing) {
		building = of.building;
		lot = of.lot;
		x0 = of.x0;
		z0 = of.z0;
		w = of.w;
		h = of.h;
		step = of.step;
		open = of.open;
		arch = of.arch;
		levels = of.levels;
		height = of.height;
		floors = of.floors;
		epoch = of.epoch;
		kind = of.kind.clone();
		for (int i = 0; i < kind.length; i++) {
			if (kind[i] == ROOM) {
				kind[i] = OUT;
			}
		}
		for (int i : wing) {
			kind[i] = ROOM;
		}
		rooms = wing.length;
		seed = CityHash.mix(of.seed + wing[0]);
		door = of.door;
		out = of.out;
		hall = of.hall >= 0 && kind[of.hall] == ROOM ? of.hall : -1;
	}

	/**
	 * The wings of a lot, the one behind the street door first: two parts of a house joined by a neck as thin as its walls are two
	 * houses to whoever walks in them, each with its door and its stairs.
	 */
	public List<Plot> split() {
		boolean[] free = new boolean[kind.length];
		for (int i = 0; i < free.length; i++) {
			free[i] = kind[i] == ROOM;
		}
		List<int[]> pieces = pieces(free);
		if (pieces.size() <= 1) {
			return List.of(this);
		}
		pieces.sort((a, b) -> has(a, hall) ? -1 : has(b, hall) ? 1 : b.length - a.length);
		List<Plot> wings = new ArrayList<>();
		for (int[] piece : pieces) {
			wings.add(new Plot(this, piece));
		}
		return wings;
	}

	/** The columns of a mask in as many pieces as one cannot walk between. */
	private List<int[]> pieces(boolean[] free) {
		boolean[] done = new boolean[free.length];
		int[] queue = new int[free.length];
		List<int[]> out = new ArrayList<>();
		for (int start = 0; start < free.length; start++) {
			if (!free[start] || done[start]) {
				continue;
			}
			int head = 0, tail = 0;
			queue[tail++] = start;
			done[start] = true;
			while (head < tail) {
				int i = queue[head++];
				for (int d = 0; d < 4; d++) {
					int n = i + step[d];
					if (free[n] && !done[n]) {
						done[n] = true;
						queue[tail++] = n;
					}
				}
			}
			int[] piece = Arrays.copyOf(queue, tail);
			Arrays.sort(piece);
			out.add(piece);
		}
		return out;
	}

	boolean inside(int x, int z) {
		return x >= x0 && z >= z0 && x < x0 + w && z < z0 + h;
	}

	/** How many columns its grid has. */
	public int columns() {
		return kind.length;
	}

	int index(int x, int z) {
		return (z - z0) * w + x - x0;
	}

	public int x(int i) {
		return x0 + i % w;
	}

	public int z(int i) {
		return z0 + i / w;
	}

	/** The column behind a column of a front, where one walks at the street level; -1 where there is a wall. */
	public int behind(Fronts.Front f, int c) {
		int x = f.x(c) - f.side.dx, z = f.z(c) - f.side.dz;
		int i = inside(x, z) ? index(x, z) : -1;
		return i < 0 || kind[i] != ROOM || arch[i] || beside(arch, i) ? -1 : i;
	}

	/** Where one starts to walk the house: behind its door, or the room nearest to it where the door opens on a wall. */
	public int gate() {
		if (hall >= 0 || rooms == 0) {
			return hall;
		}
		int best = -1;
		for (int i = 0; i < kind.length; i++) {
			if (kind[i] == ROOM && !arch[i] && !beside(arch, i) && (best < 0 || door >= 0 && away(i, door) < away(best, door))) {
				best = i;
			}
		}
		return best;
	}

	/** Whether its door leads into a room. */
	public boolean hasDoor() {
		return hall >= 0;
	}

	/** The rooms of the ground floor in as many pieces as one cannot walk between. */
	public List<int[]> ground() {
		return pieces(free(0));
	}

	public static boolean has(int[] cells, int i) {
		return Arrays.binarySearch(cells, i) >= 0;
	}

	private int away(int a, int b) {
		return Math.abs(a % w - b % w) + Math.abs(a / w - b / w);
	}

	/** The number of a column on the grid of the lot. */
	public int column(int x, int z) {
		return index(x, z);
	}

	/** Whether a column is of the rooms of the lot; the generator writes it from the plan, and not as a wall. */
	public boolean room(int x, int z) {
		return inside(x, z) && kind[index(x, z)] == ROOM;
	}

	/** A choice among {@code of}, always the same for the same lot and the same question. */
	int pick(int question, int of) {
		return (int) Math.floorMod(CityHash.mix(seed * 7919L + question * 104729L), of);
	}

	BuildingKind building() {
		return building.kind();
	}

	/** How many steps from a column to every other through the columns that are {@code free}; -1 where one cannot go. */
	int[] walk(int from, boolean[] free) {
		int[] dist = new int[kind.length];
		Arrays.fill(dist, -1);
		if (from < 0 || !free[from]) {
			return dist;
		}
		int[] queue = new int[kind.length];
		int head = 0, tail = 0;
		queue[tail++] = from;
		dist[from] = 0;
		while (head < tail) {
			int i = queue[head++];
			for (int d = 0; d < 4; d++) {
				int n = i + step[d];
				if (free[n] && dist[n] < 0) {
					dist[n] = dist[i] + 1;
					queue[tail++] = n;
				}
			}
		}
		return dist;
	}

	/** The columns that are room, as a mask to be carved. */
	boolean[] free(int storey) {
		boolean[] free = new boolean[kind.length];
		for (int i = 0; i < free.length; i++) {
			free[i] = kind[i] == ROOM && (storey > 0 || !arch[i] && !beside(arch, i));
		}
		return free;
	}

	/** Whether one of the four columns round this one is marked. */
	boolean beside(boolean[] marked, int i) {
		return marked[i - w] || marked[i + 1] || marked[i + w] || marked[i - 1];
	}
}
