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

	/** The towns whose court is that of Marsala; the others go to Trapani. */
	private static final java.util.Set<String> MARSALA = java.util.Set.of("marsala", "mazara_del_vallo", "castelvetrano", "campobello_di_mazara", "petrosino", "salemi", "vita", "pantelleria");
	private static final int COURT_X = -6994, COURT_Z = 23283;
	/** The maps the places found out of the city come from: their names are written there. */
	private static final java.util.Map<Poi, CityRepository.Loaded> ALTROVE = java.util.Collections.synchronizedMap(new java.util.HashMap<>());

	/** The nearest place of a kind: about there in the towns of the province, where there is one, or else in the city. For a court, that of the district one is in. */
	static Poi nearest(PoiKind kind, double x, double z) {
		it.trapanimafia.core.provincia.Comuni.Profilo town = it.trapanimafia.core.provincia.Comuni.at(x, z);
		if (kind == PoiKind.COURTHOUSE) {
			return town != null && MARSALA.contains(town.id()) ? in(CityRepository.at(COURT_X, COURT_Z), kind, COURT_X, COURT_Z) : in(CityRepository.get(), kind, 0, 0);
		}
		Poi near = kind == PoiKind.PRISON || town == null ? null : in(CityRepository.at((int) x, (int) z), kind, x, z), city = in(CityRepository.get(), kind, x, z);
		return near != null && (city == null || Math.hypot(near.blockX() - x, near.blockZ() - z) < Math.hypot(city.blockX() - x, city.blockZ() - z)) ? near : city;
	}

	private static Poi in(CityRepository.Loaded data, PoiKind kind, double x, double z) {
		if (data == null) {
			return null;
		}
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		for (Poi poi : data.data().pois()) {
			if (poi.kind() == kind) {
				double d = Math.hypot(poi.blockX() - x, poi.blockZ() - z);
				if (d < bestD) {
					bestD = d;
					best = poi;
				}
			}
		}
		if (best != null && data != CityRepository.get()) {
			ALTROVE.put(best, data);
		}
		return best;
	}

	/** Where the justice of the peace one goes to for the small things sits: in Marsala, Castelvetrano, Pantelleria, or in Trapani. */
	static String pace(double x, double z) {
		it.trapanimafia.core.provincia.Comuni.Profilo town = it.trapanimafia.core.provincia.Comuni.at(x, z);
		return town == null ? "Trapani" : switch (town.id()) {
			case "pantelleria" -> "Pantelleria";
			case "castelvetrano", "campobello_di_mazara" -> "Castelvetrano";
			case "marsala", "mazara_del_vallo", "petrosino", "salemi", "vita" -> "Marsala";
			default -> "Trapani";
		};
	}

	static String name(Poi poi) {
		CityRepository.Loaded city = poi == null ? null : ALTROVE.getOrDefault(poi, CityRepository.get());
		if (city == null) {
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
		int[] door = door(x, z);
		int sx = door[0], sz = door[1];
		BlockPos p = PopulationDirector.walkableNear(level, new BlockPos(sx, it.trapanimafia.world.CityTerrain.standY(sx, sz), sz));
		if (p == null) {
			p = PopulationDirector.walkableNear(level, new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z));
		}
		return p != null ? p : new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z);
	}

	/** The door of the building of a place, when it is known, or the place itself: {x, z}. */
	static int[] door(int x, int z) {
		CityRepository.Loaded here = CityRepository.get(), city = here != null && here.data().inRegion(x, z) ? here : CityRepository.at(x, z);
		int sx = x, sz = z;
		if (city != null) {
			int b = CityLocator.buildingAt(city, x, z);
			if (b >= 0) {
				Building building = city.data().buildings().get(b);
				int lot = building.lotAt(x, z);
				Lot l = lot >= 0 && lot < building.lots().size() ? building.lots().get(lot) : null;
				l = l == null || l.conPorta() ? l : building.ingresso();
				if (l != null) {
					sx = l.doorX();
					sz = l.doorZ();
				}
			}
		}
		return new int[] {sx, sz};
	}
}
