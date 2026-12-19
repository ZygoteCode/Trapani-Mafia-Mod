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
 * A way written as people write it, one street after the other, as in the itinerary of a procession or the stops of a bus line: the
 * shortest walk that goes along those streets in that order. A street that is not on the map is left out at a price, and so is a bit of
 * way along a street that is not named. Where a name is not enough (a square, a church door) the step is a point. Pure: the same list
 * gives the same way.
 */
public final class StreetRoute {
	/** One step: a street by its name on the map, or a place to pass by, when the name is null. */
	public record Step(String street, int x, int z) {
		public static Step street(String name) {
			return new Step(name, 0, 0);
		}

		public static Step at(int x, int z) {
			return new Step(null, x, z);
		}
	}

	/** The way and how far along it each step begins, in blocks (-1 for a street that was left out). */
	public record Way(List<double[]> line, double[] steps) {
		public double length() {
			return RouteFinder.length(line);
		}
	}

	/** Walking where no step says to: five blocks are worth one of the right street. A step left out: as long a way. */
	private static final int ASTRAY = 5, LEFT_OUT = 900, LEFT_OUT_DRIVING = 12_000;
	/** Tenths of a block within which a place counts as reached. */
	private static final double REACHED = 14;

	private StreetRoute() {
	}

	/** The way from the first step to the last, or null when there is none. The first and the last have to be points. */
	public static Way follow(CityData data, CityIndex index, List<Step> steps) {
		return follow(data, index, steps, false, null);
	}

	/**
	 * The same for who drives: only the streets that carry cars, along the one-way ones as one may. Against them it goes too, at a price, as where a lane is kept for
	 * the buses. It looks everywhere within the zone {x0, z0, x1, z1}: long work, for who prepares the data.
	 */
	public static Way drive(CityData data, CityIndex index, List<Step> steps, int[] zone) {
		return follow(data, index, steps, true, zone);
	}

