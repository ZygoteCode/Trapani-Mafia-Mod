package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Every street one can walk along, as one network (NC-12): OpenStreetMap gives the streets that meet the same point, so the
 * crossings are exact and a path knows along which street each of its legs goes. Squares are crossed straight, not walked round.
 * There is one more for those who drive: only carriageways, the one-way streets one way, the big roads before the lanes. Built once
 * for a dataset, in some tens of milliseconds; a path from one end of the city to the other takes a few. Pure and safe to ask from
 * any thread.
 */
public final class StreetGraph {
	/** A leg away from the streets: from the door to the street, or across a yard. */
	public static final int OFF = -1;
	/** What a metre away from the streets is worth, so that nobody is sent through the houses. */
	private static final double OFF_COST = 1.6;
	/** A street that ends this near another one, in blocks, meets it: a footway drawn up to the kerb. */
	private static final double GAP = 6;
	/** A piece of network with fewer crossings than this is an island: a pontoon, a yard, the paths of a park drawn apart. */
	private static final int ISLAND = 120;

	/**
	 * A way from a place to another.
	 *
	 * @param x      its points, in blocks
	 * @param way    for the leg that leaves each point but the last: the street (index of the dataset), {@link #OFF}, or a square
	 *               ({@link #square})
	 * @param meet   for each point, whether more than two streets meet there
	 * @param metres how long it is
	 */
	public record Path(double[] x, double[] z, int[] way, boolean[] meet, double metres) {
		public int size() {
			return x.length;
		}

		/** The index of the area a leg crosses, or -1 when it goes along a street. */
		public static int square(int way) {
			return way <= -2 ? -2 - way : -1;
		}
	}

	/** A place on the stretch of street from node {@code a} to node {@code b}; {@code oneWay}: one goes on only towards b. */
	private record Hit(int road, int a, int b, double x, double z, double off, boolean oneWay) {
	}

	private static volatile StreetGraph walking, driving, stepFree, heavy;

	private final CityData data;
	private final CityIndex index;
	private final boolean drive;
	/** The network without steps nor slopes steeper than eight in a hundred (phase 19 [UL-39]): for a wheelchair, a pram, a walking frame. */
	private final boolean level;
	/** The least a metre costs: what the straight line to the goal is worth. */
	private final double least;
	private final double[] xs, zs;
	private final int[] first, to, way;
	private final float[] cost;
	/** The nodes of each street, one for each of its points. */
	private final int[][] nodesOf;
	/** Whether a node belongs to a network worth walking on. */
	private final boolean[] main;
	/** The nodes on the edge or inside of each square. */
	private final Map<Integer, int[]> squares = new HashMap<>();

	/** The network of a dataset for those who walk (the last one asked for is kept). */
	public static StreetGraph of(CityData data, CityIndex index) {
		StreetGraph g = walking;
		if (g == null || g.data != data) {
			synchronized (StreetGraph.class) {
				g = walking;
				if (g == null || g.data != data) {
					walking = g = new StreetGraph(data, index, false, false);
				}
			}
		}
		return g;
	}

	/** The network for those who drive. */
	public static StreetGraph driving(CityData data, CityIndex index) {
		StreetGraph g = driving;
		if (g == null || g.data != data) {
			synchronized (StreetGraph.class) {
				g = driving;
				if (g == null || g.data != data) {
					driving = g = new StreetGraph(data, index, true, false);
				}
			}
		}
		return g;
	}

	/** The network for who cannot take steps (phase 19 [UL-39]): no steps, no slope over eight in a hundred. */
	public static StreetGraph stepFree(CityData data, CityIndex index) {
		StreetGraph g = stepFree;
		if (g == null || g.data != data) {
			synchronized (StreetGraph.class) {
				g = stepFree;
				if (g == null || g.data != data) {
					stepFree = g = new StreetGraph(data, index, false, true);
				}
			}
		}
		return g;
	}

	/** The network of the heavy vehicles (phase 19 [UL-27]): the streets of {@link Pesanti}, the large ones before the others. */
	public static StreetGraph heavy(CityData data, CityIndex index) {
		StreetGraph g = heavy;
		if (g == null || g.data != data) {
			synchronized (StreetGraph.class) {
				g = heavy;
				if (g == null || g.data != data) {
					heavy = g = new StreetGraph(data, index, true, false, true);
				}
			}
		}
		return g;
	}

	private StreetGraph(CityData data, CityIndex index, boolean drive, boolean level) {
		this(data, index, drive, level, false);
	}

