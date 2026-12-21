package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The streets of the town without the false humps (phase 19). The terrain is right to a few centimetres, but a block is a metre: where a flat street lies
 * about half a metre between two blocks, the noise of the survey makes it go up one and down again in a few steps, hundreds of times in the town. Here the
 * level of every street is read metre by metre along its axis, the streets joined where they meet, and a short stretch that stands higher than everything
 * round it, or lower, takes the level of its neighbours; and of two carriageways side by side the second takes the level of the first. A stretch that goes on climbing is a real slope and stays as it is; so does a rise of more than
 * a metre and a third. The levels depend only on the data: the generator and whoever looks for the ground find the same.
 */
final class Livellamento {
	/** The town, in blocks: the hamlets and the mountain keep the terrain as it is. */
	private static final int WEST = -1500, EAST = 4800, NORTH = -2100, SOUTH = 2300;
	/** The longest false hump, in metres of street altogether; how far from the ground a street may be brought. */
	static final int SHORT = 34;
	static final double MOST = 1.35;
	private static final int PASSES = 4;

	private static volatile CityData cachedFor;
	private static volatile Livellamento cached;

	/** For each street of the town the level of the ground block at each metre of its axis, and where its segments begin; null for the others. */
	private final short[][] levels;
	private final float[][] starts;
	/** How many stretches were brought to the level of their neighbours. */
	final int flattened;

