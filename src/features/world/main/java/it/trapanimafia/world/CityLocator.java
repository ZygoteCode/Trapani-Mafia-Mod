package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

/** Spatial queries used by commands, NPCs and the phone map (streets, buildings, landmarks). */
public final class CityLocator {
	private CityLocator() {
	}

	/** Nearest point on a named street. */
	public record StreetHit(String name, double distance, int x, int z, Road road) {
	}

	/** The door of the building a place is in, when it is known, or the place itself: {x, z}. */
	public static int[] porta(CityRepository.Loaded city, int x, int z) {
		int b = city == null ? -1 : buildingAt(city, x, z);
		if (b >= 0) {
			it.trapanimafia.world.city.CityFeatures.Building building = city.data().buildings().get(b);
			int lot = building.lotAt(x, z);
			it.trapanimafia.world.city.CityFeatures.Lot l = lot >= 0 && lot < building.lots().size() ? building.lots().get(lot) : null;
			l = l == null || l.conPorta() ? l : building.ingresso();
			if (l != null) {
				return new int[] {l.doorX(), l.doorZ()};
			}
		}
		return new int[] {x, z};
	}

	public static StreetHit nearestStreet(CityRepository.Loaded city, double x, double z, int searchRadius) {
		CityData data = city.data();
		double px = x * 10.0, pz = z * 10.0;
		StreetHit best = null;
		int r = searchRadius;
		for (int idx : city.index().roads((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
			Road road = data.roads().get(idx);
			String name = data.string(road.name());
			if (name == null || road.kind() == CityEnums.RoadKind.RAIL) {
				continue;
			}
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
				double dx = bx - ax, dz = bz - az;
				double len2 = dx * dx + dz * dz;
				double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len2));
				double qx = ax + t * dx, qz = az + t * dz;
				double d = Math.hypot(qx - px, qz - pz) / 10.0;
				if (d <= r && (best == null || d < best.distance())) {
					best = new StreetHit(name, d, (int) Math.floor(qx / 10.0), (int) Math.floor(qz / 10.0), road);
				}
			}
		}
		return best;
	}

	/** @return index of the building containing the block column, or -1. */
	public static int buildingAt(CityRepository.Loaded city, int x, int z) {
		for (int idx : city.index().buildings(x, z, x, z)) {
			Building b = city.data().buildings().get(idx);
			if (b.shape().containsBlock(x, z)) {
				return idx;
			}
		}
		return -1;
	}

	/** Block column of the footprint centroid of a landmark, or null. */
	public static int[] landmarkCentroid(CityRepository.Loaded city, Landmark landmark) {
		for (Building b : city.data().buildings()) {
			if (b.landmark() == landmark) {
				double[] c = b.shape().centroid();
				return new int[]{(int) Math.floor(c[0] / 10.0), (int) Math.floor(c[1] / 10.0)};
			}
		}
		return null;
	}

	/**
	 * Street-side arrival point in front of a landmark, or null if the landmark is not in the dataset: the street nearest
	 * to its main door when it is a monument built by hand, otherwise to its middle.
	 */
	public static int[] landmarkArrival(CityRepository.Loaded city, Landmark landmark) {
		for (int bi = 0; bi < city.data().buildings().size(); bi++) {
			Building b = city.data().buildings().get(bi);
			if (b.landmark() == landmark) {
				it.trapanimafia.world.gen.monument.Monument monument = it.trapanimafia.world.gen.monument.Monument.ofBuilding(city.data(), bi);
				int[] door = monument == null ? null : monument.entrance();
				double[] c = door == null ? b.shape().centroid() : new double[]{door[0] * 10 + 5, door[1] * 10 + 5};
				StreetHit hit = nearestStreet(city, c[0] / 10.0, c[1] / 10.0, 120);
				if (hit != null) {
					return new int[]{hit.x(), hit.z()};
				}
				return new int[]{(int) Math.floor(c[0] / 10.0), (int) Math.floor(c[1] / 10.0)};
			}
		}
		return null;
	}
}
