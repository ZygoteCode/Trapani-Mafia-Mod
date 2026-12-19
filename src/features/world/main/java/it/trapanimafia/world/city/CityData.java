package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.List;

/**
 * The complete, immutable city dataset produced by the importer from OpenStreetMap data.
 *
 * @param osmTimestamp ISO-8601 replication timestamp of the OSM extract
 * @param source       human readable provenance (extract name, licence)
 * @param regionMinX   inclusive block bounds of the imported region
 * @param comune       administrative boundary of the Comune di Trapani (null if unavailable)
 */
public record CityData(
		String osmTimestamp,
		String source,
		double originEasting,
		double originNorthing,
		int utmZone,
		int regionMinX,
		int regionMinZ,
		int regionMaxX,
		int regionMaxZ,
		String[] strings,
		LandMask landMask,
		Polygon2 comune,
		List<Building> buildings,
		List<Road> roads,
		List<Area> areas,
		List<Poi> pois,
		List<Barrier> barriers,
		List<CityFeatures.BusLine> busLines,
		List<CityFeatures.Tree> trees,
		List<CityFeatures.Fixture> fixtures
) {
	/**
	 * 2: building lots (street-facing units with doors and house numbers); 3: bus lines; 4: the trees of OSM with their
	 * species (TF-13); 5: the epoch of the buildings, the measured height of every lot, and the houses of the technical map of
	 * the Region after those of OSM (TF-3, TF-4, TF-15); 6: what stands in the streets, from the drinking fountains to the road
	 * signs. Files of versions 2 to 5 still load, without what came later.
	 */
	public static final int FORMAT_VERSION = 6;

	public String string(int index) {
		return index < 0 || index >= strings.length ? null : strings[index];
	}

	public boolean inRegion(int x, int z) {
		return x >= regionMinX && x <= regionMaxX && z >= regionMinZ && z <= regionMaxZ;
	}
}
