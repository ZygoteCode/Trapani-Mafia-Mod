package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Set;

/**
 * Fronts in line with the grid (TF-6). The streets of Trapani run some six degrees off the axes of the map, so half of the
 * walls of the city climb the grid by a block every nine or ten, wherever that happens to fall: in the middle of a front, across
 * a window. A mason would put the step between one house and the next. Here every stretch of such a wall that belongs to one lot
 * goes straight along its own middle line; the steps are left at the joints.
 * <p>
 * Nothing moves by more than {@link #MOST}. A wall shared with another house stays where it is, for both to agree on it, and the
 * corner slides along it; before a narrow lane a wall moves half as much.
 */
final class StraightFronts {
	/** The steepest wall that is made straight, as the tangent of its angle: about eleven degrees. */
	static final double SLOPE = 0.195;
	/** How far a point of a wall may move, in decimetres: in the open, and where another house stands within three metres. */
	static final double MOST = 8.5, TIGHT = 4;
	/** Walls shorter than this, in decimetres, are left alone. */
	private static final double SHORT = 20;

	private final int minX, minZ, cols, rows;
	private final BitSet built;
	int straightened, stretches;
	/** How many steps the straightened walls climbed before, in blocks. */
	double steps;

	StraightFronts(List<Building> buildings, int minX, int minZ, int maxX, int maxZ) {
		this.minX = minX - 64;
		this.minZ = minZ - 64;
		this.cols = maxX - minX + 129;
		this.rows = maxZ - minZ + 129;
		this.built = new BitSet(cols * rows);
		for (Building b : buildings) {
			MapHouses.cells(b.shape(), (x, z) -> {
				if (x >= this.minX && z >= this.minZ && x < this.minX + cols && z < this.minZ + rows) {
					built.set((z - this.minZ) * cols + x - this.minX);
				}
			});
		}
	}

	/** Whether another house stands at a point given in decimetres. */
	private boolean other(Polygon2 own, double px, double pz) {
		int x = (int) Math.floor(px / 10), z = (int) Math.floor(pz / 10);
		return x >= minX && z >= minZ && x < minX + cols && z < minZ + rows && built.get((z - minZ) * cols + x - minX) && !own.containsBlock(x, z);
	}

	/** @param keep the buildings whose volumes are drawn by hand */
	List<Building> apply(List<Building> buildings, Set<Integer> keep) {
		List<Building> out = new ArrayList<>(buildings.size());
		for (int i = 0; i < buildings.size(); i++) {
			Building b = buildings.get(i);
			Polygon2 shape = keep.contains(i) || b.landmark() != CityEnums.Landmark.NONE ? null : straight(b);
			if (shape == null) {
				out.add(b);
				continue;
			}
			straightened++;
			out.add(new Building(b.osmRef(), b.kind(), shape, b.height(), b.levels(), b.roof(), b.heightSource(), b.name(), b.street(), b.houseNumber(),
					b.landmark(), b.flags(), b.lots(), b.epoch()));
		}
		return out;
	}

	/** The outline with its fronts in line, or null where nothing changes. */
	Polygon2 straight(Building b) {
		Polygon2 p = b.shape();
		int[][] xs = new int[p.ringCount()][], zs = new int[p.ringCount()][];
		boolean changed = false;
		for (int r = 0; r < p.ringCount(); r++) {
			int[][] ring = ring(b, p.ringX(r), p.ringZ(r));
			changed |= ring != null;
			xs[r] = ring == null ? p.ringX(r) : ring[0];
			zs[r] = ring == null ? p.ringZ(r) : ring[1];
		}
		return changed ? new Polygon2(xs, zs) : null;
	}

	/** A run of walls that go the same way: along x ({@code flat}) or along z, from vertex {@code from} for {@code edges} edges. */
	private record Run(int from, int edges, boolean flat) {
	}

	/**
	 * One stretch of a run that has one line to follow.
	 *
	 * @param a    where it starts along the run
	 * @param e    where it ends
	 * @param line the line it follows; NaN where the wall stays as it is
	 */
	private record Stretch(double a, double e, double line) {
	}

