package it.trapanimafia.world.live.mare;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.HarbourWorks;
import it.trapanimafia.world.gen.Porti;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The water of a small port, a cell every three blocks (phase 20 [PV-22]): how far each is from the land and from the boats at their moorings, and from every quay the way out to the open
 * sea, in the middle of the channel where there is one. The open sea is the point of the edge farthest from any land that one gets to by water. Worked out aside: it takes a while.
 */
final class Acque {
	private static final int CELL = 3;
	/** How far beyond the port the ways go on, in blocks. */
	private static final int LARGO = 600, PIU_LARGO = 1100;
	/** Beyond so many cells from the land all water is the same; so far from it, at least, a way ends if it can. */
	private static final int LIBERA = 90, FINE = 60;
	private final int x0, z0, w, h;
	/** Cells from the nearest land or hull, 0 on them. */
	private final float[] far;
	/** How far from the land the ways end, in cells. */
	private float fine;
	/** The next cell on the way out, -1 where there is none. */
	private final int[] next;

	/** Reads the maps it needs, also those beside that of the port. */
	static Acque di(Porti.Porto p, List<Porti.Ormeggio> boats) {
		Acque near = new Acque(p, boats, LARGO);
		return near.fine >= FINE ? near : new Acque(p, boats, PIU_LARGO);
	}

	private Acque(Porti.Porto p, List<Porti.Ormeggio> boats, int beyond) {
		x0 = p.x() - p.raggio() - beyond;
		z0 = p.z() - p.raggio() - beyond;
		w = 2 * (p.raggio() + beyond) / CELL;
		h = w;
		far = new float[w * h];
		next = new int[w * h];
		// a square of the map at a time
		final int patch = 64;
		for (int r0 = 0; r0 < h; r0 += patch) {
			for (int c0 = 0; c0 < w; c0 += patch) {
				CityRepository.Loaded known = null;
				int kx = Integer.MIN_VALUE, kz = 0;
				HarbourWorks works = null;
				for (int r = r0; r < Math.min(h, r0 + patch); r++) {
					for (int c = c0; c < Math.min(w, c0 + patch); c++) {
						int x = x0 + c * CELL, z = z0 + r * CELL, sx = Math.floorDiv(x, 1024), sz = Math.floorDiv(z, 1024);
						if (kx != sx || kz != sz) {
							kx = sx;
							kz = sz;
							known = CityRepository.at(x, z);
							works = known == null ? null : HarbourWorks.of(known.data());
						}
						boolean wet = true;
						for (int k = 0; known != null && wet && k < CORNERS.length; k++) {
							int bx = x + CORNERS[k][0], bz = z + CORNERS[k][1];
							wet = !known.data().landMask().isLand(bx, bz) && works.floor(bx, bz) == 0 && !works.mole(bx, bz);
						}
						far[r * w + c] = wet ? LIBERA : 0;
					}
				}
			}
		}
		for (Porti.Ormeggio o : boats) {
			double rad = Math.toRadians(o.yaw()), fx = -Math.sin(rad), fz = Math.cos(rad);
			for (double a = -Porti.HALF_LONG; a <= Porti.HALF_LONG; a += 1.2) {
				for (double s = -Porti.HALF_WIDE; s <= Porti.HALF_WIDE; s += 1.1) {
					int i = cell(o.x() + fx * a - fz * s, o.z() + fz * a + fx * s);
					if (i >= 0) {
						far[i] = 0;
					}
				}
			}
		}
		spread();
		way(boats);
	}

	private static final int[][] CORNERS = {{1, 1}, {0, 0}, {2, 0}, {0, 2}, {2, 2}};

	private int cell(double x, double z) {
		int c = Math.floorDiv((int) Math.floor(x) - x0, CELL), r = Math.floorDiv((int) Math.floor(z) - z0, CELL);
		return c < 0 || r < 0 || c >= w || r >= h ? -1 : r * w + c;
	}

	private double[] middle(int i) {
		return new double[] {x0 + i % w * CELL + 1.5, z0 + i / w * CELL + 1.5};
	}