	static Livellamento of(CityData data) {
		if (cachedFor != data) {
			synchronized (Livellamento.class) {
				if (cachedFor != data) {
					cached = new Livellamento(data);
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	/** The ground block of a street at a point of its axis, on one of its segments; {@link Integer#MIN_VALUE} for the streets that keep the terrain. */
	int level(CityData data, int road, int segment, double pxDm, double pzDm) {
		short[] at = levels[road];
		if (at == null) {
			return Integer.MIN_VALUE;
		}
		Polyline2 l = data.roads().get(road).line();
		double s = starts[road][segment - 1] + Math.hypot(pxDm - l.x(segment - 1), pzDm - l.z(segment - 1)) / 10;
		return at[Math.clamp(Math.round(s), 0, at.length - 1)];
	}

	private Livellamento(CityData data) {
		int n = data.roads().size();
		levels = new short[n][];
		starts = new float[n][];
		int[] first = new int[n];
		int total = 0;
		Map<Long, int[]> corners = new HashMap<>();
		for (int r = 0; r < n; r++) {
			Road rd = data.roads().get(r);
			Polyline2 l = rd.line();
			if (StreetLevels.reachDm(rd) < 0 || rd.layer() != 0 || rd.hasFlag(CityEnums.FLAG_BRIDGE) || l.size() < 2 || l.minX < WEST * 10 || l.maxX > EAST * 10 || l.minZ < NORTH * 10 || l.maxZ > SOUTH * 10) {
				continue;
			}
			float[] start = new float[l.size()];
			for (int v = 1; v < l.size(); v++) {
				start[v] = start[v - 1] + (float) (Math.hypot(l.x(v) - l.x(v - 1), l.z(v) - l.z(v - 1)) / 10);
			}
			starts[r] = start;
			levels[r] = new short[Math.round(start[l.size() - 1]) + 1];
			first[r] = total;
			total += levels[r].length;
		}
		double[] height = new double[total];
		short[] level = new short[total];
		// the neighbours of a metre of street: the ones before and after, and where streets share a corner those of the others
		int[] next = new int[total], corner = new int[total];
		Arrays.fill(next, -1);
		Arrays.fill(corner, -1);
		int[] parent = new int[total];
		for (int r = 0; r < n; r++) {
			if (levels[r] == null) {
				continue;
			}
			Polyline2 l = data.roads().get(r).line();
			int v = 1;
			for (int k = 0; k < levels[r].length; k++) {
				while (v < l.size() - 1 && k > starts[r][v]) {
					v++;
				}
				double len = Math.max(1e-6, starts[r][v] - starts[r][v - 1]), t = Math.clamp((k - starts[r][v - 1]) / len, 0.0, 1.0);
				double x = (l.x(v - 1) + (l.x(v) - l.x(v - 1)) * t) / 10, z = (l.z(v - 1) + (l.z(v) - l.z(v - 1)) * t) / 10;
				TerrainModel m = TerrainModel.get();
				double h = m == null ? Double.NaN : m.heightAt(x, z);
				int i = first[r] + k;
				height[i] = Double.isNaN(h) ? TrapaniGrid.GROUND_Y - TrapaniGrid.SEA_SURFACE_Y : h;
				level[i] = (short) (TerrainModel.groundBlock(x, z) - TrapaniGrid.SEA_SURFACE_Y);
				if (k + 1 < levels[r].length) {
					next[i] = i + 1;
				}
			}
			for (int c = 0; c < l.size(); c++) {
				int i = first[r] + Math.min(levels[r].length - 1, Math.round(starts[r][c]));
				int[] before = corners.putIfAbsent((long) l.x(c) << 32 ^ l.z(c) & 0xFFFFFFFFL, new int[] {i});
				if (before != null && before[0] != i && corner[i] < 0) {
					corner[i] = before[0]; // a chain to the first street that has the corner
				}
			}
		}
		int brought = 0;
		beside(data, first, height, level);
		for (int pass = 0; pass < PASSES; pass++) {
			for (int i = 0; i < total; i++) {
				parent[i] = i;
			}
			for (int i = 0; i < total; i++) {
				for (int j : new int[] {next[i], corner[i]}) {
					if (j >= 0 && level[i] == level[j]) {
						union(parent, i, j);
					}
				}
			}
			int[] size = new int[total];
			short[] low = new short[total], high = new short[total];
			double[] least = new double[total], most = new double[total];
			Arrays.fill(low, Short.MAX_VALUE);
			Arrays.fill(high, Short.MIN_VALUE);
			Arrays.fill(least, Double.MAX_VALUE);
			Arrays.fill(most, -Double.MAX_VALUE);
			for (int i = 0; i < total; i++) {
				int a = find(parent, i);
				size[a]++;
				least[a] = Math.min(least[a], height[i]);
				most[a] = Math.max(most[a], height[i]);
				for (int j : new int[] {next[i], corner[i]}) {
					if (j < 0 || level[i] == level[j]) {
						continue;
					}
					int b = find(parent, j);
					low[a] = (short) Math.min(low[a], level[j]);
					high[a] = (short) Math.max(high[a], level[j]);
					low[b] = (short) Math.min(low[b], level[i]);
					high[b] = (short) Math.max(high[b], level[i]);
				}
			}
			int now = 0;
			short[] after = level.clone();
			for (int i = 0; i < total; i++) {
				int a = find(parent, i);
				if (size[a] > SHORT || low[a] == Short.MAX_VALUE) {
					continue;
				}
				boolean hump = high[a] < level[i] && most[a] - high[a] < MOST, dip = low[a] > level[i] && low[a] - least[a] < MOST;
				if (hump || dip) {
					after[i] = hump ? high[a] : low[a];
					now += a == i ? 1 : 0;
				}
			}
			level = after;
			brought += now;
			if (now == 0) {
				break;
			}
		}
		flattened = brought;
		beside(data, first, height, level);
		for (int r = 0; r < n; r++) {
			for (int k = 0; levels[r] != null && k < levels[r].length; k++) {
				levels[r][k] = (short) (level[first[r] + k] + TrapaniGrid.SEA_SURFACE_Y);
			}
		}
	}

	/**
	 * Two carriageways that run side by side and touch are one road: the second takes, metre by metre, the level of the first (the busier, or the one that comes
	 * first in the data), unless the ground says there is really a step between them.
	 */
	private void beside(CityData data, int[] first, double[] height, short[] level) {
		Map<Long, java.util.List<int[]>> cells = new HashMap<>();
		java.util.List<Integer> order = new java.util.ArrayList<>();
		for (int r = 0; r < levels.length; r++) {
			if (levels[r] != null && StreetLevels.carriageway(data.roads().get(r))) {
				order.add(r);
			}
		}
		order.sort(java.util.Comparator.comparingInt((Integer r) -> -StreetLevels.rank(data.roads().get(r).kind())).thenComparingInt(r -> r));
		for (int r : order) {
			Road road = data.roads().get(r);
			Polyline2 l = road.line();
			double half = StreetLevels.halfWidthDm(road) / 10;
			int v = 1;
			for (int k = 0; k < levels[r].length; k++) {
				while (v < l.size() - 1 && k > starts[r][v]) {
					v++;
				}
				double len = Math.max(1e-6, starts[r][v] - starts[r][v - 1]), t = Math.clamp((k - starts[r][v - 1]) / len, 0.0, 1.0);
				double ux = (l.x(v) - l.x(v - 1)) / 10.0 / len, uz = (l.z(v) - l.z(v - 1)) / 10.0 / len, x = l.x(v - 1) / 10.0 + ux * len * t, z = l.z(v - 1) / 10.0 + uz * len * t;
				int cx = Math.floorDiv((int) Math.floor(x), 16), cz = Math.floorDiv((int) Math.floor(z), 16), i = first[r] + k, best = -1;
				double least = Double.MAX_VALUE;
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						for (int[] o : cells.getOrDefault((long) (cx + dx) << 32 | (cz + dz) & 0xFFFFFFFFL, java.util.List.of())) {
							// {road, metre, x and z in centimetres, the way there in thousandths, half the width in centimetres}
							double d = Math.hypot(o[2] / 100.0 - x, o[3] / 100.0 - z);
							if (o[0] != r && d < least && d < half + o[6] / 100.0 - 0.3 && Math.abs(ux * o[4] + uz * o[5]) > 940) {
								least = d;
								best = first[o[0]] + o[1];
							}
						}
					}
				}
				if (best >= 0 && Math.abs(level[best] - height[i]) < 1.6) {
					level[i] = level[best];
				}
				cells.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, c -> new java.util.ArrayList<>()).add(new int[] {r, k, (int) Math.round(x * 100), (int) Math.round(z * 100), (int) Math.round(ux * 1000),
						(int) Math.round(uz * 1000), (int) Math.round(half * 100)});
			}
		}
	}

	private static int find(int[] parent, int i) {
		while (parent[i] != i) {
			parent[i] = parent[parent[i]];
			i = parent[i];
		}
		return i;
	}

	private static void union(int[] parent, int a, int b) {
		int x = find(parent, a), y = find(parent, b);
		if (x != y) {
			parent[Math.max(x, y)] = Math.min(x, y);
		}
	}
}
