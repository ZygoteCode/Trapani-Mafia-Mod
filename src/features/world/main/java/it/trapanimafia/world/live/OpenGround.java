package it.trapanimafia.world.live;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

/**
 * The ground of the streets and of the squares where something can be put up for a day: paved, level, with nothing built on it and
 * no traffic. From the data alone; what the generator has added there (a bench, a lamp post, a tree) is seen when the thing goes
 * up (SetUps). Pure.
 */
public final class OpenGround {
	/** What one may stand on: anywhere but the traffic, or also the middle of a street without cars. */
	public enum Where {
		/** A square, a park's avenue, a pavement, a pedestrian street. */
		PEOPLE,
		/** Also the carriageways: the road works. */
		ANYWHERE
	}

	private OpenGround() {
	}

	/** Whether something can stand on a column. */
	public static boolean free(CityData data, CityIndex index, int x, int z, Where where) {
		if (!CityTerrain.land(data, x, z) || CityTerrain.built(data, index, x, z)) {
			return false;
		}
		if (it.trapanimafia.world.gen.Cunei.qui(data, index, x, z)) {
			return false;
		}
		StreetLevels.Pick pick = StreetLevels.pick(data, index, x, z, true);
		Road road = pick.road() >= 0 ? data.roads().get(pick.road()) : null;
		if (road != null && (road.kind() == RoadKind.RAIL || road.kind() == RoadKind.STEPS || where == Where.PEOPLE && StreetLevels.carriageway(road))) {
			return false;
		}
		for (int b : index.barriers(x, z, x, z)) {
			Barrier barrier = data.barriers().get(b);
			if (barrier.line().distance(x * 10 + 5, z * 10 + 5) < 12) {
				return false;
			}
		}
		for (int t : index.trees(x, z, x, z)) {
			var tree = data.trees().get(t);
			int dx = tree.blockX() - x, dz = tree.blockZ() - z;
			if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 || dx * dx + dz * dz <= 64 && it.trapanimafia.world.city.TreeKind.of(data.string(tree.species())) == it.trapanimafia.world.city.TreeKind.FICUS_GRANDE) {
				return false; // under the great ficus there are its roots
			}
		}
		for (int p : index.pois(x - 3, z - 3, x + 3, z + 3)) {
			Poi poi = data.pois().get(p);
			boolean stands = switch (poi.kind()) {
				case FOUNTAIN, MONUMENT, MEMORIAL, BENCH, BUS_STOP, TRAFFIC_SIGNALS -> true;
				default -> false;
			};
			if (stands && Math.hypot(poi.blockX() - x, poi.blockZ() - z) < 2.5) {
				return false;
			}
		}
		if (road != null) {
			return true;
		}
		// beside the streets: what is paved, not the lawns, the beds, the water
		boolean paved = pick.pavementOf() >= 0 || it.trapanimafia.world.gen.Piazzali.of(data, index, x, z) != it.trapanimafia.world.gen.Piazzali.Ground.EARTH;
		for (int a : index.areas(x, z, x, z)) {
			Area area = data.areas().get(a);
			if (area.shape().containsBlock(x, z)) {
				switch (area.kind()) {
					case PEDESTRIAN, PARKING, PIER, HARBOUR -> paved = true;
					case WATER, SALT_POND, GRASS, GARDEN, PITCH, PLAYGROUND, PARK, FOREST, SCRUB, WETLAND, CEMETERY, MILITARY, RAILWAY, FARMLAND, VINEYARD, ORCHARD, MEADOW -> {
						return false;
					}
					default -> {
					}
				}
			}
		}
		return paved || where == Where.ANYWHERE;
	}

	/**
	 * The level of a rectangle of ground where something can stand, the block one walks on, or Integer.MIN_VALUE when it is not free or
	 * not level.
	 */
	public static int level(CityData data, CityIndex index, int x0, int z0, int x1, int z1, Where where) {
		int level = Integer.MIN_VALUE;
		for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
			for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
				if (!free(data, index, x, z, where)) {
					return Integer.MIN_VALUE;
				}
				int y = CityTerrain.streetY(x, z);
				if (level != Integer.MIN_VALUE && y != level) {
					return Integer.MIN_VALUE;
				}
				level = y;
			}
		}
		return level;
	}
}
