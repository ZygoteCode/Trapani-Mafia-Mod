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
 * @param comune       administrative boundary of the Comune di Trapani (null in the squares of the province)
 * @param kept         what has been worked out from it since it was read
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
		List<CityFeatures.Fixture> fixtures,
		Kept kept
) {
	/** A dataset nothing has been worked out from yet. */
	public CityData(String osmTimestamp, String source, double originEasting, double originNorthing, int utmZone, int regionMinX, int regionMinZ, int regionMaxX, int regionMaxZ,
			String[] strings, LandMask landMask, Polygon2 comune, List<Building> buildings, List<Road> roads, List<Area> areas, List<Poi> pois, List<Barrier> barriers,
			List<CityFeatures.BusLine> busLines, List<CityFeatures.Tree> trees, List<CityFeatures.Fixture> fixtures) {
		this(osmTimestamp, source, originEasting, originNorthing, utmZone, regionMinX, regionMinZ, regionMaxX, regionMaxZ, strings, landMask, comune, buildings, roads, areas, pois,
				barriers, busLines, trees, fixtures, new Kept());
	}

	/** A dataset is itself and no other: as a key of a table it is not gone through house by house. */
	@Override
	public boolean equals(Object o) {
		return this == o;
	}

	@Override
	public int hashCode() {
		return kept.number;
	}

	/** What has been worked out from the dataset, each thing in the place of its {@link it.trapanimafia.world.Derivato}. */
	public static final class Kept {
		private static final int MOST = 96;
		private static final java.util.concurrent.atomic.AtomicInteger NEXT = new java.util.concurrent.atomic.AtomicInteger();
		/** The number of the dataset among those read since the start: with it a house of a square is not taken for the one with the same place in another. */
		public final int number = NEXT.getAndIncrement();
		private final java.util.concurrent.atomic.AtomicReferenceArray<Object> values = new java.util.concurrent.atomic.AtomicReferenceArray<>(MOST);
		private final Object[] locks = new Object[MOST];

		Kept() {
			java.util.Arrays.setAll(locks, k -> new Object());
		}

		public Object get(int slot) {
			return values.getAcquire(slot);
		}

		public void set(int slot, Object value) {
			values.setRelease(slot, value);
		}

		public Object lock(int slot) {
			return locks[slot];
		}
	}

	/** Whether it is the city, and not a square of the province: only the city has the boundary of its Comune, its bus lines, the monuments drawn by hand. */
	public boolean city() {
		return comune != null;
	}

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