	private int[][] ring(Building b, int[] xs, int[] zs) {
		int n = xs.length;
		int[] way = new int[n]; // of the edge from i to i + 1: 1 along x, -1 against it, 2 along z, -2 against it, 0 askew
		for (int i = 0; i < n; i++) {
			double dx = xs[(i + 1) % n] - xs[i], dz = zs[(i + 1) % n] - zs[i];
			way[i] = Math.abs(dz) <= SLOPE * Math.abs(dx) ? dx > 0 ? 1 : -1 : Math.abs(dx) <= SLOPE * Math.abs(dz) ? dz > 0 ? 2 : -2 : 0;
		}
		int start = -1;
		for (int i = 0; i < n && start < 0; i++) {
			if (way[i] != way[(i + n - 1) % n]) {
				start = i;
			}
		}
		if (start < 0) {
			return null;
		}
		// the runs in order, and the edges askew between them
		List<Run> runs = new ArrayList<>();
		List<List<Stretch>> stretches = new ArrayList<>();
		boolean any = false;
		for (int k = 0; k < n; ) {
			int i = (start + k) % n, edges = 1;
			while (k + edges < n && way[(start + k + edges) % n] == way[i] && way[i] != 0) {
				edges++;
			}
			Run run = new Run(i, edges, Math.abs(way[i]) == 1);
			List<Stretch> s = way[i] == 0 ? null : stretches(b, xs, zs, run);
			any |= s != null;
			runs.add(run);
			stretches.add(s);
			k += edges;
		}
		if (!any) {
			return null;
		}
		List<double[]> out = new ArrayList<>();
		for (int k = 0; k < runs.size(); k++) {
			Run run = runs.get(k);
			List<Stretch> mine = stretches.get(k), before = stretches.get((k + runs.size() - 1) % runs.size()), after = stretches.get((k + 1) % runs.size());
			int last = (run.from + run.edges) % n;
			if (mine == null) {
				// as it was, but for its first corner when the wall before has moved; every run leaves its last corner to the next
				boolean moved = before != null && !Double.isNaN(before.getLast().line);
				if (!moved) {
					out.add(new double[] {xs[run.from], zs[run.from]});
				}
				for (int e = 1; e < run.edges; e++) {
					out.add(new double[] {xs[(run.from + e) % n], zs[(run.from + e) % n]});
				}
				continue;
			}
			for (int s = 0; s < mine.size(); s++) {
				Stretch st = mine.get(s);
				boolean first = s == 0, end = s == mine.size() - 1;
				if (Double.isNaN(st.line)) {
					boolean moved = first && before != null && !Double.isNaN(before.getLast().line);
					if (!moved) {
						out.add(at(xs, zs, run, st.a));
					}
					between(xs, zs, run, st.a, st.e, out);
					if (!end) {
						out.add(at(xs, zs, run, st.e));
					}
					continue;
				}
				double a = st.a, e = st.e;
				if (first) {
					a = corner(xs, zs, run, run.from, (run.from + n - 1) % n, before, true, st);
				}
				if (end) {
					e = corner(xs, zs, run, last, (last + 1) % n, after, false, st);
				}
				boolean shared = first && before != null && !Double.isNaN(before.getLast().line);
				if (!shared) { // the run before has put this corner down already
					out.add(run.flat ? new double[] {a, st.line} : new double[] {st.line, a});
				}
				out.add(run.flat ? new double[] {e, st.line} : new double[] {st.line, e});
			}
		}
		return closed(out, xs, zs);
	}

	/**
	 * Where the first or the last stretch of a run meets the wall beside it: the line of that wall when it has moved, or the
	 * point where the line of the stretch cuts it when it stays.
	 */
	private static double corner(int[] xs, int[] zs, Run run, int vertex, int beyond, List<Stretch> beside, boolean first, Stretch st) {
		double here = run.flat ? xs[vertex] : zs[vertex];
		if (beside != null) {
			Stretch s = first ? beside.getLast() : beside.getFirst();
			if (!Double.isNaN(s.line)) {
				return s.line;
			}
		}
		double across = run.flat ? zs[vertex] : xs[vertex], thereAcross = run.flat ? zs[beyond] : xs[beyond], there = run.flat ? xs[beyond] : zs[beyond];
		double rise = thereAcross - across;
		if (Math.abs(rise) < 5) {
			return here;
		}
		double t = (st.line - across) / rise;
		return t > 0.8 || t < -2 ? here : Math.clamp(here + (there - here) * t, here - 12, here + 12);
	}

