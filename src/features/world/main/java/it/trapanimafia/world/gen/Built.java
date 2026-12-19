package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the map has on the ground of a part of the city (buildings, ways, walls), to find room for what it has not: a heap of
 * salt, a stack of containers. By cells, built once for the part that is asked for.
 */
public final class Built {
	private static final int CELL = 32;

	/** Whether a rectangle of blocks matters. */
	public interface Region {
		boolean near(int x0, int z0, int x1, int z1);
	}

	private final Map<Long, List<Object>> cells = new HashMap<>();

	public Built(CityData data, Region region) {
		for (Building b : data.buildings()) {
			add(region, b, b.shape().minX, b.shape().minZ, b.shape().maxX, b.shape().maxZ);
		}
		for (Road r : data.roads()) {
			add(region, r, r.line().minX, r.line().minZ, r.line().maxX, r.line().maxZ);
		}
		for (Barrier b : data.barriers()) {
			add(region, b, b.line().minX, b.line().minZ, b.line().maxX, b.line().maxZ);
		}
	}

	private static long key(int a, int b) {
		return (long) a << 32 | b & 0xFFFFFFFFL;
	}

	private void add(Region region, Object what, int minX, int minZ, int maxX, int maxZ) {
		for (int cz = Math.floorDiv(minZ / 10 - 4, CELL); cz <= Math.floorDiv(maxZ / 10 + 4, CELL); cz++) {
			for (int cx = Math.floorDiv(minX / 10 - 4, CELL); cx <= Math.floorDiv(maxX / 10 + 4, CELL); cx++) {
				if (region.near(cx * CELL, cz * CELL, cx * CELL + CELL - 1, cz * CELL + CELL - 1)) {
					cells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(what);
				}
			}
		}
	}

	/** Whether a building, a way or a wall takes column (x, z), or is nearer than {@code room} blocks (no more than four). */
	public boolean at(int x, int z, double room) {
		double px = x * 10 + 5, pz = z * 10 + 5;
		for (Object o : cells.getOrDefault(key(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)), List.of())) {
			if (o instanceof Building b) {
				if (px > b.shape().minX - 40 && px < b.shape().maxX + 40 && pz > b.shape().minZ - 40 && pz < b.shape().maxZ + 40
						&& (b.shape().contains(px, pz) || b.shape().distanceToEdge(px, pz) < room * 10)) {
					return true;
				}
			} else if (o instanceof Road r && r.line().distance(px, pz) < r.widthDm() / 2.0 + room * 10
					|| o instanceof Barrier w && w.line().distance(px, pz) < room * 10) {
				return true;
			}
		}
		return false;
	}
}
