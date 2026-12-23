package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Fronts;

/**
 * The inside of a church or a chapel that has no plan of its own (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 3.10): a white nave from
 * its door to an altar of bare marble, benches turned to it on both sides of an aisle, the beginning of a vault under the ceiling,
 * lamps on their chains. Furniture only, and with respect: no images, no statues, nothing on the altar.
 * <p>
 * The rows follow the outline of the building, whose sides are seldom along the grid: each has its own middle.
 */
public final class Chiesa {
	private static final String MOD = "trapani_mafia:";
	private static final String WHITE = MOD + "intonaco_bianco", MARBLE = MOD + "marmo", PLASTER = "minecraft:smooth_quartz";

	public final Plot plot;
	public final Voxels blocks;
	private final Plot p;
	/** The way to the altar; the rows across it, from the one behind the door's wall to the last, each from its first column to its last. */
	private int way, rows;
	private int[] first, last;
	/** The columns on the line of the rows: {@code origin + row * p.step[way]}. */
	private int origin;
	private final boolean[] keep;
	/** The row of the altar, and the one where the presbytery starts; -1 in a chapel too small for them. */
	private int altar = -1, choir = -1;
	/** Whether the presbytery is a step higher than the nave. */
	private boolean raised;

	private Chiesa(Plot p) {
		this.plot = p;
		this.p = p;
		this.blocks = new Voxels(p.kind.length, p.height);
		this.keep = new boolean[p.kind.length];
		int gate = p.gate();
		if (gate < 0) {
			blocks.seal();
			return;
		}
		axis(gate);
		shell();
		keep[gate] = true;
		for (int d = 0; d < 4; d++) {
			keep[gate + p.step[d]] = true;
		}
		if (p.rooms >= 40 && p.height <= 6 && p.building() == BuildingKind.CHAPEL) {
			gallery();
		} else if (rows >= 10 && p.rooms >= 60) {
			nave(gate);
		} else {
			chapel(gate);
		}
		blocks.seal();
	}

	/** Its altar: {x, z, the row it stands on}, or null where there is none. */
	public int[] altar() {
		if (altar < 0) {
			return null;
		}
		int i = middle(altar);
		return new int[] {p.x(i), p.z(i), altar == rows - 1 && choir < 0 || !raised ? 1 : 2};
	}

	/** Where one sits on its benches, from those nearest to the altar: {x, z, the way one looks}. */
	public java.util.List<int[]> seats() {
		java.util.List<int[]> out = new java.util.ArrayList<>();
		for (int row = rows - 1; row >= 0; row--) {
			for (int k = 0; k < wide(row); k++) {
				int i = first[row] + k * right();
				String block = blocks.get(i, 1);
				if (block != null && block.startsWith(MOD + "banco_chiesa")) {
					out.add(new int[] {p.x(i), p.z(i), "nesw".indexOf(block.charAt(block.indexOf("facing=") + 7))});
				}
			}
		}
		return out;
	}

	/** The column behind its door: {x, z}. */
	public int[] gate() {
		return new int[] {p.x(p.gate()), p.z(p.gate())};
	}

	/** The church on the first lot of a building, or null where it has no room inside. */
	public static Chiesa of(CityData data, CityIndex index, int b) {
		Building building = data.buildings().get(b);
		Plot p = Plot.of(Grounds.of(data, index, b), building, 0, Fronts.of(building, (x, z) -> !CityTerrain.built(data, index, x, z)));
		return p.rooms == 0 ? null : new Chiesa(p);
	}

	// ------------------------------------------------------------------ the nave and its rows

	/** The altar is at the end farthest from the door; where the door is on a long side, at the farther end of the church. */
	private void axis(int gate) {
		int in = p.out >= 0 ? p.out + 2 & 3 : 0;
		int best = in;
		double most = 0;
		for (int turn = 0; turn < 4; turn++) {
			int d = in + turn & 3, far = 0;
			for (int i = gate; p.kind[i] == Plot.ROOM; i += p.step[d]) {
				far++;
			}
			// straight on from the door, unless the church is much longer the other way
			double worth = turn == 2 ? 0 : far * (turn == 0 ? 1.7 : 1);
			if (worth > most) {
				most = worth;
				best = d;
			}
		}
		way = best;
		int step = p.step[way], size = way % 2 == 0 ? p.h : p.w;
		first = new int[size];
		last = new int[size];
		// the rows behind the one of the door, and those before it
		int back = 0, lo = run(gate, -1), hi = run(gate, 1);
		int a = lo, b = hi;
		int[][] behind = new int[size][];
		while (back < size - 1) {
			int[] row = next(a - step, b - step);
			if (row == null) {
				break;
			}
			behind[back++] = row;
			a = row[0];
			b = row[1];
		}
		for (int k = 0; k < back; k++) {
			first[k] = behind[back - 1 - k][0];
			last[k] = behind[back - 1 - k][1];
		}
		first[back] = lo;
		last[back] = hi;
		rows = back + 1;
		while (rows < size) {
			int[] row = next(first[rows - 1] + step, last[rows - 1] + step);
			if (row == null) {
				break;
			}
			first[rows] = row[0];
			last[rows++] = row[1];
		}
		origin = gate - back * step;
	}

