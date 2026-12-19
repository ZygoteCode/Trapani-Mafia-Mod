package it.trapanimafia.world.gen.interior;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A stretch of one storey cut into rooms (TF-24, IN-04). It tries many plans and keeps the best: a corridor from the door with
 * the rooms on its sides, a large room with the others behind it, rooms one after the other as in the old narrow houses. A good
 * plan has light in the rooms one lives in, the bathroom where no window is wasted on it, nobody's bedroom on the way to
 * another room, and no wall that ends in the middle of a window.
 * <p>
 * Pure; the inner walls are a block thick and stand on the grid.
 */
final class Layout {
	/** What stands in a wall column at a storey, seen from inside. */
	static final byte NOTHING = 0, WINDOW = 1, LOW_WINDOW = 2, FRENCH = 3, SHOP = 4, BLOCKS = 5, DOOR = 6, ARCH = 7, SHUTTER = 8;
	/** How ill an inner wall goes against each of those. */
	private static final double[] BLOCKED = {0, 5, 6, 14, 9, 2, 80, 80, 6};

	/**
	 * What the rooms should be like.
	 *
	 * @param min      the columns of the smallest room one is happy with
	 * @param max      and of the largest
	 * @param baths    how many bathrooms
	 * @param blind    how bad a room without a window is
	 * @param corridor whether a corridor may be drawn
	 * @param whole    whether the stretch by the door is one room, however large (a shop, a hall)
	 * @param apart    whether the rooms are dwellings, each with its door: one that others are reached through is lost, all of it
	 */
	record Program(int min, int max, int baths, double blind, boolean corridor, boolean whole, boolean apart) {
		Program(int min, int max, int baths, double blind, boolean corridor, boolean whole) {
			this(min, max, baths, blind, corridor, whole, false);
		}
	}

	/** One room: its number on the grid, its columns, how many of them have light, whether it was drawn as a corridor or as a bathroom. */
	static final class Room {
		final int id;
		final int[] cells;
		final int light;
		final boolean corridor, bath;
		/** The room through which one gets here from the door; null for the first one and for those nobody can reach. */
		Room from;
		/** Whether one passes through it to get to another. */
		boolean passage;
		boolean reached;

		Room(int id, int[] cells, int light, boolean corridor, boolean bath) {
			this.id = id;
			this.cells = cells;
			this.light = light;
			this.corridor = corridor;
			this.bath = bath;
		}

		int size() {
			return cells.length;
		}
	}

	/** A door in an inner wall: its column and the way one goes through it, from {@code from} to {@code to}. */
	record Gap(int cell, int way, Room from, Room to) {
	}

	private final Plot p;
	private final int w;
	/** By wall column. */
	private final byte[] openings;
	/** Columns no wall may take: where the stairs start, a way out. */
	private final boolean[] keep;
	/** -2 out of the stretch, -1 an inner wall, else the number of the room. */
	int[] mark;
	List<Room> rooms = List.of();
	List<Gap> gaps = List.of();
	double cost;

	Layout(Plot p, byte[] openings, boolean[] keep) {
		this.p = p;
		this.w = p.w;
		this.openings = openings;
		this.keep = keep;
	}

	// ------------------------------------------------------------------ the plans tried

	private static final class Cut {
		final int[] mark;
		double cost;
		int rooms;
		/** Whether room 1 is a corridor. */
		boolean corridor;
		final List<Integer> baths = new ArrayList<>();

		Cut(int[] mark) {
			this.mark = mark;
		}
	}

	private Program g;
	private int entry;
	private int[] stretch;
	private final List<Cut> cuts = new ArrayList<>();

