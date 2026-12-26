package it.trapanimafia.world.gen.interior;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The corridors of a hospital (phase 27 [OS-14]): wards as long as streets, where a stretcher must get from any room to any other without passing through a third. Lines two columns wide are drawn along
 * the arms of the building, the one that serves most rooms first, each to the wall at its end; what is left apart is joined by the shortest way with the fewest bends; behind the doors of the street
 * a hall of its own is left. Pure.
 */
final class Corsie {
	/** How far from a corridor a room may reach, in columns; what a corridor must serve to be worth drawing. */
	private static final int FONDO = 8;
	private static final double MINIMO = 22;

	/** The corridors; the inner walls that are drawn with them: round the halls, back to back between two corridors. */
	final boolean[] corridoio, muri;
	private final Plot p;
	private final int w;
	/** Where a corridor may run, what one already serves. */
	private final boolean[] libero, servito;
	/** By column, the number of the hall it belongs to, from 1. */
	private final int[] sala;
	private int sale;

	/**
	 * @param region the columns to share out
	 * @param keep   those one must be able to reach: before the stairs, before a door
	 * @param doors  the doors of the street, each with its own hall: {the column behind it, the way one comes in}
	 */
	Corsie(Plot p, boolean[] region, boolean[] keep, List<int[]> doors) {
		this.p = p;
		this.w = p.w;
		libero = region.clone();
		corridoio = new boolean[region.length];
		muri = new boolean[region.length];
		servito = new boolean[region.length];
		sala = new int[region.length];
		for (int[] door : doors) {
			if (door[0] >= 0 && region[door[0]] && sala[door[0]] == 0) {
				atrio(region, door[0], door[1]);
			}
		}
		for (int n = 0; n < 24 && linea(); n++) {
			// one after the other, while they are worth it
		}
		List<Integer> points = new ArrayList<>();
		for (int i = 0; i < region.length; i++) {
			if (keep[i] && region[i] && sala[i] == 0 && !corridoio[i]) {
				points.add(i);
			}
		}
		unisci(points);
		schiena(region);
	}

	// ------------------------------------------------------------------ the halls

	/** A hall behind a door: up to eleven columns wide and eight deep, never so deep that no corridor passes behind it. */
	private void atrio(boolean[] region, int door, int in) {
		int most = 0;
		for (int c = door; region[c] && most < 40; c += p.step[in]) {
			most++;
		}
		int deep = most >= 9 ? Math.min(8, most - 4) : Math.max(3, most), right = p.step[in + 1 & 3], number = ++sale;
		for (int side = 0; side < 2; side++) {
			int back = 0; // where a wall runs askew the hall follows it, a step at a time
			for (int k = side; k <= 5; k++) {
				int column = door + (side == 0 ? k : -k) * right, first = Integer.MIN_VALUE;
				for (int r = -1; r <= 1 && k > 0; r++) {
					int c = column + (back + r) * p.step[in];
					if (c > w && c < region.length - w && region[c] && !region[c - p.step[in]] && Math.abs(back + r) < deep - 2) {
						first = back + r;
						break;
					}
				}
				first = k == 0 ? 0 : first;
				if (first == Integer.MIN_VALUE) {
					break;
				}
				int n = 0;
				for (int r = first; r < deep; r++) {
					int c = column + r * p.step[in];
					n += region[c] && sala[c] == 0 ? 1 : 0;
				}
				if (n < deep - first) {
					break;
				}
				for (int r = first; r < deep; r++) {
					sala[column + r * p.step[in]] = number;
				}
				back = first;
			}
		}
		for (int i = 0; i < region.length; i++) {
			if (region[i] && sala[i] == 0) {
				for (int d = 0; d < 8 && !muri[i]; d++) {
					int n = i + (d < 4 ? p.step[d] : p.step[d - 4] + p.step[d - 3 & 3]);
					muri[i] = n >= 0 && n < sala.length && sala[n] == number;
				}
			}
			if (sala[i] == number || muri[i]) {
				libero[i] = false;
			}
		}
	}

	/** The column of a hall or not: the rest of the plan leaves it as it is. */
	int sala(int i) {
		return sala[i];
	}

	// ------------------------------------------------------------------ the lines

