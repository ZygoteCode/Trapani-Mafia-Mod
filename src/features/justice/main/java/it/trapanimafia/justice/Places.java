package it.trapanimafia.justice;

import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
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

	/** How much farther than another the station of the right corps may be, and how much farther those that take nobody in, in metres. */
	private static final double DI_CORPO = 2_500, SENZA_CAMERE = 200_000;

	/**
	 * Where whoever has been stopped is taken: to the station of the corps that has stopped them, the Carabinieri or the Questura, when it is not much farther than another. The Finanza,
	 * the forest guards, the municipal police and the Capitaneria take nobody in: they bring people to one of the two.
	 */
	static Poi custodia(double x, double z, it.trapanimafia.residents.model.Profession corps) {
		boolean carabinieri = corps == it.trapanimafia.residents.model.Profession.CARABINIERE;
		CityRepository.Loaded near = CityRepository.at((int) x, (int) z), city = CityRepository.get();
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		for (CityRepository.Loaded data : near == null || near == city ? java.util.Arrays.asList(city) : java.util.Arrays.asList(near, city)) {
			for (Poi poi : data == null ? java.util.List.<Poi>of() : data.data().pois()) {
				if (poi.kind() != PoiKind.POLICE) {
					continue;
				}
				String name = data.data().string(poi.name());
				String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
				boolean cc = n.contains("carabinieri") && !n.contains("forestal"), ps = n.contains("questura") || n.contains("commissariato") || n.contains("polizia di stato");
				double d = Math.hypot(poi.blockX() - x, poi.blockZ() - z) + (!cc && !ps ? SENZA_CAMERE : cc == carabinieri ? 0 : DI_CORPO);
				if (d < bestD) {
					bestD = d;
					best = poi;
					if (data != city) {
						ALTROVE.put(poi, data);
					}
				}
			}
		}
		return best;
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
		CityRepository.Loaded here = CityRepository.get();
		return CityLocator.porta(here != null && here.data().inRegion(x, z) ? here : CityRepository.at(x, z), x, z);
	}
}
