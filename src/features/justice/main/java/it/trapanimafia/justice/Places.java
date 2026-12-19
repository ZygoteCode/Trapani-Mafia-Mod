package it.trapanimafia.justice;

import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Real places of the justice system (police stations, the courthouse, the prison) from the OSM dataset. */
final class Places {
	private Places() {
	}

	static Poi nearest(PoiKind kind, double x, double z) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		for (Poi poi : city.data().pois()) {
			if (poi.kind() == kind) {
				double d = Math.hypot(poi.blockX() - x, poi.blockZ() - z);
				if (d < bestD) {
					bestD = d;
					best = poi;
				}
			}
		}
		return best;
	}

	static String name(Poi poi) {
		CityRepository.Loaded city = CityRepository.get();
		if (poi == null || city == null) {
			return "";
		}
		String n = city.data().string(poi.name());
		return n == null ? "" : n;
	}

	/**
	 * A walkable spot in front of the building of a place (its door when the building is known), loading the
	 * chunks around it first. Falls back to the place itself.
	 */
	static BlockPos arrival(ServerLevel level, int x, int z) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.getChunk((x >> 4) + dx, (z >> 4) + dz);
			}
		}
		CityRepository.Loaded city = CityRepository.get();
		int sx = x, sz = z;
		if (city != null) {
			int b = CityLocator.buildingAt(city, x, z);
			if (b >= 0) {
				Building building = city.data().buildings().get(b);
				int lot = building.lotAt(x, z);
				if (lot >= 0 && lot < building.lots().size()) {
					Lot l = building.lots().get(lot);
					sx = l.doorX();
					sz = l.doorZ();
				}
			}
		}
		BlockPos p = PopulationDirector.walkableNear(level, new BlockPos(sx, it.trapanimafia.world.CityTerrain.standY(sx, sz), sz));
		if (p == null) {
			p = PopulationDirector.walkableNear(level, new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z));
		}
		return p != null ? p : new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z);
	}
}
