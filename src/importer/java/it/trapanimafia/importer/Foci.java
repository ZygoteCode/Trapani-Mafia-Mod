package it.trapanimafia.importer;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.LandMask;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

/**
 * Where a river or a canal of the map meets the sea at its own level, the sea goes in (phase 20 [PV-37]): the harbour canal of Mazara, that OpenStreetMap has as the water
 * of the Mazaro, the mouths of the Belice and of the Modione. The coastline passes before them; here it is opened as far up as the ground is no higher than the quays.
 */
final class Foci {
	/** How high the ground of the map may be where the water is still that of the sea, in metres. */
	private static final double LEVEL = 2.4;
	/** The strip the map leaves between the water of the river and that of the sea, in blocks. */
	private static final int GAP = 3;

	/** How many columns have become sea. */
	int opened;

	LandMask open(LandMask land, List<Area> areas, int minX, int minZ, int maxX, int maxZ) {
		TerrainModel terrain = TerrainModel.get();
		if (terrain == null) {
			return land;
		}
		int wide = maxX - minX + 1, high = maxZ - minZ + 1;
		BitSet river = new BitSet(wide * high);
		for (Area a : areas) {
			if (a.kind() != AreaKind.WATER) {
				continue;
			}
			var s = a.shape();
			for (int z = Math.max(minZ, Math.floorDiv(s.minZ, 10)); z <= Math.min(maxZ, Math.floorDiv(s.maxZ, 10)); z++) {
				for (int x = Math.max(minX, Math.floorDiv(s.minX, 10)); x <= Math.min(maxX, Math.floorDiv(s.maxX, 10)); x++) {
					if (s.containsBlock(x, z) && land.isLand(x, z) && terrain.heightAt(x + 0.5, z + 0.5) <= LEVEL) {
						river.set((z - minZ) * wide + x - minX);
					}
				}
			}
		}
		if (river.isEmpty()) {
			return land;
		}
		// from the sea up the river, over the strip between the two
		BitSet sea = new BitSet(wide * high);
		ArrayDeque<int[]> next = new ArrayDeque<>();
		for (int k = river.nextSetBit(0); k >= 0; k = river.nextSetBit(k + 1)) {
			int x = minX + k % wide, z = minZ + k / wide;
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				for (int g = 1; g <= GAP; g++) {
					int px = x + d[0] * g, pz = z + d[1] * g;
					if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ && !land.isLand(px, pz)) {
						for (int b = 0; b < g; b++) {
							next.add(new int[] {x + d[0] * b, z + d[1] * b});
						}
						break;
					}
				}
			}
		}
		while (!next.isEmpty()) {
			int[] p = next.poll();
			int k = (p[1] - minZ) * wide + p[0] - minX;
			if (sea.get(k)) {
				continue;
			}
			sea.set(k);
			opened++;
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int px = p[0] + d[0], pz = p[1] + d[1];
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ && river.get((pz - minZ) * wide + px - minX)) {
					next.add(new int[] {px, pz});
				}
			}
		}
		if (opened == 0) {
			return land;
		}
		int[] rowStart = new int[land.rows() + 1];
		int[] runs = new int[1 << 14];
		int at = 0;
		for (int r = 0; r < land.rows(); r++) {
			rowStart[r] = at;
			int z = land.minZ() + r;
			for (int k = land.rowStart()[r]; k < land.rowStart()[r + 1]; k += 2) {
				int start = land.runs()[k];
				for (int x = start; x <= land.runs()[k + 1]; x++) {
					boolean cut = x == land.runs()[k + 1] || z >= minZ && z <= maxZ && x >= minX && x <= maxX && sea.get((z - minZ) * wide + x - minX);
					if (cut) {
						if (x > start) {
							if (at + 2 > runs.length) {
								runs = Arrays.copyOf(runs, runs.length * 2);
							}
							runs[at++] = start;
							runs[at++] = x;
						}
						start = x + 1;
					}
				}
			}
		}
		rowStart[land.rows()] = at;
		return new LandMask(land.minZ(), rowStart, Arrays.copyOf(runs, at));
	}
}