	/**
	 * Cuts a stretch of the storey into rooms.
	 *
	 * @param region the columns to be shared out
	 * @param walls  columns round them that are walls already (those of the stairs), null for none
	 * @param entry  the column where one comes in
	 */
	Layout cut(boolean[] region, boolean[] walls, int entry, Program g) {
		this.g = g;
		this.entry = entry;
		cuts.clear();
		int[] blank = new int[region.length];
		Arrays.fill(blank, -2);
		int n = 0;
		for (int i = 0; i < region.length; i++) {
			n += region[i] || walls != null && walls[i] ? 1 : 0;
		}
		stretch = new int[n];
		n = 0;
		for (int i = 0; i < region.length; i++) {
			if (region[i] || walls != null && walls[i]) {
				blank[i] = region[i] ? 0 : -1;
				stretch[n++] = i;
			}
		}
		if (g.whole && stretch.length <= g.max) {
			Cut all = new Cut(blank);
			all.rooms = 1;
			for (int i : stretch) {
				blank[i] = blank[i] == 0 ? 1 : blank[i];
			}
			take(all);
			return this;
		}
		share(new Cut(blank.clone()));
		if (stretch.length <= 190 || g.whole) {
			hubs(blank);
		}
		if (g.corridor && stretch.length >= 24) {
			corridors(blank);
		}
		if (g.corridor && stretch.length > LARGE) {
			slabs(blank);
		}
		if (g.corridor && stretch.length >= 110 && askew()) {
			bent(blank);
		}
		cuts.sort((a, b) -> Double.compare(a.cost, b.cost));
		Layout kept = null;
		for (int k = 0; k < cuts.size() && k < (g.apart ? 24 : 6); k++) {
			Cut c = cuts.get(k);
			if (kept != null && c.cost >= kept.cost) {
				break; // what is lost in passing through can only make it dearer
			}
			Layout l = new Layout(p, openings, keep);
			l.g = g;
			l.entry = entry;
			l.stretch = stretch;
			l.take(c);
			if (kept == null || l.cost < kept.cost) {
				kept = l;
			}
		}
		mark = kept.mark;
		rooms = kept.rooms;
		gaps = kept.gaps;
		cost = kept.cost;
		return this;
	}

	/** Cuts a stretch round a corridor that is already there: the hall of a palazzo from its door to the stairs and to the court. */
	Layout around(boolean[] region, boolean[] walls, boolean[] hall, int entry, Program g) {
		this.g = g;
		this.entry = entry;
		int[] m = new int[region.length];
		Arrays.fill(m, -2);
		int n = 0;
		for (int i = 0; i < region.length; i++) {
			if (region[i] || hall[i] || walls != null && walls[i]) {
				m[i] = hall[i] ? 1 : region[i] ? 0 : -1;
				n++;
			}
		}
		stretch = new int[n];
		n = 0;
		for (int i = 0; i < region.length; i++) {
			if (m[i] != -2) {
				stretch[n++] = i;
			}
		}
		for (int i : stretch) {
			if (m[i] == 0 && (p.beside(hall, i))) {
				m[i] = -1;
			}
		}
		Cut c = new Cut(m);
		c.corridor = true;
		c.rooms = 1;
		share(c);
		take(cuts.getFirst());
		return this;
	}

	/** A wall from side to side: a large room by the door, the others behind it. */
	private void hubs(int[] blank) {
		for (int axis = 0; axis < 2; axis++) {
			int lo = Integer.MAX_VALUE, hi = -1;
			for (int i : stretch) {
				int s = axis == 0 ? i % w : i / w;
				lo = Math.min(lo, s);
				hi = Math.max(hi, s);
			}
			int at = axis == 0 ? entry % w : entry / w;
			for (int line = lo + 1; line < hi; line++) {
				if (line == at || stretch.length < 14) {
					continue;
				}
				int[] m = blank.clone();
				double walls = 0;
				for (int i : stretch) {
					if (m[i] == 0 && (axis == 0 ? i % w : i / w) == line) {
						m[i] = -1;
						walls += 0.12 + blocked(i);
					}
				}
				if (walls < 7) {
					Cut c = new Cut(m);
					c.cost = walls;
					share(c);
				}
			}
		}
	}

	/** A corridor a metre wide along each way from the door, whole or stopping short of a room at either end. */
	private void corridors(int[] blank) {
		boolean large = stretch.length > 260;
		double least = Double.MAX_VALUE;
		for (Cut c : cuts) {
			least = Math.min(least, c.cost);
		}
		for (int way = 0; way < 2; way++) {
			int along = way == 0 ? 1 : w, over = way == 0 ? w : 1;
			for (int off : large ? new int[] {0} : new int[] {0, -1, 1, -2, 2}) {
				int c0 = entry;
				boolean stub = true;
				for (int k = 0; k < Math.abs(off) && stub; k++) {
					c0 += Integer.signum(off) * over;
					stub = blank[c0] == 0;
				}
				if (!stub) {
					continue;
				}
				int back = 0, ahead = 0;
				while (blank[c0 - (back + 1) * along] == 0) {
					back++;
				}
				while (blank[c0 + (ahead + 1) * along] == 0) {
					ahead++;
				}
				// the whole way first; it is worth stopping short of a room at either end only where that is already a good plan
				double plain = corridor(blank, c0, off, along, over, back, false, ahead, false);
				if (large || plain > least + 9) {
					continue;
				}
				least = Math.min(least, plain);
				int bestAhead = 0;
				for (int b = 3; b <= 5; b++) {
					double cost = ahead < b + 1 ? Double.MAX_VALUE : corridor(blank, c0, off, along, over, back, false, ahead - b - 1, true);
					if (cost < least) {
						least = cost;
						bestAhead = b;
					}
				}
				for (int a = 3; a <= 5; a++) {
					double cost = back < a + 1 ? Double.MAX_VALUE : corridor(blank, c0, off, along, over, back - a - 1, true, bestAhead == 0 ? ahead : ahead - bestAhead - 1, bestAhead > 0);
					least = Math.min(least, cost);
				}
			}
		}
	}

