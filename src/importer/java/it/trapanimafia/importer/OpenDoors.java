package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.LandMask;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Every door onto the open (NC-10). The point half a metre inside an outline that runs askew often falls on a column with
 * walls all round, and then the house has no door at all in the game; some doors have a house before them that the map or the
 * pictures have added. Such a door goes to the nearest column of its lot with a free side that is not a courtyard. A door on
 * the edge of a step has a hole beside it: it goes a step or two along the wall, where there is a straight place for it.
 */
final class OpenDoors {
	/** How far a door may move, in blocks: one that is shut in, and one that stands on an edge. */
	private static final int REACH = 9, STEP = 3;

	private final int minX, minZ, cols, rows;
	private final BitSet built, yards;
	private final LandMask land;
	int moved, shifted, shut;

	OpenDoors(List<Building> buildings, LandMask land, int minX, int minZ, int maxX, int maxZ) {
		this.minX = minX - 64;
		this.minZ = minZ - 64;
		this.cols = maxX - minX + 129;
		this.rows = maxZ - minZ + 129;
		this.land = land;
		this.built = new BitSet(cols * rows);
		this.yards = new BitSet(cols * rows);
		for (Building b : buildings) {
			MapHouses.cells(b.shape(), (x, z) -> set(built, x, z));
			if (b.shape().ringCount() > 1) {
				it.trapanimafia.world.city.Polygon2 whole = new it.trapanimafia.world.city.Polygon2(new int[][] {b.shape().ringX(0)}, new int[][] {b.shape().ringZ(0)});
				MapHouses.cells(whole, (x, z) -> set(yards, x, z));
			}
		}
		yards.andNot(built);
	}

	private void set(BitSet bits, int x, int z) {
		if (x >= minX && z >= minZ && x < minX + cols && z < minZ + rows) {
			bits.set((z - minZ) * cols + x - minX);
		}
	}

	private boolean get(BitSet bits, int x, int z) {
		return x >= minX && z >= minZ && x < minX + cols && z < minZ + rows && bits.get((z - minZ) * cols + x - minX);
	}

	private static final int[][] SIDES = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

	/** How good a column is for a door: 0 none, 1 a corner or a place with a wall two steps before it, 2 a free side. */
	private int open(int x, int z) {
		int free = 0, deep = 0;
		for (int[] d : SIDES) {
			int ox = x + d[0], oz = z + d[1];
			if (!get(built, ox, oz) && !get(yards, ox, oz) && land.isLand(ox, oz)) {
				free++;
				deep += get(built, ox + d[0], oz + d[1]) ? 0 : 1;
			}
		}
		return free == 0 ? 0 : free == 1 && deep == 1 ? 2 : 1;
	}

	/** @param keep the buildings whose door is drawn by hand */
	List<Building> apply(List<Building> buildings, java.util.Set<Integer> keep) {
		List<Building> out = new ArrayList<>(buildings.size());
		for (int i = 0; i < buildings.size(); i++) {
			Building b = buildings.get(i);
			List<Lot> lots = null;
			for (int li = 0; li < b.lots().size() && !keep.contains(i); li++) {
				Lot l = b.lots().get(li);
				int now = b.shape().containsBlock(l.doorX(), l.doorZ()) ? open(l.doorX(), l.doorZ()) : 0;
				if (now == 2) {
					continue;
				}
				int[] best = null;
				double bestScore = Double.MAX_VALUE;
				int reach = now == 0 ? REACH : STEP;
				for (int dz = -reach; dz <= reach; dz++) {
					for (int dx = -reach; dx <= reach; dx++) {
						int x = l.doorX() + dx, z = l.doorZ() + dz;
						double score = Math.hypot(dx, dz);
						if (score < bestScore && b.shape().containsBlock(x, z) && b.lotAt(x, z) == li) {
							int open = open(x, z);
							score += open == 1 ? 1.6 : 0;
							if (open > now && score < bestScore) {
								bestScore = score;
								best = new int[] {x, z};
							}
						}
					}
				}
				if (best == null) {
					shut += now == 0 ? 1 : 0;
					continue;
				}
				if (now == 0) {
					moved++;
				} else {
					shifted++;
				}
				lots = lots == null ? new ArrayList<>(b.lots()) : lots;
				lots.set(li, new Lot(l.seedXDm(), l.seedZDm(), best[0], best[1], l.street(), l.houseNumber(), l.levelsDelta(), l.style(), l.synthetic(), l.heightDm()));
			}
			out.add(lots == null ? b : b.withLots(List.copyOf(lots)));
		}
		return out;
	}
}