	/** One step across the church, to the right of who looks at the altar. */
	private int right() {
		return p.step[way + 1 & 3];
	}

	private int run(int i, int side) {
		while (p.kind[i + side * right()] == Plot.ROOM) {
			i += side * right();
		}
		return i;
	}

	/** The columns of a row that go on from those of the one before, or null where the church ends. */
	private int[] next(int from, int to) {
		int right = right(), best = -1, most = 0;
		for (int i = from; ; i += right) {
			if (i < 0 || i >= p.kind.length) {
				break;
			}
			if (p.kind[i] == Plot.ROOM) {
				int lo = run(i, -1), hi = run(i, 1), n = (hi - lo) / right + 1;
				if (n > most) {
					most = n;
					best = lo;
				}
			}
			if (i == to) {
				break;
			}
		}
		return most < 1 ? null : new int[] {best, best + (most - 1) * right};
	}

	private int wide(int row) {
		return (last[row] - first[row]) / right() + 1;
	}

	private int middle(int row) {
		return first[row] + (wide(row) - 1) / 2 * right();
	}

	private boolean free(int i) {
		return i >= 0 && i < p.kind.length && p.kind[i] == Plot.ROOM && !keep[i] && blocks.empty(i, 1);
	}

	// ------------------------------------------------------------------ walls, floor, vault

	private void shell() {
		int high = p.height - 1;
		boolean[] edge = new boolean[p.kind.length];
		for (int i = 0; i < edge.length; i++) {
			if (p.kind[i] != Plot.ROOM) {
				continue;
			}
			blocks.set(i, 0, MOD + "pavimento_marmo");
			blocks.set(i, p.height, WHITE);
			int side = -1, walls = 0;
			for (int d = 0; d < 4; d++) {
				if (p.kind[i + p.step[d]] != Plot.ROOM) {
					side = d;
					walls++;
				}
			}
			edge[i] = walls > 0;
			if (walls > 0 && high >= 5) {
				blocks.set(i, high, walls > 1 ? PLASTER : PLASTER + "_stairs[facing=" + Plot.WAY[side] + ",half=top]");
			}
		}
		for (int i = 0; i < edge.length && high >= 6; i++) {
			if (p.kind[i] == Plot.ROOM && !edge[i] && p.beside(edge, i)) {
				blocks.set(i, high, PLASTER + "_slab[type=top]");
			}
		}
		for (int row = 0; row < rows; row++) {
			if (wide(row) >= 5) {
				blocks.set(middle(row), 0, MOD + "pavimento_cementine_stella");
			}
		}
	}

	/** The sides of a wall column that look into the church, for its plaster: as {@link Interior#lining}. */
	public int lining(int x, int z) {
		if (!p.inside(x, z) || p.kind[p.index(x, z)] != Plot.WALL) {
			return 0;
		}
		int sides = 0;
		for (int d = 0; d < 4; d++) {
			int n = p.index(x, z) + p.step[d];
			sides |= n >= 0 && n < p.kind.length && p.kind[n] == Plot.ROOM ? 1 << d : 0;
		}
		return sides == 0 ? 0 : sides | Finish.CALCE.ordinal() << 4;
	}

	// ------------------------------------------------------------------ what stands in it

	private void put(String id, int i, int y, int facing, int parts) {
		for (int k = 0; k < parts; k++) {
			blocks.set(i + k * p.step[facing + 1 & 3], y, MOD + id + "[facing=" + Plot.WAY[facing] + (parts > 1 ? ",part=" + k : "") + "]");
		}
	}