	private double corridor(int[] blank, int c0, int off, int along, int over, int back, boolean roomBack, int ahead, boolean roomAhead) {
		int[] m = blank.clone();
		Cut c = new Cut(m);
		c.corridor = true;
		c.rooms = 1;
		for (int k = 0; k <= Math.abs(off); k++) {
			m[entry + k * Integer.signum(off) * over] = 1;
		}
		for (int k = -back; k <= ahead; k++) {
			m[c0 + k * along] = 1;
		}
		c.cost = (back + ahead + 1 + Math.abs(off)) * 0.45 + 1;
		// the walls across, before the rooms at the ends
		int base = along == 1 ? c0 % w : c0 / w;
		for (int i : stretch) {
			int s = along == 1 ? i % w : i / w;
			if (m[i] == 0 && (roomAhead && s == base + ahead + 1 || roomBack && s == base - back - 1)) {
				m[i] = -1;
			}
		}
		for (int i : stretch) {
			if (m[i] == 0 && (m[i - 1] == 1 || m[i + 1] == 1 || m[i - w] == 1 || m[i + w] == 1)) {
				m[i] = -1;
			}
		}
		for (int i : stretch) {
			c.cost += m[i] == -1 && blank[i] == 0 ? 0.12 + blocked(i) : 0;
		}
		share(c);
		return c.cost;
	}

	/** Whether the stretch runs across the grid, or in more than one arm: it fills little of the rectangle round it. */
	private boolean askew() {
		int x0 = Integer.MAX_VALUE, x1 = -1, z0 = x0, z1 = -1;
		for (int i : stretch) {
			x0 = Math.min(x0, i % w);
			x1 = Math.max(x1, i % w);
			z0 = Math.min(z0, i / w);
			z1 = Math.max(z1, i / w);
		}
		return stretch.length < 0.72 * (x1 - x0 + 1) * (z1 - z0 + 1);
	}

	/**
	 * A corridor that bends with the house: from the door to its farthest end, then to what is still far from it, always along the
	 * middle. It stops some steps short of the ends, for the last rooms.
	 */
	private void bent(int[] blank) {
		// how far each column is from the walls
		int[] deep = new int[blank.length], queue = new int[stretch.length];
		int head = 0, tail = 0, most = 1;
		for (int i : stretch) {
			if (blank[i] == 0 && (blank[i - 1] != 0 || blank[i + 1] != 0 || blank[i - w] != 0 || blank[i + w] != 0)) {
				deep[i] = 1;
				queue[tail++] = i;
			}
		}
		while (head < tail) {
			int i = queue[head++];
			for (int d = 0; d < 4; d++) {
				int n = i + p.step[d];
				if (blank[n] == 0 && deep[n] == 0) {
					deep[n] = deep[i] + 1;
					most = Math.max(most, deep[n]);
					queue[tail++] = n;
				}
			}
		}
		int[] m = blank.clone(), from = new int[blank.length];
		double[] far = new double[blank.length];
		m[entry] = 1;
		for (int arm = 0; arm < 3; arm++) {
			// from the corridor there is to everywhere, dearer near the walls
			Arrays.fill(far, Double.MAX_VALUE);
			java.util.PriorityQueue<double[]> next = new java.util.PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
			for (int i : stretch) {
				if (m[i] == 1) {
					far[i] = 0;
					from[i] = -1;
					next.add(new double[] {0, i});
				}
			}
			int end = -1;
			while (!next.isEmpty()) {
				double[] top = next.poll();
				int i = (int) top[1];
				if (top[0] > far[i]) {
					continue;
				}
				end = i;
				for (int d = 0; d < 4; d++) {
					int n = i + p.step[d];
					double cost = top[0] + 1 + 2.5 * (most - Math.min(most, deep[n])) / most;
					if (m[n] == 0 && cost < far[n]) {
						far[n] = cost;
						from[n] = i;
						next.add(new double[] {cost, n});
					}
				}
			}
			int steps = 0;
			for (int i = end; i >= 0 && m[i] != 1; i = from[i]) {
				steps++;
			}
			int spare = g.min >= 40 ? 9 : 5;
			if (end < 0 || steps < spare + 4) {
				break;
			}
			for (int i = end, k = 0; i >= 0 && m[i] != 1; i = from[i], k++) {
				if (k >= spare) {
					m[i] = 1;
				}
			}
		}
		Cut c = new Cut(m);
		c.corridor = true;
		c.rooms = 1;
		for (int i : stretch) {
			c.cost += m[i] == 1 ? 0.3 : 0;
			if (m[i] == 0 && (m[i - 1] == 1 || m[i + 1] == 1 || m[i - w] == 1 || m[i + w] == 1)) {
				m[i] = -1;
				c.cost += 0.12 + blocked(i);
			}
		}
		share(c);
	}