	/** Draws the corridor that serves most; false where none is worth it any more. */
	private boolean linea() {
		double best = MINIMO;
		int way = -1, line = 0, from = 0, to = 0;
		for (int o = 0; o < 2; o++) {
			int along = o == 0 ? w : 1, over = o == 0 ? 1 : w, lines = o == 0 ? w : p.h, length = o == 0 ? p.h : w;
			for (int c = 1; c < lines - 2; c++) {
				double sum = 0;
				int start = -1;
				for (int t = 1; t < length; t++) {
					int i = o == 0 ? t * w + c : c * w + t;
					if (t == length - 1 || !passa(i) || !passa(i + over)) {
						start = -1;
						sum = 0;
						continue;
					}
					double v = lato(i, -over) + lato(i + over, over) - 1.2;
					if (start < 0 || sum <= 0) {
						start = t;
						sum = 0;
					}
					sum += v;
					if (sum > best) {
						best = sum;
						way = o;
						line = c;
						from = start;
						to = t;
					}
				}
			}
		}
		if (way < 0) {
			return false;
		}
		int along = way == 0 ? w : 1, over = way == 0 ? 1 : w, first = way == 0 ? line : line * w;
		from = estendi(first, from, along, over, -1);
		to = estendi(first, to, along, over, 1);
		for (int t = from; t <= to; t++) {
			int i = first + t * along;
			corridoio[i] = corridoio[i + over] = true;
		}
		for (int t = from; t <= to; t++) {
			int i = first + t * along;
			for (int side = 0; side < 2; side++) {
				int step = side == 0 ? -over : over, c = side == 0 ? i : i + over;
				servito[c] = true;
				for (int k = 1; k <= FONDO && libero[c + k * step]; k++) {
					servito[c + k * step] = true;
				}
			}
		}
		return true;
	}

	private boolean passa(int i) {
		return libero[i] && !corridoio[i];
	}

	/** What the rooms on a side of a corridor would be: nothing where there is no depth for one. */
	private double lato(int i, int step) {
		int n = 0;
		while (n < FONDO && libero[i + (n + 1) * step] && !servito[i + (n + 1) * step]) {
			n++;
		}
		int deep = n - 1; // one is the wall
		return deep >= 3 ? deep : deep <= 0 ? 0 : -1;
	}

	/** Goes on to the outer wall or to another corridor, where one of them is near. */
	private int estendi(int first, int t, int along, int over, int way) {
		for (int k = 1; k <= 14; k++) {
			int i = first + (t + k * way) * along;
			if (!libero[i] || !libero[i + over]) {
				return t + (k - 1) * way;
			}
			if (corridoio[i] || corridoio[i + over]) {
				return t + (k - 1) * way;
			}
		}
		return t;
	}

	// ------------------------------------------------------------------ what joins them

	/** Joins to the largest corridor, one after the other, those that are apart, the halls, the points one must reach. */
	private void unisci(List<Integer> points) {
		int[] group = gruppi();
		int main = 0, most = 0;
		int[] count = new int[group.length + 1];
		for (int g : group) {
			if (g > 0 && ++count[g] > most) {
				most = count[g];
				main = g;
			}
		}
		if (main == 0) { // no corridor at all: one starts at the first point
			if (points.isEmpty()) {
				return;
			}
			corridoio[points.getFirst()] = true;
			group = gruppi();
			main = group[points.getFirst()];
		}
		boolean[] joined = new boolean[sale + 1];
		boolean[] mine = new boolean[group.length];
		for (int i = 0; i < group.length; i++) {
			mine[i] = group[i] == main;
		}
		for (int turn = 0; turn < 60; turn++) {
			for (int i = 0; i < mine.length; i++) { // a hall that already stands against a corridor has its door there
				for (int d = 0; d < 4 && mine[i]; d++) {
					int far = i + 2 * p.step[d];
					if (far >= 0 && far < sala.length && muri[i + p.step[d]] && sala[far] > 0) {
						joined[sala[far]] = true;
					}
				}
			}
			int[] way = strada(mine, group, points, joined);
			if (way == null) {
				return;
			}
			for (int k = 0; k < way.length; k++) {
				int i = way[k], d = k + 1 < way.length ? way[k + 1] - i : k > 0 ? i - way[k - 1] : 1, side = Math.abs(d) == 1 ? w : 1;
				corridoio[i] = mine[i] = true;
				for (int s : new int[] {side, -side}) {
					if (libero[i + s] && !corridoio[i + s] && (libero[i + 2 * s] || s < 0)) {
						corridoio[i + s] = mine[i + s] = true;
						break;
					}
				}
			}
			// what the way touches is of the same corridor now
			int[] now = gruppi();
			int one = now[way[0]];
			for (int i = 0; i < mine.length; i++) {
				mine[i] = now[i] == one;
			}
			group = now;
			points.removeIf(i -> corridoio[i]);
		}
	}

