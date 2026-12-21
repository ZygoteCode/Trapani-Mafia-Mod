package it.trapanimafia.importer;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;

/**
 * When each part of the town was built (TF-4), drawn by hand on the streets from docs/studi/TRAPANI_FEDELTA_VISIVA.md section 3:
 * the old town inside Via Trenta Gennaio, with the medieval quarters to the east of Via Torrearsa and the palazzi to the
 * west; the grid of the plan of 1869; the twentieth century beyond it; the council houses of Cappuccinelli and of Fontanelle;
 * the villages; Erice. What has been rebuilt since, the height tells, lot by lot (CityFeatures.Building.lotEpoch). The limits
 * are ours, to be checked on the maps of the time. Coordinates in blocks.
 */
final class Zones {
	/** How high the houses of Erice start, in metres over the sea. */
	static final double BORGO = 400;
	/** Via Torrearsa, between the palazzi and the quarter of San Pietro: {x, z} of its two ends. */
	private static final double[] TORREARSA = {-303, 65, -364, 414};
	/** Via Garibaldi, the street of the palazzi to the north of San Pietro. */
	private static final double[] GARIBALDI = {-308, 106, 32, -62};
	/** How far the grid of 1869 goes, and the houses of the first half of the century after it. */
	private static final int GRID_1869 = 1250, TOWN_1940 = 1900;
	/** Council housing, {x0, z0, x1, z1}: Cappuccinelli; Fontanelle Sud. */
	private static final int[][] COUNCIL = {{1370, -1360, 1660, -960}, {2130, 520, 2800, 960}};
	/** The continuous town, Trapani and Casa Santa: beyond it are villages and fields. */
	private static final int TOWN_EAST = 4700, TOWN_SOUTH = 1300, TOWN_NORTH = -3300;
	/** Less of the ground built on than this, and it is the country. */
	private static final double SPARSE = 0.05;

	private Zones() {
	}

	/** The towns of the province, while a square of it is being built (RiquadriImporter); null for the city. */
	static Towns towns;

	/** The old middles of the towns: where, and how far they go. */
	static final class Towns {
		/** A town: its middle in blocks, how far its old houses go, whether they are of the Middle Ages or of the baroque, how many of the low ones have a roof of tiles. */
		record Town(double x, double z, int radius, boolean medieval, double tiles) {
		}

		/** Pantelleria, the only island of the dammusi: south of here in blocks. */
		private static final double DAMMUSI = 100_000;

		/** The roof of a low house nobody has seen from above. */
		it.trapanimafia.world.city.CityEnums.RoofShape roof(double x, double z, Epoch epoch, double height, double area, long hash) {
			int roll = (int) Math.floorMod(hash >> 7, 100);
			if (z > DAMMUSI) {
				return (epoch == Epoch.COUNTRY || epoch == Epoch.VILLAGE) && height < 7.5 && area < 280 && roll < 82 ? it.trapanimafia.world.city.CityEnums.RoofShape.DOME : it.trapanimafia.world.city.CityEnums.RoofShape.FLAT;
			}
			Town t = nearest(x, z);
			double share = t == null ? 0.2 : epoch == Epoch.POSTWAR ? t.tiles * 0.35 : t.tiles;
			return height < 16 && area < 460 && roll < share * 100 ? it.trapanimafia.world.city.CityEnums.RoofShape.HIPPED : it.trapanimafia.world.city.CityEnums.RoofShape.FLAT;
		}

		final java.util.List<Town> all;

		Towns(java.util.List<Town> all) {
			this.all = all;
		}

		private Town nearest(double x, double z) {
			Town best = null;
			for (Town t : all) {
				if (best == null || Math.hypot(t.x - x, t.z - z) / Math.max(120, t.radius) < Math.hypot(best.x - x, best.z - z) / Math.max(120, best.radius)) {
					best = t;
				}
			}
			return best;
		}

		boolean old(double x, double z) {
			Town t = nearest(x, z);
			return t != null && Math.hypot(t.x - x, t.z - z) < t.radius;
		}

		/** The old middle, the streets of the nineteenth century round it, what was built after the war, the villages and the farms. */
		Epoch of(double x, double z, BuildingKind kind, boolean shed, double density) {
			if (shed || kind == BuildingKind.INDUSTRIAL || kind == BuildingKind.WAREHOUSE) {
				return Epoch.WORKS;
			}
			Town t = nearest(x, z);
			double far = t == null ? 1e9 : Math.hypot(t.x - x, t.z - z);
			if (t != null && t.radius > 0) {
				if (far < t.radius) {
					return t.medieval ? Epoch.MEDIEVAL : Epoch.BAROQUE;
				}
				if (far < t.radius * 1.35 && density >= SPARSE) {
					return Epoch.NINETEENTH;
				}
				if (far < t.radius * 1.8 && density >= SPARSE) {
					return Epoch.TWENTIETH;
				}
			}
			return density < SPARSE ? Epoch.COUNTRY : far < 2_600 ? Epoch.POSTWAR : Epoch.VILLAGE;
		}
	}

	static boolean onTheMountain(double x, double z) {
		if (towns != null) {
			return false; // the towns on the hills are not Erice
		}
		TerrainModel terrain = TerrainModel.get();
		return terrain != null && terrain.heightAt(x, z) >= BORGO;
	}

	/**
	 * @param x       the middle of the building, in blocks
	 * @param density how much of the ground round it is built on
	 */
	static Epoch of(double x, double z, BuildingKind kind, boolean historic, boolean shed, double density) {
		if (towns != null) {
			return towns.of(x, z, kind, shed, density);
		}
		if (onTheMountain(x, z)) {
			return Epoch.ERICE;
		}
		if (shed || kind == BuildingKind.INDUSTRIAL || kind == BuildingKind.WAREHOUSE) {
			return Epoch.WORKS;
		}
		if (historic) {
			double garibaldi = GARIBALDI[1] + (x - GARIBALDI[0]) / (GARIBALDI[2] - GARIBALDI[0]) * (GARIBALDI[3] - GARIBALDI[1]);
			double torrearsa = TORREARSA[0] + (z - TORREARSA[1]) / (TORREARSA[3] - TORREARSA[1]) * (TORREARSA[2] - TORREARSA[0]);
			return x > torrearsa + 20 && z > garibaldi + 45 ? Epoch.MEDIEVAL : Epoch.BAROQUE;
		}
		for (int[] c : COUNCIL) {
			if (x > c[0] && z > c[1] && x < c[2] && z < c[3]) {
				return Epoch.COUNCIL;
			}
		}
		boolean town = x < TOWN_EAST && z < TOWN_SOUTH && z > TOWN_NORTH && x > 0;
		if (town && density >= SPARSE) {
			return x < GRID_1869 && z < 260 ? Epoch.NINETEENTH : x < TOWN_1940 && z < 260 && z > -700 ? Epoch.TWENTIETH : Epoch.POSTWAR;
		}
		return density >= SPARSE ? Epoch.VILLAGE : Epoch.COUNTRY;
	}

	/** Whether the estimate of the storeys may follow the epoch: what people live and work in, not churches nor sheds. */
	static boolean houses(BuildingKind kind) {
		return switch (kind) {
			case GENERIC, RESIDENTIAL, HOUSE, APARTMENTS, TERRACE -> true;
			default -> false;
		};
	}

	static boolean historic(int flags) {
		return (flags & CityEnums.FLAG_HISTORIC_CENTRE) != 0;
	}
}