	/** The point of a run at a place along it, on the old outline. */
	private static double[] at(int[] xs, int[] zs, Run run, double along) {
		int n = xs.length;
		for (int e = 0; e < run.edges; e++) {
			int i = (run.from + e) % n, j = (i + 1) % n;
			double a = run.flat ? xs[i] : zs[i], b = run.flat ? xs[j] : zs[j];
			if (along >= Math.min(a, b) - 1e-6 && along <= Math.max(a, b) + 1e-6 && a != b) {
				double t = (along - a) / (b - a);
				return new double[] {xs[i] + (xs[j] - xs[i]) * t, zs[i] + (zs[j] - zs[i]) * t};
			}
		}
		int last = (run.from + run.edges) % n;
		return new double[] {xs[last], zs[last]};
	}

	/** The old corners of a run strictly between two places along it. */
	private static void between(int[] xs, int[] zs, Run run, double a, double e, List<double[]> out) {
		int n = xs.length;
		for (int k = 1; k < run.edges; k++) {
			int i = (run.from + k) % n;
			double along = run.flat ? xs[i] : zs[i];
			if (along > Math.min(a, e) + 1 && along < Math.max(a, e) - 1) {
				out.add(new double[] {xs[i], zs[i]});
			}
		}
	}

	/** Cuts a run where its lots meet and where another house leans on it; null when it stays as it is from end to end. */
	private List<Stretch> stretches(Building b, int[] xs, int[] zs, Run run) {
		int n = xs.length, last = (run.from + run.edges) % n;
		double a = run.flat ? xs[run.from] : zs[run.from], e = run.flat ? xs[last] : zs[last], length = Math.abs(e - a);
		if (length < SHORT) {
			return null;
		}
		Polygon2 p = b.shape();
		double step = e > a ? 10 : -10;
		// what there is at every metre: the lot, whether a house leans on the wall, whether one stands close
		int samples = (int) Math.max(1, Math.round(length / 10));
		int[] lot = new int[samples];
		boolean[] party = new boolean[samples], tight = new boolean[samples];
		double[] line = new double[samples];
		for (int s = 0; s < samples; s++) {
			double along = a + (s + 0.5) / samples * (e - a);
			double[] q = at(xs, zs, run, along);
			line[s] = run.flat ? q[1] : q[0];
			double ox = run.flat ? 0 : 1, oz = run.flat ? 1 : 0;
			if (p.contains(q[0] + ox * 6, q[1] + oz * 6)) {
				ox = -ox;
				oz = -oz;
			}
			lot[s] = b.lotAt((int) Math.floor((q[0] - ox * 6) / 10), (int) Math.floor((q[1] - oz * 6) / 10));
			party[s] = other(p, q[0] + ox * 8, q[1] + oz * 8) || other(p, q[0] + ox * 16, q[1] + oz * 16);
			tight[s] = other(p, q[0] + ox * 24, q[1] + oz * 24) || other(p, q[0] + ox * 32, q[1] + oz * 32);
		}
		List<Stretch> out = new ArrayList<>();
		boolean any = false;
		for (int s = 0; s < samples; ) {
			int t = s + 1;
			while (t < samples && party[t] == party[s] && (party[s] || lot[t] == lot[s])) {
				t++;
			}
			double from = s == 0 ? a : a + s / (double) samples * (e - a), to = t == samples ? e : a + t / (double) samples * (e - a);
			if (party[s]) {
				out.add(new Stretch(from, to, Double.NaN));
			} else {
				double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
				boolean near = false;
				for (int k = s; k < t; k++) {
					near |= tight[k];
				}
				double[] q0 = at(xs, zs, run, from), q1 = at(xs, zs, run, to);
				for (double v : new double[] {run.flat ? q0[1] : q0[0], run.flat ? q1[1] : q1[0]}) {
					low = Math.min(low, v);
					high = Math.max(high, v);
				}
				for (int k = s; k < t; k++) {
					low = Math.min(low, line[k]);
					high = Math.max(high, line[k]);
				}
				int pieces = Math.max(1, (int) Math.ceil((high - low) / 2 / (near ? TIGHT : MOST) - 1e-9));
				for (int k = 0; k < pieces; k++) {
					double f = from + (to - from) * k / pieces, g = from + (to - from) * (k + 1) / pieces;
					double[] qf = at(xs, zs, run, f), qg = at(xs, zs, run, g);
					out.add(new Stretch(f, g, ((run.flat ? qf[1] : qf[0]) + (run.flat ? qg[1] : qg[0])) / 2));
					stretches++;
				}
				steps += (high - low) / 10;
				any = true;
			}
			s = t;
		}
		return any ? out : null;
	}