	/** From so many columns a storey has corridors all along it. */
	private static final int LARGE = 170;

	/**
	 * The plan of a large storey: corridors along it, one for so many metres of its depth, joined by one that comes from the door;
	 * rooms on both sides of each, back to back between two of them.
	 */
	private void slabs(int[] blank) {
		int wide = stretch.length > 320 ? 2 : 1;
		double deep = g.min >= 40 ? 9 : g.min >= 20 ? 7 : 5.5;
		for (int axis = 0; axis < 2; axis++) {
			int lo = Integer.MAX_VALUE, hi = -1;
			for (int i : stretch) {
				int s = axis == 0 ? i % w : i / w;
				lo = Math.min(lo, s);
				hi = Math.max(hi, s);
			}
			int across = hi - lo + 1, n = Math.max(1, (int) Math.round(across / (2 * deep + wide + 2)));
			if (across < 7) {
				continue;
			}
			boolean[] spine = new boolean[across], back = new boolean[across];
			int first = across, last = 0, before = -1;
			for (int j = 0; j < n; j++) {
				int at = Math.clamp(Math.round(across * (2 * j + 1) / (2.0 * n) - wide / 2.0), 0, across - wide);
				for (int k = 0; k < wide; k++) {
					spine[at + k] = true;
				}
				if (before >= 0) {
					back[(before + wide + at) / 2] = true;
				}
				first = Math.min(first, at);
				last = at + wide - 1;
				before = at;
			}
			int door = (axis == 0 ? entry % w : entry / w) - lo, run = axis == 0 ? entry / w : entry % w;
			for (int side = 0; side < (wide == 2 ? 2 : 1); side++) {
				int[] m = blank.clone();
				Cut c = new Cut(m);
				c.corridor = true;
				c.rooms = 1;
				for (int i : stretch) {
					int s = (axis == 0 ? i % w : i / w) - lo, t = (axis == 0 ? i / w : i % w) - run + side;
					if (m[i] == 0 && (spine[s] || t >= 0 && t < wide && s >= Math.min(door, first) && s <= Math.max(door, last))) {
						m[i] = 1;
						c.cost += 0.15;
					}
				}
				for (int i : stretch) {
					if (m[i] == 0 && (m[i - 1] == 1 || m[i + 1] == 1 || m[i - w] == 1 || m[i + w] == 1 || back[(axis == 0 ? i % w : i / w) - lo])) {
						m[i] = -1;
						c.cost += 0.12 + blocked(i);
					}
				}
				share(c);
			}
		}
	}

	private double blocked(int i) {
		double sum = keep[i] ? 120 : 0;
		for (int d = 0; d < 4; d++) {
			sum += BLOCKED[openings[i + p.step[d]]];
		}
		return sum;
	}

