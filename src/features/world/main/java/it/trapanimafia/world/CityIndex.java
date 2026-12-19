package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.Arrays;

/**
 * Uniform grid (64 x 64 blocks) over the dataset: maps a block window to the features that may touch it.
 * Immutable after construction, so it is safe to query from world-generation worker threads.
 */
public final class CityIndex {
	public static final int CELL = 64;
	/** Extra blocks around roads (sidewalks, lamps) and buildings (balconies) registered in the grid. */
	private static final int ROAD_MARGIN = 6;
	private static final int BUILDING_MARGIN = 2;
	/** The widest crown of a tree (the great ficus of the Villa Margherita), registered around its trunk. */
	public static final int TREE_MARGIN = 14;

	private final int minCellX, minCellZ, cellsX, cellsZ;
	private final int[][] buildings, roads, areas, barriers, pois, trees;

	public CityIndex(CityData data) {
		minCellX = Math.floorDiv(data.regionMinX() - 64, CELL);
		minCellZ = Math.floorDiv(data.regionMinZ() - 64, CELL);
		cellsX = Math.floorDiv(data.regionMaxX() + 64, CELL) - minCellX + 1;
		cellsZ = Math.floorDiv(data.regionMaxZ() + 64, CELL) - minCellZ + 1;
		Builder b = new Builder(cellsX * cellsZ);
		for (int i = 0; i < data.buildings().size(); i++) {
			Building f = data.buildings().get(i);
			b.add(0, i, f.shape().minX / 10 - BUILDING_MARGIN, f.shape().minZ / 10 - BUILDING_MARGIN,
					f.shape().maxX / 10 + BUILDING_MARGIN, f.shape().maxZ / 10 + BUILDING_MARGIN);
		}
		for (int i = 0; i < data.roads().size(); i++) {
			Road f = data.roads().get(i);
			int m = f.widthDm() / 20 + ROAD_MARGIN;
			b.add(1, i, f.line().minX / 10 - m, f.line().minZ / 10 - m, f.line().maxX / 10 + m, f.line().maxZ / 10 + m);
		}
		for (int i = 0; i < data.areas().size(); i++) {
			Area f = data.areas().get(i);
			b.add(2, i, f.shape().minX / 10, f.shape().minZ / 10, f.shape().maxX / 10, f.shape().maxZ / 10);
		}
		for (int i = 0; i < data.barriers().size(); i++) {
			Barrier f = data.barriers().get(i);
			b.add(3, i, f.line().minX / 10 - 2, f.line().minZ / 10 - 2, f.line().maxX / 10 + 2, f.line().maxZ / 10 + 2);
		}
		for (int i = 0; i < data.pois().size(); i++) {
			Poi f = data.pois().get(i);
			b.add(4, i, f.blockX(), f.blockZ(), f.blockX(), f.blockZ());
		}
		for (int i = 0; i < data.trees().size(); i++) {
			var t = data.trees().get(i);
			b.add(5, i, t.blockX() - TREE_MARGIN, t.blockZ() - TREE_MARGIN, t.blockX() + TREE_MARGIN, t.blockZ() + TREE_MARGIN);
		}
		buildings = b.finish(0);
		roads = b.finish(1);
		areas = b.finish(2);
		barriers = b.finish(3);
		pois = b.finish(4);
		trees = b.finish(5);
	}

	public int[] buildings(int x0, int z0, int x1, int z1) {
		return query(buildings, x0, z0, x1, z1);
	}

	public int[] roads(int x0, int z0, int x1, int z1) {
		return query(roads, x0, z0, x1, z1);
	}

	/** Area indices in ascending dataset order (= ascending priority). */
	public int[] areas(int x0, int z0, int x1, int z1) {
		return query(areas, x0, z0, x1, z1);
	}

	public int[] barriers(int x0, int z0, int x1, int z1) {
		return query(barriers, x0, z0, x1, z1);
	}

	public int[] pois(int x0, int z0, int x1, int z1) {
		return query(pois, x0, z0, x1, z1);
	}

	/** The trees whose crown may reach the window (registered with {@link #TREE_MARGIN} around the trunk). */
	public int[] trees(int x0, int z0, int x1, int z1) {
		return query(trees, x0, z0, x1, z1);
	}

	private int[] query(int[][] grid, int x0, int z0, int x1, int z1) {
		int cx0 = Math.max(0, Math.floorDiv(x0, CELL) - minCellX);
		int cz0 = Math.max(0, Math.floorDiv(z0, CELL) - minCellZ);
		int cx1 = Math.min(cellsX - 1, Math.floorDiv(x1, CELL) - minCellX);
		int cz1 = Math.min(cellsZ - 1, Math.floorDiv(z1, CELL) - minCellZ);
		if (cx0 > cx1 || cz0 > cz1) {
			return new int[0];
		}
		if (cx0 == cx1 && cz0 == cz1) {
			int[] cell = grid[cz0 * cellsX + cx0];
			return cell == null ? new int[0] : cell;
		}
		int total = 0;
		for (int cz = cz0; cz <= cz1; cz++) {
			for (int cx = cx0; cx <= cx1; cx++) {
				int[] cell = grid[cz * cellsX + cx];
				total += cell == null ? 0 : cell.length;
			}
		}
		int[] out = new int[total];
		int n = 0;
		for (int cz = cz0; cz <= cz1; cz++) {
			for (int cx = cx0; cx <= cx1; cx++) {
				int[] cell = grid[cz * cellsX + cx];
				if (cell != null) {
					System.arraycopy(cell, 0, out, n, cell.length);
					n += cell.length;
				}
			}
		}
		Arrays.sort(out);
		int unique = 0;
		for (int i = 0; i < n; i++) {
			if (i == 0 || out[i] != out[i - 1]) {
				out[unique++] = out[i];
			}
		}
		return Arrays.copyOf(out, unique);
	}

	private final class Builder {
		private final int[][][] lists = new int[6][][];
		private final int[][] sizes = new int[6][];

		Builder(int cells) {
			for (int t = 0; t < 6; t++) {
				lists[t] = new int[cells][];
				sizes[t] = new int[cells];
			}
		}

		void add(int type, int index, int x0, int z0, int x1, int z1) {
			int cx0 = Math.max(0, Math.floorDiv(x0, CELL) - minCellX);
			int cz0 = Math.max(0, Math.floorDiv(z0, CELL) - minCellZ);
			int cx1 = Math.min(cellsX - 1, Math.floorDiv(x1, CELL) - minCellX);
			int cz1 = Math.min(cellsZ - 1, Math.floorDiv(z1, CELL) - minCellZ);
			for (int cz = cz0; cz <= cz1; cz++) {
				for (int cx = cx0; cx <= cx1; cx++) {
					int c = cz * cellsX + cx;
					int[] list = lists[type][c];
					if (list == null) {
						list = lists[type][c] = new int[4];
					} else if (sizes[type][c] == list.length) {
						list = lists[type][c] = Arrays.copyOf(list, list.length * 2);
					}
					list[sizes[type][c]++] = index;
				}
			}
		}

		int[][] finish(int type) {
			int[][] out = new int[lists[type].length][];
			for (int c = 0; c < out.length; c++) {
				if (lists[type][c] != null) {
					out[c] = Arrays.copyOf(lists[type][c], sizes[type][c]);
				}
			}
			return out;
		}
	}
}