	/** The new ring in whole decimetres without idle points, or null when it would not be an outline any more. */
	private static int[][] closed(List<double[]> points, int[] xs, int[] zs) {
		List<int[]> q = new ArrayList<>();
		for (double[] v : points) {
			int[] r = {(int) Math.round(v[0]), (int) Math.round(v[1])};
			if (q.isEmpty() || q.getLast()[0] != r[0] || q.getLast()[1] != r[1]) {
				q.add(r);
			}
		}
		while (q.size() > 1 && q.getFirst()[0] == q.getLast()[0] && q.getFirst()[1] == q.getLast()[1]) {
			q.removeLast();
		}
		for (int i = 0; i < q.size() && q.size() > 4; i++) { // points in the middle of a side along the axes
			int[] a = q.get((i + q.size() - 1) % q.size()), m = q.get(i), b = q.get((i + 1) % q.size());
			if (a[0] == m[0] && m[0] == b[0] || a[1] == m[1] && m[1] == b[1]) {
				q.remove(i--);
			}
		}
		int n = q.size();
		if (n < 4) {
			return null;
		}
		int[] nx = new int[n], nz = new int[n];
		for (int i = 0; i < n; i++) {
			nx[i] = q.get(i)[0];
			nz[i] = q.get(i)[1];
		}
		double was = area(xs, zs), is = area(nx, nz), round = 0;
		for (int i = 0; i < xs.length; i++) {
			round += Math.hypot(xs[(i + 1) % xs.length] - xs[i], zs[(i + 1) % xs.length] - zs[i]);
		}
		if (Math.signum(was) != Math.signum(is) || Math.abs(was - is) > Math.max(round * 3, Math.abs(was) * 0.12) || crosses(nx, nz)) {
			return null;
		}
		return new int[][] {nx, nz};
	}

	private static double area(int[] xs, int[] zs) {
		double s = 0;
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			s += (double) xs[j] * zs[i] - (double) xs[i] * zs[j];
		}
		return s / 2;
	}

	/** Whether two sides of a ring that are not neighbours cut one another. */
	static boolean crosses(int[] xs, int[] zs) {
		int n = xs.length;
		for (int i = 0; i < n; i++) {
			int i2 = (i + 1) % n;
			for (int j = i + 2; j < n; j++) {
				int j2 = (j + 1) % n;
				if (j2 == i) {
					continue;
				}
				long d1 = side(xs, zs, i, i2, j), d2 = side(xs, zs, i, i2, j2), d3 = side(xs, zs, j, j2, i), d4 = side(xs, zs, j, j2, i2);
				if ((d1 > 0 && d2 < 0 || d1 < 0 && d2 > 0) && (d3 > 0 && d4 < 0 || d3 < 0 && d4 > 0)) {
					return true;
				}
			}
		}
		return false;
	}

	private static long side(int[] xs, int[] zs, int a, int b, int c) {
		return (long) (xs[b] - xs[a]) * (zs[c] - zs[a]) - (long) (zs[b] - zs[a]) * (xs[c] - xs[a]);
	}
}