	/** Two passes, forth and back. */
	private void spread() {
		final float d = 1.41f;
		for (int i = 0; i < w * h; i++) {
			int c = i % w;
			float v = far[i];
			if (c > 0) {
				v = Math.min(v, far[i - 1] + 1);
			}
			if (i >= w) {
				v = Math.min(v, far[i - w] + 1);
				v = c > 0 ? Math.min(v, far[i - w - 1] + d) : v;
				v = c < w - 1 ? Math.min(v, far[i - w + 1] + d) : v;
			}
			far[i] = v;
		}
		for (int i = w * h - 1; i >= 0; i--) {
			int c = i % w;
			float v = far[i];
			if (c < w - 1) {
				v = Math.min(v, far[i + 1] + 1);
			}
			if (i < w * (h - 1)) {
				v = Math.min(v, far[i + w] + 1);
				v = c < w - 1 ? Math.min(v, far[i + w + 1] + d) : v;
				v = c > 0 ? Math.min(v, far[i + w - 1] + d) : v;
			}
			far[i] = v;
		}
	}

	private static final int[][] ROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

	/** From the open sea back to every cell of water, the cheapest way: near a quay or a hull it costs more. */
	private void way(List<Porti.Ormeggio> boats) {
		Arrays.fill(next, -1);
		// what one gets to from the quays
		boolean[] seen = new boolean[w * h];
		ArrayDeque<Integer> todo = new ArrayDeque<>();
		for (Porti.Ormeggio o : boats) {
			int i = start(o.x(), o.z());
			if (i >= 0 && !seen[i]) {
				seen[i] = true;
				todo.add(i);
			}
		}
		int sea = -1;
		float best = -1;
		while (!todo.isEmpty()) {
			int i = todo.poll(), c = i % w, r = i / w;
			if ((c < 2 || r < 2 || c > w - 3 || r > h - 3) && far[i] > best) {
				best = far[i];
				sea = i;
			}
			for (int[] d : ROUND) {
				int cc = c + d[0], rr = r + d[1], j = rr * w + cc;
				if (cc >= 0 && rr >= 0 && cc < w && rr < h && !seen[j] && far[j] >= 1) {
					seen[j] = true;
					todo.add(j);
				}
			}
		}
		fine = best;
		if (sea < 0) {
			return;
		}
		float[] cost = new float[w * h];
		Arrays.fill(cost, Float.MAX_VALUE);
		cost[sea] = 0;
		PriorityQueue<long[]> open = new PriorityQueue<>((a, b) -> Long.compare(a[0], b[0]));
		open.add(new long[] {0, sea});
		next[sea] = sea;
		while (!open.isEmpty()) {
			long[] top = open.poll();
			int i = (int) top[1], c = i % w, r = i / w;
			if (top[0] > (long) (cost[i] * 100) + 1) {
				continue;
			}
			for (int[] d : ROUND) {
				int cc = c + d[0], rr = r + d[1], j = rr * w + cc;
				if (cc < 0 || rr < 0 || cc >= w || rr >= h || far[j] < 1) {
					continue;
				}
				float dear = far[j] < 2 ? 14 : far[j] < 3 ? 4 : far[j] < 6 ? 1.8f : far[j] < 14 ? 1.25f : 1, to = cost[i] + dear * (d[0] != 0 && d[1] != 0 ? 1.414f : 1);
				if (to < cost[j]) {
					cost[j] = to;
					next[j] = i;
					open.add(new long[] {(long) (to * 100), j});
				}
			}
		}
	}

	/** The nearest free water to a place, some cells around it. */
	private int start(double x, double z) {
		int found = -1;
		double near = 1e9;
		for (int dz = -24; dz <= 24; dz += CELL) {
			for (int dx = -24; dx <= 24; dx += CELL) {
				int i = cell(x + dx, z + dz);
				double d = Math.hypot(dx, dz);
				if (i >= 0 && far[i] >= 1 && d < near) {
					near = d;
					found = i;
				}
			}
		}
		return found;
	}

	/** The way from a place on the water to the open sea, a point every fifteen blocks or so, without the corners of the cells; null where there is none. */
	double[][] fuori(double x, double z) {
		int i = start(x, z);
		if (i < 0 || next[i] < 0) {
			return null;
		}
		List<double[]> cells = new ArrayList<>();
		for (int k = 0; k < w * h; k++) {
			cells.add(middle(i));
			if (next[i] == i) {
				break;
			}
			i = next[i];
		}
		List<double[]> out = new ArrayList<>();
		out.add(new double[] {x, z});
		int n = cells.size();
		for (int k = 6; k < n - 1; k += 5) {
			double sx = 0, sz = 0;
			int round = Math.min(4, Math.min(k, n - 1 - k));
			for (int j = k - round; j <= k + round; j++) {
				sx += cells.get(j)[0];
				sz += cells.get(j)[1];
			}
			out.add(new double[] {sx / (2 * round + 1), sz / (2 * round + 1)});
		}
		out.add(cells.getLast());
		return out.toArray(double[][]::new);
	}
}
