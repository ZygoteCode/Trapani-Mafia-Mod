package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Shortest walking routes along the real streets (Dijkstra on the polyline vertices, joined where streets meet).
 * Used for processions and police patrols; {@link #drive} gives driving routes (carriageways only, one-way streets
 * respected) for taxis. Pure functions of the dataset, unit-tested.
 */
public final class RouteFinder {
	private RouteFinder() {
	}

	/** A road-following path through the waypoints (block coordinates), or an empty list. */
	public static List<double[]> route(CityData data, CityIndex index, List<int[]> waypoints) {
		if (waypoints.size() < 2) {
			return List.of();
		}
		int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (int[] w : waypoints) {
			minX = Math.min(minX, w[0]);
			minZ = Math.min(minZ, w[1]);
			maxX = Math.max(maxX, w[0]);
			maxZ = Math.max(maxZ, w[1]);
		}
		int margin = 160;
		int[] roads = index.roads(minX - margin, minZ - margin, maxX + margin, maxZ + margin);
		List<double[]> nodes = new ArrayList<>();
		List<List<int[]>> edges = new ArrayList<>();
		for (int ri : roads) {
			Road r = data.roads().get(ri);
			if (r.kind() == RoadKind.RAIL || r.kind() == RoadKind.MOTORWAY || r.kind() == RoadKind.TRUNK || r.line().size() < 2) {
				continue;
			}
			Polyline2 l = r.line();
			int prev = -1;
			for (int v = 0; v < l.size(); v++) {
				int id = nodes.size();
				nodes.add(new double[]{l.x(v) / 10.0, l.z(v) / 10.0});
				edges.add(new ArrayList<>());
				if (prev >= 0) {
					connect(nodes, edges, prev, id);
				}
				prev = id;
			}
		}
		if (nodes.isEmpty()) {
			return List.of();
		}
		// streets meet where their vertices (almost) coincide
		Map<Long, List<Integer>> grid = new HashMap<>();
		for (int i = 0; i < nodes.size(); i++) {
			grid.computeIfAbsent(cell(nodes.get(i)[0], nodes.get(i)[1]), k -> new ArrayList<>()).add(i);
		}
		for (int i = 0; i < nodes.size(); i++) {
			double[] a = nodes.get(i);
			long c = cell(a[0], a[1]);
			int cx = (int) (c >> 32), cz = (int) c;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					List<Integer> list = grid.get(((long) (cx + dx) << 32) | ((cz + dz) & 0xFFFFFFFFL));
					if (list == null) {
						continue;
					}
					for (int j : list) {
						if (j > i) {
							double[] b = nodes.get(j);
							if ((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) < 3.0 * 3.0) {
								connect(nodes, edges, i, j);
							}
						}
					}
				}
			}
		}
		List<double[]> path = new ArrayList<>();
		for (int k = 0; k + 1 < waypoints.size(); k++) {
			int from = nearest(nodes, waypoints.get(k)), to = nearest(nodes, waypoints.get(k + 1));
			List<double[]> leg = dijkstra(nodes, edges, from, to);
			if (leg.isEmpty()) {
				return List.of();
			}
			if (!path.isEmpty()) {
				leg.removeFirst();
			}
			path.addAll(leg);
		}
		return path;
	}

	/**
	 * A driving route between two points (block coordinates) on the streets that carry cars, respecting one-way
	 * streets and what is closed today ({@link Closures}), or an empty list. The first and last points are the road vertices nearest to the two ends.
	 */
	public static List<double[]> drive(CityData data, CityIndex index, int fromX, int fromZ, int toX, int toZ) {
		int margin = 300;
		int[] roads = index.roads(Math.min(fromX, toX) - margin, Math.min(fromZ, toZ) - margin, Math.max(fromX, toX) + margin,
				Math.max(fromZ, toZ) + margin);
		List<double[]> nodes = new ArrayList<>();
		List<List<int[]>> edges = new ArrayList<>();
		for (int ri : roads) {
			Road r = data.roads().get(ri);
			if (!drivable(r)) {
				continue;
			}
			boolean oneway = r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY);
			Polyline2 l = r.line();
			int prev = -1;
			for (int v = 0; v < l.size(); v++) {
				int id = nodes.size();
				nodes.add(new double[]{l.x(v) / 10.0, l.z(v) / 10.0});
				edges.add(new ArrayList<>());
				if (prev >= 0 && !Closures.leg(ri, v - 1, v)) {
					if (oneway) {
						connectOneWay(nodes, edges, prev, id);
					} else {
						connect(nodes, edges, prev, id);
					}
				}
				prev = id;
			}
		}
		if (nodes.isEmpty()) {
			return List.of();
		}
		joinJunctions(nodes, edges);
		int from = nearest(nodes, new int[]{fromX, fromZ}), to = nearest(nodes, new int[]{toX, toZ});
		return dijkstra(nodes, edges, from, to);
	}

	/** Streets a car can drive on (no footways, steps, tracks, rails). */
	public static boolean drivable(Road r) {
		RoadKind k = r.kind();
		return k.carriesCars() && k != RoadKind.TRACK && r.line().size() >= 2;
	}

	private static void joinJunctions(List<double[]> nodes, List<List<int[]>> edges) {
		Map<Long, List<Integer>> grid = new HashMap<>();
		for (int i = 0; i < nodes.size(); i++) {
			grid.computeIfAbsent(cell(nodes.get(i)[0], nodes.get(i)[1]), k -> new ArrayList<>()).add(i);
		}
		for (int i = 0; i < nodes.size(); i++) {
			double[] a = nodes.get(i);
			long c = cell(a[0], a[1]);
			int cx = (int) (c >> 32), cz = (int) c;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					List<Integer> list = grid.get(((long) (cx + dx) << 32) | ((cz + dz) & 0xFFFFFFFFL));
					if (list == null) {
						continue;
					}
					for (int j : list) {
						if (j > i) {
							double[] b = nodes.get(j);
							if ((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) < 3.0 * 3.0) {
								connect(nodes, edges, i, j);
							}
						}
					}
				}
			}
		}
	}

	private static void connectOneWay(List<double[]> nodes, List<List<int[]>> edges, int a, int b) {
		double[] p = nodes.get(a), q = nodes.get(b);
		edges.get(a).add(new int[]{b, (int) Math.round(Math.hypot(p[0] - q[0], p[1] - q[1]) * 10)});
	}

	/** Total length of a path in blocks. */
	public static double length(List<double[]> path) {
		double d = 0;
		for (int i = 1; i < path.size(); i++) {
			d += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
		}
		return d;
	}

	private static long cell(double x, double z) {
		return ((long) Math.floorDiv((int) Math.floor(x), 4) << 32) | (Math.floorDiv((int) Math.floor(z), 4) & 0xFFFFFFFFL);
	}

	private static void connect(List<double[]> nodes, List<List<int[]>> edges, int a, int b) {
		double[] p = nodes.get(a), q = nodes.get(b);
		int w = (int) Math.round(Math.hypot(p[0] - q[0], p[1] - q[1]) * 10);
		edges.get(a).add(new int[]{b, w});
		edges.get(b).add(new int[]{a, w});
	}

	private static int nearest(List<double[]> nodes, int[] p) {
		int best = 0;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < nodes.size(); i++) {
			double dx = nodes.get(i)[0] - p[0], dz = nodes.get(i)[1] - p[1];
			double d = dx * dx + dz * dz;
			if (d < bestD) {
				bestD = d;
				best = i;
			}
		}
		return best;
	}

	private static List<double[]> dijkstra(List<double[]> nodes, List<List<int[]>> edges, int from, int to) {
		int n = nodes.size();
		int[] dist = new int[n];
		int[] prev = new int[n];
		Arrays.fill(dist, Integer.MAX_VALUE);
		Arrays.fill(prev, -1);
		dist[from] = 0;
		PriorityQueue<int[]> queue = new PriorityQueue<>((a, b) -> Integer.compare(a[1], b[1]));
		queue.add(new int[]{from, 0});
		while (!queue.isEmpty()) {
			int[] cur = queue.poll();
			int u = cur[0];
			if (cur[1] > dist[u]) {
				continue;
			}
			if (u == to) {
				break;
			}
			for (int[] e : edges.get(u)) {
				int nd = dist[u] + e[1];
				if (nd < dist[e[0]]) {
					dist[e[0]] = nd;
					prev[e[0]] = u;
					queue.add(new int[]{e[0], nd});
				}
			}
		}
		if (dist[to] == Integer.MAX_VALUE) {
			return new ArrayList<>();
		}
		List<double[]> out = new ArrayList<>();
		for (int v = to; v >= 0; v = prev[v]) {
			out.add(nodes.get(v));
			if (v == from) {
				break;
			}
		}
		java.util.Collections.reverse(out);
		return out;
	}
}