	private void nave(int gate) {
		int right = right(), back = way + 2 & 3;
		raised = p.rooms >= 100 && p.height >= 7;
		choir = rows - Math.clamp(Math.round(rows * 0.24f), 3, 8);
		altar = rows - choir > 3 && wide(rows - 1) >= 1 ? rows - 2 : rows - 1;
		int base = raised ? 2 : 1;
		for (int row = choir; row < rows && raised; row++) {
			for (int i = first[row]; ; i += right) {
				blocks.set(i, 1, row == choir ? MARBLE + "_scala[facing=" + Plot.WAY[way] + ",half=bottom]" : MARBLE);
				if (i == last[row]) {
					break;
				}
			}
		}
		// the altar, bare; flowers beside it, the lectern before it
		int half = wide(altar) >= 7 ? 1 : 0, m = middle(altar);
		for (int k = -half; k <= half; k++) {
			blocks.set(m + k * right, base, MARBLE);
		}
		for (int side = -1; side <= 1; side += 2) {
			int at = m + side * (half + 2) * right;
			if (within(altar, at) && blocks.empty(at, base)) {
				put("fiori_chiesa", at, base, back, 1);
			}
		}
		int lectern = middle(choir + 1) - 2 * right;
		if (altar - choir >= 2 && within(choir + 1, lectern) && blocks.empty(lectern, base)) {
			put("leggio", lectern, base, back, 1);
		}
		// the door on a side of the nave keeps a way across it
		int door = row(gate);
		aisle(gate, middle(choir));
		pillars(door);
		for (int row = 1; row < choir - 1; row += 2) {
			if (door > 2 && Math.abs(row - door) <= 1 || door <= 2 && row <= door + 1) {
				continue;
			}
			int n = wide(row), mid = middle(row), aisle = n >= 13 ? 1 : 0;
			boolean round = n >= 7; // a way along the walls too
			for (int side = -1; side <= 1; side += 2) {
				int from = aisle + 1, to = side < 0 ? (mid - first[row]) / right : (last[row] - mid) / right;
				to -= round ? 1 : 0;
				for (int k = from; k <= to; k += 2) {
					int one = mid + side * k * right, two = one + side * right;
					if (k + 1 <= to && free(one) && free(two)) {
						// a bench is two wide, to its right as it looks at the altar
						put("banco_chiesa", side > 0 ? one : two, 1, way, 2);
					} else if (free(one)) {
						put("banco_chiesa_corto", one, 1, way, 1);
					}
				}
			}
		}
		// by the door the holy water, along the walls the candles and the confessional
		for (int side = -1; side <= 1; side += 2) {
			int at = gate + side * 2 * right;
			if (door <= 2 && free(at)) {
				put("acquasantiera", at, 1, way, 1);
			}
			wall("candeliere_votivo", choir - 2, side, 1);
			if (side > 0) {
				wall("cassetta_offerte", 2, side, 1); // by the door (phase 23)
			}
		}
		if (p.rooms >= 120) {
			wall("confessionale", choir / 2, 1, 2);
		}
		lamps(5);
	}

	/**
	 * Keeps free the way from the door to a column before the altar, along the middle of the rows: where the church runs askew on
	 * the grid the aisle bends with it.
	 */
	private void aisle(int gate, int to) {
		double[] far = new double[p.kind.length];
		int[] from = new int[p.kind.length], middle = new int[p.kind.length];
		java.util.Arrays.fill(far, Double.MAX_VALUE);
		java.util.Arrays.fill(middle, -1);
		for (int row = 0; row < rows; row++) {
			for (int k = 0; k < wide(row); k++) {
				middle[first[row] + k * right()] = Math.abs(k - (wide(row) - 1) / 2);
			}
		}
		java.util.PriorityQueue<double[]> queue = new java.util.PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
		far[gate] = 0;
		queue.add(new double[] {0, gate});
		while (!queue.isEmpty()) {
			double[] top = queue.poll();
			int i = (int) top[1];
			if (top[0] > far[i]) {
				continue;
			}
			for (int d = 0; d < 4; d++) {
				int n = i + p.step[d];
				double cost = top[0] + 1 + (middle[n] < 0 ? 3 : middle[n] * 0.4);
				if (p.kind[n] == Plot.ROOM && cost < far[n]) {
					far[n] = cost;
					from[n] = i;
					queue.add(new double[] {cost, n});
				}
			}
		}
		for (int i = to; far[to] < Double.MAX_VALUE && i != gate; i = from[i]) {
			keep[i] = true;
		}
	}