	private static Way follow(CityData data, CityIndex index, List<Step> steps, boolean drives, int[] zone) {
		if (steps.size() < 2 || steps.getFirst().street != null || steps.getLast().street != null) {
			return null;
		}
		int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (Step s : steps) {
			if (s.street == null) {
				minX = Math.min(minX, s.x);
				minZ = Math.min(minZ, s.z);
				maxX = Math.max(maxX, s.x);
				maxZ = Math.max(maxZ, s.z);
			}
		}
		int margin = 800; // a street may go round far beyond the squares that are named
		List<double[]> nodes = new ArrayList<>();
		List<List<int[]>> edges = new ArrayList<>();
		Map<String, Integer> names = new HashMap<>();
		for (int ri : zone != null ? index.roads(zone[0], zone[1], zone[2], zone[3]) : index.roads(minX - margin, minZ - margin, maxX + margin, maxZ + margin)) {
			Road r = data.roads().get(ri);
			if (r.kind() == RoadKind.RAIL || !drives && r.kind() == RoadKind.MOTORWAY || r.line().size() < 2 || drives && !RouteFinder.drivable(r)) {
				continue;
			}
			boolean oneway = drives && r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY);
			String name = data.string(r.name());
			int street = name == null || name.isEmpty() ? 0 : names.computeIfAbsent(name, k -> names.size() + 1);
			// steps and footpaths are for who has no other way
			int slow = r.kind() == RoadKind.STEPS ? 30 : r.kind() == RoadKind.FOOTWAY || r.kind() == RoadKind.SERVICE ? 13 : 10;
			Polyline2 l = r.line();
			int prev = -1;
			for (int v = 0; v < l.size(); v++) {
				int id = nodes.size();
				nodes.add(new double[]{l.x(v) / 10.0, l.z(v) / 10.0});
				edges.add(new ArrayList<>());
				if (prev >= 0) {
					join(nodes, edges, prev, id, street, slow, oneway ? 7 : 1);
				}
				prev = id;
			}
		}
		if (nodes.isEmpty()) {
			return null;
		}
		crossings(nodes, edges);
		int[] wanted = new int[steps.size()];
		for (int k = 0; k < wanted.length; k++) {
			wanted[k] = steps.get(k).street == null ? -1 : names.getOrDefault(steps.get(k).street, -2);
		}
		return walk(nodes, edges, steps, wanted, drives ? LEFT_OUT_DRIVING : LEFT_OUT);
	}

	/**
	 * Dijkstra on the streets times the steps: the state (node, k) has done the steps up to k. A street counts as done as soon as one
	 * has gone along a stretch of it.
	 */
	private static Way walk(List<double[]> nodes, List<List<int[]>> edges, List<Step> steps, int[] wanted, int leftOut) {
		int n = nodes.size(), m = steps.size();
		long[] dist = new long[n * m];
		int[] prev = new int[n * m];
		Arrays.fill(dist, Long.MAX_VALUE);
		Arrays.fill(prev, -1);
		int from = nearest(nodes, steps.getFirst());
		int[] near = new int[m];
		for (int k = 0; k < m; k++) {
			near[k] = steps.get(k).street == null ? nearest(nodes, steps.get(k)) : -1;
		}
		dist[from * m] = 0;
		PriorityQueue<long[]> queue = new PriorityQueue<>((a, b) -> Long.compare(a[1], b[1]));
		queue.add(new long[]{(long) from * m, 0});
		int goal = near[m - 1] * m + m - 1;
		while (!queue.isEmpty()) {
			long[] cur = queue.poll();
			int state = (int) cur[0], u = state / m, k = state % m;
			if (cur[1] > dist[state]) {
				continue;
			}
			if (state == goal) {
				break;
			}
			if (k + 1 < m) {
				Step next = steps.get(k + 1);
				if (next.street == null) {
					// passing by a place: at its nearest corner, or near enough
					if (u == near[k + 1] || k + 1 < m - 1 && Math.hypot(nodes.get(u)[0] - next.x, nodes.get(u)[1] - next.z) < REACHED) {
						relax(dist, prev, queue, state, u * m + k + 1, cur[1]);
					}
				} else if (wanted[k + 1] == -2) {
					relax(dist, prev, queue, state, u * m + k + 1, cur[1]); // not on the map: no fault of ours
				} else {
					relax(dist, prev, queue, state, u * m + k + 1, cur[1] + leftOut * 10L);
				}
			}
			for (int[] e : edges.get(u)) {
				int street = e[2];
				boolean here = street != 0 && wanted[k] == street || street < 0;
				relax(dist, prev, queue, state, e[0] * m + k, cur[1] + (here ? e[1] : (long) e[1] * (wanted[k] < 0 ? 2 : ASTRAY)));
				if (k + 1 < m && street > 0 && wanted[k + 1] == street) {
					relax(dist, prev, queue, state, e[0] * m + k + 1, cur[1] + e[1]);
				}
			}
		}
		if (dist[goal] == Long.MAX_VALUE) {
			return null;
		}
		List<double[]> line = new ArrayList<>();
		List<Integer> done = new ArrayList<>();
		for (int s = goal; s >= 0; s = prev[s]) {
			line.add(nodes.get(s / m));
			done.add(s % m);
		}
		java.util.Collections.reverse(line);
		java.util.Collections.reverse(done);
		double[] begins = new double[m];
		Arrays.fill(begins, -1);
		List<double[]> way = new ArrayList<>();
		double walked = 0;
		for (int i = 0; i < line.size(); i++) {
			double[] p = line.get(i);
			double[] before = way.isEmpty() ? null : way.getLast();
			double leg = before == null ? 0 : Math.hypot(p[0] - before[0], p[1] - before[1]);
			int k = done.get(i);
			if (begins[k] < 0 && (wanted[k] == -1 || leg > 0)) {
				begins[k] = walked;
			}
			if (before == null || leg > 0.05) {
				way.add(p);
				walked += leg;
			}
		}
		return new Way(way, begins);
	}

	private static void relax(long[] dist, int[] prev, PriorityQueue<long[]> queue, int from, int to, long d) {
		if (d < dist[to]) {
			dist[to] = d;
			prev[to] = from;
			queue.add(new long[]{to, d});
		}
	}

	/** @param back how much longer it is to go from b to a */
	private static void join(List<double[]> nodes, List<List<int[]>> edges, int a, int b, int street, int slow, int back) {
		double[] p = nodes.get(a), q = nodes.get(b);
		int w = (int) Math.round(Math.hypot(p[0] - q[0], p[1] - q[1]) * slow);
		edges.get(a).add(new int[]{b, w, street});
		edges.get(b).add(new int[]{a, w * back, street});
	}

	/** Streets meet where their corners are within three blocks; a crossing belongs to all of them (street -1). */
	private static void crossings(List<double[]> nodes, List<List<int[]>> edges) {
		Map<Long, List<Integer>> grid = new HashMap<>();
		for (int i = 0; i < nodes.size(); i++) {
			grid.computeIfAbsent(cell(nodes.get(i)[0], nodes.get(i)[1]), k -> new ArrayList<>()).add(i);
		}
		for (int i = 0; i < nodes.size(); i++) {
			double[] a = nodes.get(i);
			int cx = Math.floorDiv((int) Math.floor(a[0]), 4), cz = Math.floorDiv((int) Math.floor(a[1]), 4);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					for (int j : grid.getOrDefault(((long) (cx + dx) << 32) | ((cz + dz) & 0xFFFFFFFFL), List.of())) {
						double[] b = nodes.get(j);
						if (j > i && Math.hypot(a[0] - b[0], a[1] - b[1]) < 3) {
							join(nodes, edges, i, j, -1, 10, 1);
						}
					}
				}
			}
		}
	}

	private static long cell(double x, double z) {
		return ((long) Math.floorDiv((int) Math.floor(x), 4) << 32) | (Math.floorDiv((int) Math.floor(z), 4) & 0xFFFFFFFFL);
	}

	private static int nearest(List<double[]> nodes, Step p) {
		int best = 0;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < nodes.size(); i++) {
			double d = Math.hypot(nodes.get(i)[0] - p.x, nodes.get(i)[1] - p.z);
			if (d < bestD) {
				bestD = d;
				best = i;
			}
		}
		return best;
	}
}