	private StreetGraph(CityData data, CityIndex index, boolean drive, boolean level, boolean lorries) {
		this.data = data;
		this.index = index;
		this.drive = drive;
		this.level = level;
		least = drive ? 0.55 : 1;
		List<double[]> points = new ArrayList<>();
		List<int[]> edges = new ArrayList<>();
		List<Float> costs = new ArrayList<>();
		Map<Long, Integer> at = new HashMap<>();
		List<Road> roads = data.roads();
		nodesOf = new int[roads.size()][];
		for (int r = 0; r < roads.size(); r++) {
			Road road = roads.get(r);
			if (lorries && !Pesanti.allowed(data, road)) {
				continue;
			}
			if (drive ? !RouteFinder.drivable(road) : !walkable(road) || level && road.kind() == it.trapanimafia.world.city.CityEnums.RoadKind.STEPS) {
				continue;
			}
			boolean oneWay = drive && road.hasFlag(CityEnums.FLAG_ONEWAY);
			Polyline2 l = road.line();
			int[] nodes = new int[l.size()];
			for (int v = 0; v < nodes.length; v++) {
				int x = l.x(v), z = l.z(v);
				nodes[v] = at.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL), k -> {
					points.add(new double[] {x / 10.0, z / 10.0});
					return points.size() - 1;
				});
				if (v > 0 && nodes[v] != nodes[v - 1]) {
					join(points, edges, costs, nodes[v - 1], nodes[v], r, drive ? slowness(road) * (lorries ? Pesanti.worse(road) : 1) : effort(road));
					if (oneWay) {
						edges.getLast()[3] = 1;
					}
				}
			}
			nodesOf[r] = nodes;
		}
		int n = points.size();
		if (!drive) {
			bridge(points, edges, costs, degrees(edges, n));
			cross(points, edges, costs);
		}
		xs = new double[n];
		zs = new double[n];
		for (int i = 0; i < n; i++) {
			xs[i] = points.get(i)[0];
			zs[i] = points.get(i)[1];
		}
		// the network as arrays: the edges of node i stand from first[i] to first[i + 1]
		int[] degree = degrees(edges, n);
		first = new int[n + 1];
		for (int i = 0; i < n; i++) {
			first[i + 1] = first[i] + degree[i];
		}
		to = new int[first[n]];
		way = new int[to.length];
		cost = new float[to.length];
		int[] fill = first.clone();
		for (int e = 0; e < edges.size(); e++) {
			int[] edge = edges.get(e);
			for (int side = 0; side < 2; side++) {
				int k = fill[edge[side]]++;
				to[k] = edge[1 - side];
				way[k] = edge[2];
				cost[k] = side == 1 && edge[3] == 1 ? Float.POSITIVE_INFINITY : costs.get(e); // against a one-way street nobody goes
			}
		}
		// without steps: the legs that climb more than eight in a hundred are closed, both ways
		if (level) {
			for (int i = 0; i < n; i++) {
				for (int k = first[i]; k < first[i + 1]; k++) {
					if (PercorsoAccessibile.steep(xs[i], zs[i], xs[to[k]], zs[to[k]])) {
						cost[k] = Float.POSITIVE_INFINITY;
					}
				}
			}
		}
		main = networks(n);
	}

	private static void join(List<double[]> points, List<int[]> edges, List<Float> costs, int a, int b, int way, double effort) {
		double[] p = points.get(a), q = points.get(b);
		edges.add(new int[] {a, b, way, 0});
		costs.add((float) (Math.hypot(p[0] - q[0], p[1] - q[1]) * effort));
	}

	private static int[] degrees(List<int[]> edges, int n) {
		int[] degree = new int[n];
		for (int[] e : edges) {
			degree[e[0]]++;
			degree[e[1]]++;
		}
		return degree;
	}

	/** Streets one may walk along: not the motorway, not the railway. */
	public static boolean walkable(Road r) {
		return switch (r.kind()) {
			case MOTORWAY, TRUNK, RAIL -> false;
			default -> r.line().size() >= 2 && (!r.hasFlag(CityEnums.FLAG_TUNNEL) || r.hasFlag(CityEnums.FLAG_PASSAGE));
		};
	}

	/** What a metre of a street is worth: a pleasant one is a metre, the steps and the tracks are a bit more, the big roads too. */
	private static double effort(Road r) {
		return switch (r.kind()) {
			case PEDESTRIAN, LIVING_STREET -> 1.0;
			case FOOTWAY, RESIDENTIAL, UNCLASSIFIED, TERTIARY, CYCLEWAY -> 1.03;
			case STEPS, PATH, SECONDARY -> 1.1;
			case PRIMARY, SERVICE -> 1.15;
			default -> 1.3;
		};
	}

	/** The same for a car: the faster the road the better, the lanes of the old town only when there is no other way. */
	private static double slowness(Road r) {
		return switch (r.kind()) {
			case MOTORWAY -> 0.55;
			case TRUNK -> 0.6;
			case PRIMARY -> 0.75;
			case SECONDARY -> 0.85;
			case TERTIARY -> 0.95;
			case UNCLASSIFIED -> 1.05;
			case RESIDENTIAL -> 1.15;
			case LIVING_STREET, SERVICE -> 1.6;
			default -> 2.5;
		};
	}

	/** A footway that ends a step before the kerb of a street goes on to it. */
	private void bridge(List<double[]> points, List<int[]> edges, List<Float> costs, int[] degree) {
		int n = points.size();
		for (int r = 0; r < nodesOf.length; r++) {
			int[] nodes = nodesOf[r];
			if (nodes == null) {
				continue;
			}
			for (int end : new int[] {nodes[0], nodes[nodes.length - 1]}) {
				if (degree[end] != 1) {
					continue;
				}
				double[] p = points.get(end);
				int best = -1;
				double bestD = GAP;
				for (int o : index.roads((int) (p[0] - GAP), (int) (p[1] - GAP), (int) (p[0] + GAP), (int) (p[1] + GAP))) {
					if (o == r || nodesOf[o] == null) {
						continue;
					}
					for (int other : nodesOf[o]) {
						double[] q = points.get(other);
						double d = Math.hypot(p[0] - q[0], p[1] - q[1]);
						if (other != end && d < bestD) {
							bestD = d;
							best = other;
						}
					}
				}
				if (best >= 0 && best < n) {
					join(points, edges, costs, end, best, OFF, 1.2);
				}
			}
		}
	}

	/** The squares: whoever comes in from a street walks straight to the one that leaves on the other side. */
	private void cross(List<double[]> points, List<int[]> edges, List<Float> costs) {
		List<Area> areas = data.areas();
		for (int a = 0; a < areas.size(); a++) {
			Area area = areas.get(a);
			if (area.kind() != AreaKind.PEDESTRIAN) {
				continue;
			}
			int x0 = area.shape().minX / 10 - 2, z0 = area.shape().minZ / 10 - 2, x1 = area.shape().maxX / 10 + 2, z1 = area.shape().maxZ / 10 + 2;
			if (x1 - x0 > 260 || z1 - z0 > 260) {
				continue;
			}
			List<Integer> doors = new ArrayList<>();
			for (int r : index.roads(x0, z0, x1, z1)) {
				if (nodesOf[r] == null) {
					continue;
				}
				for (int node : nodesOf[r]) {
					double[] p = points.get(node);
					if (!doors.contains(node) && near(area, p[0], p[1])) {
						doors.add(node);
					}
				}
			}
			if (doors.size() < 2 || doors.size() > 60) {
				continue;
			}
			for (int i = 0; i < doors.size(); i++) {
				for (int j = i + 1; j < doors.size(); j++) {
					double[] p = points.get(doors.get(i)), q = points.get(doors.get(j));
					double d = Math.hypot(p[0] - q[0], p[1] - q[1]);
					if (d > 8 && clear(area, p[0], p[1], q[0], q[1])) {
						join(points, edges, costs, doors.get(i), doors.get(j), -2 - a, 1.02);
					}
				}
			}
			squares.put(a, doors.stream().mapToInt(Integer::intValue).toArray());
		}
	}

	private static boolean near(Area area, double x, double z) {
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (area.shape().containsBlock((int) Math.floor(x + dx * 1.5), (int) Math.floor(z + dz * 1.5))) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether one walks straight from a point of the square to the other: all on its paving, no house in the way. */
	private boolean clear(Area area, double x0, double z0, double x1, double z1) {
		double d = Math.hypot(x1 - x0, z1 - z0);
		int steps = (int) Math.ceil(d / 1.5);
		for (int s = 0; s <= steps; s++) {
			double x = x0 + (x1 - x0) * s / steps, z = z0 + (z1 - z0) * s / steps;
			if (!near(area, x, z) || building((int) Math.floor(x), (int) Math.floor(z))) {
				return false;
			}
		}
		return true;
	}

	private boolean building(int x, int z) {
		for (int b : index.buildings(x, z, x, z)) {
			if (data.buildings().get(b).shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** The nodes of the networks that are not islands. */
	private boolean[] networks(int n) {
		boolean[] seen = new boolean[n], out = new boolean[n];
		int[] queue = new int[n];
		for (int s = 0; s < n; s++) {
			if (seen[s]) {
				continue;
			}
			int head = 0, tail = 0;
			queue[tail++] = s;
			seen[s] = true;
			while (head < tail) {
				int u = queue[head++];
				for (int k = first[u]; k < first[u + 1]; k++) {
					if (!seen[to[k]]) {
						seen[to[k]] = true;
						queue[tail++] = to[k];
					}
				}
			}
			if (tail >= ISLAND) {
				for (int i = 0; i < tail; i++) {
					out[queue[i]] = true;
				}
			}
		}
		return out;
	}

	public int nodes() {
		return xs.length;
	}

	/** How many nodes belong to the networks one walks on. */
	public int walked() {
		int n = 0;
		for (boolean m : main) {
			n += m ? 1 : 0;
		}
		return n;
	}

	// ------------------------------------------------------------------ asking

	/** Whether the edge between two nodes of a street is closed to who drives. */
	private boolean shut(Closures.Stretch closed, int road, int a, int b) {
		if (closed == null || road != closed.road()) {
			return false;
		}
		int[] nodes = nodesOf[road];
		for (int v = closed.from() + 1; v <= closed.to(); v++) {
			if (nodes[v - 1] == a && nodes[v] == b || nodes[v - 1] == b && nodes[v] == a) {
				return true;
			}
		}
		return false;
	}

	/** The street or square under one's feet or the nearest one: where a walk can begin, the nearest first. */
	private List<Hit> hits(double x, double z) {
		Closures.Stretch closed = drive ? Closures.now() : null;
		List<Hit> out = new ArrayList<>();
		for (int r = 24; r <= 1600 && out.isEmpty(); r *= 4) {
			for (int road : index.roads((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
				int[] nodes = nodesOf[road];
				if (nodes == null || !main[nodes[0]]) {
					continue;
				}
				Hit best = null;
				for (int s = 1; s < nodes.length; s++) {
					if (closed != null && closed.leg(road, s - 1, s)) {
						continue;
					}
					double ax = xs[nodes[s - 1]], az = zs[nodes[s - 1]], dx = xs[nodes[s]] - ax, dz = zs[nodes[s]] - az;
					double len2 = dx * dx + dz * dz;
					double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0, 1);
					double qx = ax + t * dx, qz = az + t * dz, off = Math.hypot(qx - x, qz - z);
					if (off <= r && (best == null || off < best.off)) {
						best = new Hit(road, nodes[s - 1], nodes[s], qx, qz, off, drive && data.roads().get(road).hasFlag(CityEnums.FLAG_ONEWAY));
					}
				}
				if (best != null) {
					out.add(best);
				}
			}
		}
		for (Map.Entry<Integer, int[]> square : squares.entrySet()) {
			Area area = data.areas().get(square.getKey());
			if (area.shape().containsBlock((int) Math.floor(x), (int) Math.floor(z))) {
				for (int node : square.getValue()) {
					if (main[node] && clear(area, x, z, xs[node], zs[node])) {
						out.add(new Hit(-2 - square.getKey(), node, node, x, z, 0, false));
					}
				}
			}
		}
		out.sort(Comparator.comparingDouble(Hit::off));
		double nearest = out.isEmpty() ? 0 : out.getFirst().off;
		out.removeIf(h -> h.off > nearest + 14);
		return out.size() > 24 ? out.subList(0, 24) : out;
	}

	/** Whether one reaches g from f without leaving a one-way stretch the wrong way. */
	private boolean along(Hit f, Hit g) {
		return !f.oneWay || Math.hypot(g.x - xs[f.a], g.z - zs[f.a]) >= Math.hypot(f.x - xs[f.a], f.z - zs[f.a]);
	}

	/** The shortest walk (or drive) between two places (blocks), or null when there is no street near one of them or no way between them. */
	public Path walk(double fx, double fz, double tx, double tz) {
		List<Hit> from = hits(fx, fz), goal = hits(tx, tz);
		if (from.isEmpty() || goal.isEmpty()) {
			return null;
		}
		Closures.Stretch closed = drive ? Closures.now() : null;
		int n = xs.length;
		float[] dist = new float[n];
		int[] prev = new int[n], by = new int[n];
		Arrays.fill(dist, Float.MAX_VALUE);
		PriorityQueue<float[]> queue = new PriorityQueue<>((a, b) -> Float.compare(a[0], b[0]));
		double best = Double.MAX_VALUE;
		Hit bestFrom = null, bestGoal = null;
		int bestNode = -1;
		for (int i = 0; i < from.size(); i++) {
			Hit f = from.get(i);
			for (Hit g : goal) {
				// the same stretch of the same street, or both in the same square
				if (f.road == g.road && f.road >= 0 && f.a == g.a && f.b == g.b && along(f, g)) {
					double c = (f.off + g.off) * OFF_COST + Math.hypot(f.x - g.x, f.z - g.z);
					if (c < best) {
						best = c;
						bestFrom = f;
						bestGoal = g;
					}
				}
			}
			for (int node : f.oneWay ? new int[] {f.b} : new int[] {f.a, f.b}) {
				float c = (float) (f.off * OFF_COST + Math.hypot(xs[node] - f.x, zs[node] - f.z));
				if (c < dist[node]) {
					dist[node] = c;
					prev[node] = -1 - i;
					by[node] = f.road;
					queue.add(new float[] {(float) (c + least * Math.hypot(xs[node] - tx, zs[node] - tz)), node});
				}
			}
		}
		Map<Integer, List<Hit>> ends = new HashMap<>();
		for (Hit g : goal) {
			ends.computeIfAbsent(g.a, k -> new ArrayList<>()).add(g);
			if (g.b != g.a && !g.oneWay) {
				ends.computeIfAbsent(g.b, k -> new ArrayList<>()).add(g);
			}
		}
		while (!queue.isEmpty()) {
			float[] head = queue.poll();
			if (head[0] >= best) {
				break;
			}
			int u = (int) head[1];
			float d = dist[u];
			if (head[0] > d + least * Math.hypot(xs[u] - tx, zs[u] - tz) + 0.01) {
				continue; // a shorter way to it was found meanwhile
			}
			for (Hit g : ends.getOrDefault(u, List.of())) {
				double c = d + Math.hypot(xs[u] - g.x, zs[u] - g.z) + g.off * OFF_COST;
				if (c < best) {
					best = c;
					bestGoal = g;
					bestNode = u;
					bestFrom = null;
				}
			}
			for (int k = first[u]; k < first[u + 1]; k++) {
				int v = to[k];
				float c = d + cost[k];
				if (c < dist[v] && !shut(closed, way[k], u, v)) {
					dist[v] = c;
					prev[v] = u;
					by[v] = way[k];
					queue.add(new float[] {(float) (c + least * Math.hypot(xs[v] - tx, zs[v] - tz)), v});
				}
			}
		}
		if (bestGoal == null) {
			return null;
		}
		List<double[]> line = new ArrayList<>();
		// x, z, way that leaves the point, whether streets meet there; written from the end
		line.add(new double[] {tx, tz, OFF, 0});
		line.add(new double[] {bestGoal.x, bestGoal.z, OFF, 0});
		if (bestFrom != null) {
			line.add(new double[] {bestFrom.x, bestFrom.z, bestFrom.road, 0});
		} else {
			int after = bestGoal.road;
			int u = bestNode;
			while (true) {
				line.add(new double[] {xs[u], zs[u], after, streets(u) > 2 ? 1 : 0});
				after = by[u];
				if (prev[u] < 0) {
					bestFrom = from.get(-1 - prev[u]);
					line.add(new double[] {bestFrom.x, bestFrom.z, after, 0});
					break;
				}
				u = prev[u];
			}
		}
		line.add(new double[] {fx, fz, OFF, 0});
		return path(line.reversed());
	}

	/** How many ways leave a crossing. */
	private int streets(int node) {
		int n = 0;
		for (int k = first[node]; k < first[node + 1]; k++) {
			n += way[k] >= 0 ? 1 : 0;
		}
		return n;
	}

	/** The line without the legs that are no longer than a step. */
	private static Path path(List<double[]> line) {
		List<double[]> keep = new ArrayList<>();
		for (double[] p : line) {
			double[] before = keep.isEmpty() ? null : keep.getLast();
			if (before != null && Math.hypot(p[0] - before[0], p[1] - before[1]) < 0.4) {
				before[2] = p[2]; // the leg that leaves the second of the two is the one that counts
				before[3] = Math.max(before[3], p[3]);
				continue;
			}
			keep.add(p.clone());
		}
		int n = keep.size();
		double[] x = new double[n], z = new double[n];
		int[] way = new int[Math.max(0, n - 1)];
		boolean[] meet = new boolean[n];
		double metres = 0;
		for (int i = 0; i < n; i++) {
			x[i] = keep.get(i)[0];
			z[i] = keep.get(i)[1];
			meet[i] = keep.get(i)[3] > 0;
			if (i < n - 1) {
				way[i] = (int) keep.get(i)[2];
			}
			if (i > 0) {
				metres += Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
			}
		}
		return new Path(x, z, way, meet, metres);
	}
}