	/** A nave wider than a vault can span stands on two rows of pillars, every five metres. */
	private void pillars(int door) {
		for (int row = 3; row < choir - 1; row += 5) {
			int n = wide(row), from = Math.max(4, Math.round(n * 0.27f));
			if (n < 13 || Math.abs(row - door) <= 1) {
				continue;
			}
			for (int side = -1; side <= 1; side += 2) {
				int at = middle(row) + side * from * right();
				if (within(row, at) && free(at)) {
					for (int y = 1; y < p.height; y++) {
						blocks.set(at, y, y == 1 || y >= p.height - 2 ? "minecraft:smooth_sandstone" : "minecraft:bone_block[axis=y]");
					}
				}
			}
		}
	}

	private boolean within(int row, int i) {
		int k = (i - first[row]) / right();
		return k >= 0 && k < wide(row) && first[row] + k * right() == i;
	}

	private int row(int i) {
		for (int row = 0; row < rows; row++) {
			if (within(row, i)) {
				return row;
			}
		}
		return 0;
	}

	/** Stands something against a side wall of the nave, near a row; {@code side} -1 on the left of who looks at the altar. */
	private void wall(String id, int near, int side, int parts) {
		int facing = way + (side < 0 ? 1 : 3) & 3;
		for (int d = 0; d < 6; d++) {
			for (int row : new int[] {near - d, near + d}) {
				if (row < 1 || row >= choir - 1) {
					continue;
				}
				int at = side < 0 ? first[row] : last[row], other = at + p.step[facing + 1 & 3];
				boolean good = free(at) && p.kind[at - p.step[facing]] != Plot.ROOM;
				if (parts > 1) {
					good &= free(other) && p.kind[other - p.step[facing]] != Plot.ROOM;
				}
				if (good) {
					put(id, at, 1, facing, parts);
					if (id.equals("confessionale")) {
						for (int k = 0; k < 2; k++) {
							blocks.set(at + k * p.step[facing + 1 & 3], 2, MOD + id + "[facing=" + Plot.WAY[facing] + ",part=" + (k + 2) + "]");
						}
					}
					return;
				}
			}
		}
	}

	/** Lanterns on their chains over the aisle. */
	private void lamps(int every) {
		for (int row = 2; row < rows; row += every) {
			int at = middle(row), hang = Math.min(p.height - 2, 5);
			if (hang < 3) {
				return;
			}
			blocks.set(at, hang, "minecraft:lantern[hanging=true]");
			for (int y = hang + 1; y < p.height; y++) {
				if (blocks.empty(at, y)) {
					blocks.set(at, y, "minecraft:iron_chain[axis=y]");
				}
			}
		}
	}

	/** The long low chapels of the cemeteries: flowers and candles along the walls, here and there where to sit, and quiet. */
	private void gallery() {
		for (int i = 0; i < p.kind.length; i++) {
			int side = -1, walls = 0;
			for (int d = 0; d < 4 && p.kind[i] == Plot.ROOM; d++) {
				if (p.kind[i + p.step[d]] == Plot.WALL) {
					side = d;
					walls++;
				}
			}
			int roll = (int) Math.floorMod(CityHash.mix(p.seed + i * 31L), 18);
			if (walls == 1 && roll < 4 && free(i)) {
				put(roll < 2 ? "fiori_chiesa" : roll == 2 ? "candeliere_votivo" : "banco_chiesa_corto", i, 1, side + 2 & 3, 1);
			}
		}
	}

	/** A chapel: the altar against the end wall, flowers beside it, a bench or two; in the smallest only the flowers and a candle. */
	private void chapel(int gate) {
		int right = right(), back = way + 2 & 3, end = rows - 1;
		int m = middle(end);
		if (rows >= 4 && wide(end) >= 3) {
			aisle(gate, middle(end - 1));
			blocks.set(m, 1, MARBLE);
			altar = end;
			for (int side = -1; side <= 1; side += 2) {
				if (within(end, m + side * right) && free(m + side * right)) {
					put(side < 0 ? "fiori_chiesa" : "candeliere_votivo", m + side * right, 1, back, 1);
				}
			}
			for (int row = 2; row < end - 1; row += 2) {
				int n = wide(row), mid = middle(row);
				for (int k = 1; n >= 3 && k <= (n - 1) / 2; k++) {
					for (int side = -1; side <= 1; side += 2) {
						int at = mid + side * k * right;
						if (within(row, at) && free(at)) {
							put("banco_chiesa_corto", at, 1, way, 1);
						}
					}
				}
			}
		} else {
			if (free(m)) {
				put("fiori_chiesa", m, 1, back, 1);
			}
			if (wide(end) >= 2 && free(m + right)) {
				put("candeliere_votivo", m + right, 1, back, 1);
			}
		}
		if (p.height >= 5 && rows >= 4) {
			lamps(Math.max(3, rows / 2));
		}
	}
}