	private boolean lit(int i) {
		for (int d = 0; d < 4; d++) {
			byte o = openings[i + p.step[d]];
			if (o != NOTHING && o != DOOR && o != SHUTTER) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ sharing out what is left

	/** One way to cut a piece into a row of rooms, for a number of bathrooms among them. */
	private record Row(double cost, int axis, int[] walls, boolean[] bath) {
	}

	/** Shares out the free columns of a plan among its rooms, piece by piece. */
	private void share(Cut c) {
		int[] m = c.mark;
		List<int[]> pieces = new ArrayList<>();
		boolean[] seen = new boolean[m.length];
		int[] queue = new int[stretch.length];
		for (int start : stretch) {
			if (m[start] != 0 || seen[start]) {
				continue;
			}
			int head = 0, tail = 0;
			queue[tail++] = start;
			seen[start] = true;
			while (head < tail) {
				int i = queue[head++];
				for (int d = 0; d < 4; d++) {
					int n = i + p.step[d];
					if (m[n] == 0 && !seen[n]) {
						seen[n] = true;
						queue[tail++] = n;
					}
				}
			}
			pieces.add(Arrays.copyOf(queue, tail));
		}
		int most = Math.min(2, g.baths);
		Row[][] rows = new Row[pieces.size()][];
		for (int k = 0; k < rows.length; k++) {
			int[] piece = pieces.get(k);
			boolean door = false;
			for (int i : piece) {
				door |= i == entry;
			}
			if (piece.length < 3 && !door) {
				for (int i : piece) {
					m[i] = -1;
					c.cost += keep[i] ? 120 : 0;
				}
				c.cost += piece.length * 0.5;
				rows[k] = null;
				continue;
			}
			rows[k] = g.whole && door ? new Row[] {new Row(piece.length < g.min ? (g.min - piece.length) * 1.5 : Math.max(0, piece.length - g.max) * 0.3, 0, new int[0], new boolean[1]), null, null} : rows(m, piece, c.corridor, most);
		}
		// as many bathrooms as wanted, where they cost the least
		double[] least = {0, Double.MAX_VALUE, Double.MAX_VALUE};
		int[][] choice = new int[rows.length][3];
		for (int k = 0; k < rows.length; k++) {
			if (rows[k] == null) {
				continue;
			}
			double[] next = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
			for (int have = 0; have <= most; have++) {
				for (int here = 0; here + have <= most && least[have] < Double.MAX_VALUE; here++) {
					if (rows[k][here] != null && least[have] + rows[k][here].cost < next[have + here]) {
						next[have + here] = least[have] + rows[k][here].cost;
						choice[k][have + here] = here;
					}
				}
			}
			least = next;
		}
		int baths = 0;
		double best = Double.MAX_VALUE;
		for (int b = 0; b <= most; b++) {
			double total = least[b] + (b == 0 && most > 0 ? 13 : 0) + (b == 1 && most > 1 ? 4 : 0);
			if (total < best) {
				best = total;
				baths = b;
			}
		}
		c.cost += best;
		for (int k = rows.length - 1; k >= 0; k--) {
			if (rows[k] == null) {
				continue;
			}
			int here = choice[k][baths];
			baths -= here;
			Row row = rows[k][here];
			int first = c.rooms + 1;
			for (int i : pieces.get(k)) {
				int s = row.axis == 0 ? i % w : i / w, room = 0;
				boolean wall = false;
				for (int q : row.walls) {
					room += s > q ? 1 : 0;
					wall |= s == q;
				}
				m[i] = wall ? -1 : first + room;
			}
			for (int r = 0; r < row.bath.length; r++) {
				if (row.bath[r]) {
					c.baths.add(first + r);
				}
			}
			c.rooms += row.walls.length + 1;
		}
		again(c);
		cuts.add(c);
	}

	/** A room still much too large, in a deep house, is cut again the other way. */
	private void again(Cut c) {
		for (int room = c.corridor ? 2 : 1; room <= c.rooms && c.rooms < 240; room++) {
			int n = 0;
			for (int i : stretch) {
				n += c.mark[i] == room ? 1 : 0;
			}
			if (n <= g.max * 1.6 || g.whole && c.mark[entry] == room) {
				continue;
			}
			int[] piece = new int[n];
			n = 0;
			for (int i : stretch) {
				if (c.mark[i] == room) {
					piece[n++] = i;
				}
			}
			Row row = rows(c.mark, piece, false, 0)[0];
			if (row == null || row.walls.length == 0) {
				continue;
			}
			c.cost += row.cost - (n - g.max) * 0.5;
			for (int i : piece) {
				int s = row.axis == 0 ? i % w : i / w, part = 0;
				boolean wall = false;
				for (int q : row.walls) {
					part += s > q ? 1 : 0;
					wall |= s == q;
				}
				c.mark[i] = wall ? -1 : part == 0 ? room : c.rooms + part;
			}
			c.rooms += row.walls.length;
			room--;
		}
	}

	/** The best rows of rooms for a piece, with no bathroom, one, two. */
	private Row[] rows(int[] m, int[] piece, boolean corridor, int most) {
		Row[] best = new Row[3];
		for (int axis = 0; axis < 2; axis++) {
			int lo = Integer.MAX_VALUE, hi = -1;
			for (int i : piece) {
				int s = axis == 0 ? i % w : i / w;
				lo = Math.min(lo, s);
				hi = Math.max(hi, s);
			}
			int n = hi - lo + 1;
			// sums up to each slice
			int[] size = new int[n + 1], light = new int[n + 1], touch = new int[n + 1];
			double[] wall = new double[n + 1];
			int door = -1;
			for (int i : piece) {
				int s = (axis == 0 ? i % w : i / w) - lo;
				size[s + 1]++;
				light[s + 1] += lit(i) ? 1 : 0;
				wall[s] += 0.12 + blocked(i);
				if (i == entry) {
					door = s;
					wall[s] += 500;
				}
				for (int d = 0; corridor && d < 4; d++) {
					int a = i + p.step[d];
					touch[s + 1] += m[a] == -1 && m[a + p.step[d]] == 1 ? 1 : 0;
				}
			}
			for (int s = 0; s < n; s++) {
				size[s + 1] += size[s];
				light[s + 1] += light[s];
				touch[s + 1] += touch[s];
			}
			double huge = g.max * 2.4;
			// least[b][t]: the rooms before a wall in slice t - 1, with b bathrooms among them
			double[][] least = new double[most + 1][n + 2];
			int[][] from = new int[most + 1][n + 2];
			for (double[] l : least) {
				Arrays.fill(l, Double.MAX_VALUE);
			}
			least[0][0] = 0;
			for (int t = 1; t <= n; t++) {
				if (t == n - 1) {
					continue; // a wall in the last slice leaves nothing behind it
				}
				double end = t == n ? 0 : wall[t];
				int next = t == n ? n + 1 : t + 1;
				// the room takes the slices q .. t - 1, with a wall in slice t or the end of the piece; no use in going on once it is huge
				for (int q = t - 1; q >= 0; q--) {
					int columns = size[t] - size[q];
					if (columns > huge && t - q > 3) {
						break;
					}
					if (q == 1 || least[0][q] == Double.MAX_VALUE && (most == 0 || least[1][q] == Double.MAX_VALUE) && (most < 2 || least[2][q] == Double.MAX_VALUE)) {
						continue;
					}
					int windows = light[t] - light[q];
					boolean apart = corridor && touch[t] == touch[q], here = door >= q && door < t;
					double room = room(columns, t - q, windows, apart) + end, bath = here || columns > 12 ? 0 : bath(columns, t - q, windows, apart) + end;
					for (int b = 0; b <= most; b++) {
						double so = least[b][q];
						if (so == Double.MAX_VALUE) {
							continue;
						}
						if (so + room < least[b][next]) {
							least[b][next] = so + room;
							from[b][next] = q;
						}
						if (b < most && !here && columns <= 12 && so + bath < least[b + 1][next]) {
							least[b + 1][next] = so + bath;
							from[b + 1][next] = -1 - q;
						}
					}
				}
			}
			for (int b = 0; b <= most; b++) {
				double cost = least[b][n + 1];
				if (cost == Double.MAX_VALUE || best[b] != null && best[b].cost <= cost) {
					continue;
				}
				List<Integer> walls = new ArrayList<>();
				List<Boolean> baths = new ArrayList<>();
				int t = n + 1, left = b;
				while (t > 0) {
					int f = from[left][t];
					baths.addFirst(f < 0);
					if (f < 0) {
						left--;
						f = -1 - f;
					}
					if (f > 0) {
						walls.addFirst(lo + f - 1);
					}
					t = f;
				}
				int[] at = walls.stream().mapToInt(Integer::intValue).toArray();
				boolean[] which = new boolean[baths.size()];
				for (int k = 0; k < which.length; k++) {
					which[k] = baths.get(k);
				}
				best[b] = new Row(cost, axis, at, which);
			}
		}
		return best;
	}

	/** What a room costs: too small, too large, dark, narrow, off the corridor. */
	private double room(int size, int depth, int light, boolean apart) {
		double cost = 0.6 + (apart ? 5 : 0);
		double wide = size / (double) depth, small = Math.min(wide, depth), ratio = Math.max(wide, depth) / Math.max(0.5, small);
		if (light == 0 && size <= 6) {
			return cost + 2.6; // a store
		}
		cost += size < g.min ? (g.min - size) * 1.1 : size > g.max ? (size - g.max) * 0.5 : 0;
		cost += light == 0 ? g.blind : 0;
		cost += small < 3 ? (3 - small) * 4 + (small < 2 ? 4 : 0) : 0;
		return cost + (ratio > 2 ? (ratio - 2) * 2 : 0);
	}

	private static double bath(int size, int depth, int light, boolean apart) {
		double wide = size / (double) depth, small = Math.min(wide, depth), ratio = Math.max(wide, depth) / Math.max(0.5, small);
		return (apart ? 6 : 0) + (size < 4 ? (4 - size) * 3 : size > 12 ? 500 : size > 8 ? (size - 8) * 1.6 : 0) + (light > 0 ? 1 : 0) + (small < 2 ? 1.5 : 0)
				+ (ratio > 3 ? (ratio - 3) * 1.5 : 0);
	}

	/** The columns of the stretch, its inner walls too. */
	int[] stretch() {
		return stretch;
	}

	// ------------------------------------------------------------------ the doors

	/** Makes the rooms of a plan, finds the doors and counts what the plan is worth once one walks through it. */
	private void take(Cut c) {
		mark = c.mark;
		cost = c.cost;
		List<Room> out = new ArrayList<>();
		if (c.baths.isEmpty() && g.baths > 0) {
			carve(c);
		}
		// each room in one piece
		int[] queue = new int[stretch.length];
		boolean[] seen = new boolean[mark.length];
		int[] fresh = mark.clone();
		for (int start : stretch) {
			if (mark[start] <= 0 || seen[start]) {
				continue;
			}
			int head = 0, tail = 0, light = 0, kind = mark[start];
			queue[tail++] = start;
			seen[start] = true;
			while (head < tail) {
				int i = queue[head++];
				light += lit(i) ? 1 : 0;
				for (int d = 0; d < 4; d++) {
					int n = i + p.step[d];
					if (mark[n] == kind && !seen[n]) {
						seen[n] = true;
						queue[tail++] = n;
					}
				}
			}
			Room r = new Room(out.size() + 1, Arrays.copyOf(queue, tail), light, c.corridor && kind == 1, c.baths.contains(kind));
			for (int i : r.cells) {
				fresh[i] = r.id;
			}
			out.add(r);
		}
		mark = fresh;
		rooms = out;
		doors();
	}

	/** A place for a door, and how well it suits it: near a corner, so that the walls stay long. */
	private record Place(int cell, int way, double cost) {
	}

	private void doors() {
		int n = rooms.size();
		Place[][] between = new Place[n + 1][n + 1];
		for (int c : stretch) {
			if (mark[c] != -1) {
				continue;
			}
			for (int way = 1; way <= 2; way++) {
				int a = mark[c - p.step[way]], b = mark[c + p.step[way]], side = p.step[way == 1 ? 2 : 1];
				if (a <= 0 || b <= 0 || a == b || mark[c - side] > 0 || mark[c + side] > 0) {
					continue;
				}
				double cost = corner(c - p.step[way], side) + corner(c + p.step[way], side);
				if (between[a][b] == null || cost < between[a][b].cost) {
					between[a][b] = new Place(c, way, cost);
					between[b][a] = new Place(c, way + 2 & 3, cost);
				}
			}
		}
		Room first = mark[entry] > 0 ? rooms.get(mark[entry] - 1) : null;
		double[] far = new double[n + 1];
		boolean[] done = new boolean[n + 1];
		Arrays.fill(far, Double.MAX_VALUE);
		List<Gap> out = new ArrayList<>();
		if (first != null) {
			far[first.id] = 0;
			first.reached = true;
		}
		for (int round = 0; round < n; round++) {
			int at = 0;
			for (int r = 1; r <= n; r++) {
				at = !done[r] && far[r] < Double.MAX_VALUE && (at == 0 || far[r] < far[at]) ? r : at;
			}
			if (at == 0) {
				break;
			}
			done[at] = true;
			Room here = rooms.get(at - 1);
			here.reached = true;
			double pass = here.corridor ? 0.3 : g.apart ? 60 : here.bath ? 500 : here.light == 0 && here.size() <= 6 ? 60 : 5 - Math.min(3, here.size() / 10.0);
			for (int r = 1; r <= n; r++) {
				if (!done[r] && between[at][r] != null && far[at] + pass + between[at][r].cost * 0.02 < far[r]) {
					far[r] = far[at] + pass + between[at][r].cost * 0.02;
					rooms.get(r - 1).from = here;
				}
			}
		}
		for (Room r : rooms) {
			if (r.from != null) {
				Place place = between[r.from.id][r.id];
				out.add(new Gap(place.cell, place.way, r.from, r));
				r.from.passage = true;
			}
			if (!r.reached) {
				cost += 8 + r.size() * 0.6;
				for (int i : r.cells) {
					cost += keep[i] ? 300 : 0; // the stairs, or a way out, shut off from the rest
				}
			}
		}
		for (Room r : rooms) {
			cost += !r.passage || r.corridor ? 0 : g.apart ? r.size() * 0.6 : r == first ? 0 : r.bath ? 60 : 3.5;
		}
		gaps = out;
	}

	/** How far a column is from the nearest corner of its room along a wall. */
	private double corner(int i, int side) {
		int a = 0, b = 0;
		while (mark[i - (a + 1) * side] == mark[i]) {
			a++;
		}
		while (mark[i + (b + 1) * side] == mark[i]) {
			b++;
		}
		return Math.min(a, b);
	}

	private static final int[][] BATHS = {{3, 2}, {2, 3}, {2, 2}, {4, 2}, {2, 4}, {1, 3}, {3, 1}, {1, 4}, {4, 1}, {1, 2}, {2, 1}};

	/** No plan had a bathroom to itself: one is walled off in the darkest corner of a room. */
	private void carve(Cut c) {
		int best = -1, bw = 0, bh = 0;
		double least = 14;
		for (int i : stretch) {
			int room = mark[i];
			if (room <= 0 || c.corridor && room == 1) {
				continue;
			}
			for (int[] size : BATHS) {
				double worth = corner(i, size[0], size[1], room);
				if (worth < least) {
					least = worth;
					best = i;
					bw = size[0];
					bh = size[1];
				}
			}
		}
		if (best < 0) {
			cost += 2;
			return;
		}
		int room = mark[best], id = ++c.rooms;
		for (int z = -1; z <= bh; z++) {
			for (int x = -1; x <= bw; x++) {
				int i = best + z * w + x;
				if (x >= 0 && z >= 0 && x < bw && z < bh) {
					mark[i] = id;
				} else if (mark[i] == room) {
					mark[i] = -1;
				}
			}
		}
		c.baths.add(id);
		cost += least - 13;
	}

	/** What a bathroom of a size costs with its north-west column at {@code at}: the windows it hides, what it leaves of the room. */
	private double corner(int at, int bw, int bh, int room) {
		int x0 = at % w, z0 = at / w;
		if (x0 + bw >= p.w || z0 + bh >= p.h) {
			return 1000;
		}
		double cost = Math.abs(bw * bh - 6) * 0.7 + (Math.min(bw, bh) < 2 ? 2 : 0) + (g.whole && mark[entry] == room ? 5 : 0);
		for (int z = 0; z < bh; z++) {
			for (int x = 0; x < bw; x++) {
				int i = at + z * w + x;
				if (mark[i] != room || i == entry) {
					return 1000;
				}
				cost += lit(i) ? 2.5 : 0;
			}
		}
		// the walls it needs: those round it that are of the room
		int walls = 0, left = 0;
		boolean[] rest = new boolean[mark.length];
		for (int i : stretch) {
			rest[i] = mark[i] == room;
			left += rest[i] ? 1 : 0;
		}
		for (int z = -1; z <= bh; z++) {
			for (int x = -1; x <= bw; x++) {
				int i = at + z * w + x;
				if (rest[i]) {
					boolean inside = x >= 0 && z >= 0 && x < bw && z < bh;
					if (!inside) {
						if (i == entry) {
							return 1000;
						}
						walls++;
						cost += blocked(i);
					}
					rest[i] = false;
					left--;
				}
			}
		}
		if (left < 6 || walls > bw + bh + 2) {
			return 1000; // it must stand in a corner
		}
		int start = -1;
		for (int i : stretch) {
			start = rest[i] && (start < 0 || i == entry) ? i : start;
		}
		int[] walk = p.walk(start, rest);
		int seen = 0;
		for (int i : stretch) {
			seen += walk[i] >= 0 ? 1 : 0;
		}
		return seen < left ? 1000 : cost + walls * 0.3 + (left < 12 ? (12 - left) * 0.6 : 0);
	}
}