	private int[] gruppi() {
		int[] group = new int[corridoio.length], queue = new int[corridoio.length];
		int n = 0;
		for (int start = 0; start < group.length; start++) {
			if (!corridoio[start] || group[start] > 0) {
				continue;
			}
			int head = 0, tail = 0;
			queue[tail++] = start;
			group[start] = ++n;
			while (head < tail) {
				int i = queue[head++];
				for (int d = 0; d < 4; d++) {
					int c = i + p.step[d];
					if (corridoio[c] && group[c] == 0) {
						group[c] = n;
						queue[tail++] = c;
					}
				}
			}
		}
		return group;
	}

	/** The shortest way with the fewest bends from the corridor to the nearest thing that is not joined to it; null where there is none, or nothing is left. */
	private int[] strada(boolean[] mine, int[] group, List<Integer> points, boolean[] joined) {
		boolean[] goal = new boolean[mine.length];
		boolean any = false;
		for (int i = 0; i < mine.length; i++) {
			if (corridoio[i] && !mine[i]) {
				goal[i] = any = true;
			}
			for (int d = 0; d < 4 && libero[i] && !goal[i]; d++) { // before the wall of a hall that has no door yet
				int far = i + 2 * p.step[d];
				if (far >= 0 && far < sala.length && muri[i + p.step[d]] && sala[far] > 0 && !joined[sala[far]]) {
					goal[i] = any = true;
				}
			}
		}
		for (int i : points) {
			goal[i] = any = true;
		}
		if (!any) {
			return null;
		}
		double[] cost = new double[mine.length * 4];
		int[] from = new int[mine.length * 4];
		Arrays.fill(cost, Double.MAX_VALUE);
		Arrays.fill(from, -1);
		PriorityQueue<double[]> next = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
		for (int i = 0; i < mine.length; i++) {
			for (int d = 0; d < 4 && mine[i]; d++) {
				cost[i * 4 + d] = 0;
				next.add(new double[] {0, i * 4 + d});
			}
		}
		while (!next.isEmpty()) {
			double[] top = next.poll();
			int state = (int) top[1], i = state / 4, d = state % 4;
			if (top[0] > cost[state]) {
				continue;
			}
			if (goal[i] && !mine[i]) {
				List<Integer> back = new ArrayList<>();
				for (int s = state; s >= 0 && !mine[s / 4]; s = from[s]) {
					back.add(s / 4);
				}
				return back.reversed().stream().mapToInt(Integer::intValue).toArray();
			}
			for (int e = 0; e < 4; e++) {
				int n = i + p.step[e];
				if (!libero[n] || mine[n]) {
					continue;
				}
				double c = top[0] + 1 + (e == d || mine[i] ? 0 : 5) + (stretto(n) ? 0.6 : 0);
				if (c < cost[n * 4 + e]) {
					cost[n * 4 + e] = c;
					from[n * 4 + e] = state;
					next.add(new double[] {c, n * 4 + e});
				}
			}
		}
		return null;
	}

	/** Whether a column stands against an outer wall: a corridor there would take the light from a room. */
	private boolean stretto(int i) {
		for (int d = 0; d < 4; d++) {
			if (p.kind[i + p.step[d]] == Plot.WALL) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ back to back

	/** Between two corridors so far apart that a room could not be so deep, a wall down the middle: a row of rooms on each. */
	private void schiena(boolean[] region) {
		for (int o = 0; o < 2; o++) {
			int over = o == 0 ? 1 : w, lines = o == 0 ? w : p.h, length = o == 0 ? p.h : w;
			boolean[] wall = new boolean[region.length];
			int[] gap = new int[length], middle = new int[length];
			for (int c = 1; c < lines - 1; c++) {
				// the stretches of this line where a corridor ends on its left: how far the next one is
				for (int t = 0; t < length; t++) {
					int i = o == 0 ? t * w + c : c * w + t;
					gap[t] = 0;
					if (!corridoio[i] || corridoio[i + over]) {
						continue;
					}
					int n = 0;
					while (c + n + 1 < lines && region[i + (n + 1) * over] && !corridoio[i + (n + 1) * over] && sala[i + (n + 1) * over] == 0 && !muri[i + (n + 1) * over]) {
						n++;
					}
					if (n >= 11 && n <= 20 && corridoio[i + (n + 1) * over]) {
						gap[t] = n;
						middle[t] = (n + 1) / 2;
					}
				}
				for (int t = 0; t < length; t++) {
					int run = t;
					while (run < length && gap[run] > 0 && gap[run] == gap[t]) {
						run++;
					}
					if (gap[t] > 0 && run - t >= 5) {
						for (int k = t; k < run; k++) {
							wall[(o == 0 ? k * w + c : c * w + k) + middle[t] * over] = true;
						}
					}
					t = Math.max(t, run - 1);
				}
			}
			for (int i = 0; i < wall.length; i++) {
				muri[i] |= wall[i] && !corridoio[i];
			}
		}
	}
}
