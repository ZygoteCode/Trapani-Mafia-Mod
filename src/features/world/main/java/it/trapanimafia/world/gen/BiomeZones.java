package it.trapanimafia.world.gen;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;

/**
 * Which biome every place of the city has (TF-18, TF-22): the sea turquoise over the sands, blue offshore and green in the
 * harbour, the basins of the salt pans blue, pink or white like their brine, the mountain of Erice with a climate of its
 * own. The biomes have the same air and differ in their water (tools/gen_biomi.py).
 * <p>
 * Pure function of the dataset and of the terrain.
 */
public final class BiomeZones {
	public enum Zone {
		CITTA("trapani"), MARE_BASSO("mare_basso"), MARE("mare"), MARE_APERTO("mare_aperto"), PORTO("porto"), FREDDA("salina_fredda"), ROSA("salina_rosa"),
		BIANCA("salina_bianca"), ERICE("erice");

		/** The name of the biome. */
		public final String id;

		Zone(String id) {
			this.id = id;
		}

		boolean basin() {
			return this == FREDDA || this == ROSA || this == BIANCA;
		}
	}

	/** Depth of the sea, in metres, down to which it is turquoise, and down to which it is not yet the blue of the open sea. */
	private static final double SANDS = -5, SHELF = -13;
	/** Height over the sea from which the climate is the mountain's. */
	private static final double MOUNTAIN = 250;

	private BiomeZones() {
	}

	/** The zone where there is no dataset: the open sea round the province, the hills beyond its border. */
	static Zone wild(int x, int z) {
		TerrainModel terrain = TerrainModel.get();
		double h = terrain == null ? Double.NaN : terrain.heightAt(x + 0.5, z + 0.5);
		return h > 0 ? h >= MOUNTAIN ? Zone.ERICE : Zone.CITTA : Double.isNaN(h) || h < SHELF ? Zone.MARE_APERTO : h < SANDS ? Zone.MARE : Zone.MARE_BASSO;
	}

	/** The zone of column (x, z). */
	public static Zone at(CityData data, int x, int z) {
		SaltPans pans = SaltPans.of(data);
		SaltPans.Cell cell = pans.at(x, z);
		if (cell != null && !cell.bank()) {
			return switch (cell.pan().kind()) {
				case EVAPORATION -> Zone.FREDDA;
				case CONCENTRATION -> Zone.ROSA;
				case BRINE, CRUST -> Zone.BIANCA;
				case DRY -> Zone.CITTA;
			};
		}
		TerrainModel terrain = TerrainModel.get();
		double h = terrain == null ? Double.NaN : terrain.heightAt(x + 0.5, z + 0.5);
		boolean land = data.inRegion(x, z) ? data.landMask().isLand(x, z) : x > data.regionMaxX() || z > data.regionMaxZ();
		if (land) {
			return h >= MOUNTAIN ? Zone.ERICE : Zone.CITTA;
		}
		if (data.city() && HarbourWorks.harbour(x, z)) {
			return Zone.PORTO;
		}
		return Double.isNaN(h) || h < SHELF ? Zone.MARE_APERTO : h < SANDS ? Zone.MARE : Zone.MARE_BASSO;
	}

	/**
	 * The zone of a cell of four blocks, the grain of the biomes: the water in it decides, the basins of the salt pans before
	 * the sea, since nothing on the land depends on it.
	 */
	public static Zone cell(CityData data, int qx, int qz) {
		int[] votes = new int[Zone.values().length];
		for (int k = 0; k < 4; k++) {
			votes[at(data, qx * 4 + 1 + 2 * (k & 1), qz * 4 + 1 + (k & 2)).ordinal()]++;
		}
		Zone best = null;
		for (Zone zone : Zone.values()) {
			int n = votes[zone.ordinal()];
			if (n > 0 && (best == null || rank(zone) * 8 + n > rank(best) * 8 + votes[best.ordinal()])) {
				best = zone;
			}
		}
		return best;
	}

	private static int rank(Zone zone) {
		return zone.basin() ? 2 : zone == Zone.CITTA || zone == Zone.ERICE ? 0 : 1;
	}
}
