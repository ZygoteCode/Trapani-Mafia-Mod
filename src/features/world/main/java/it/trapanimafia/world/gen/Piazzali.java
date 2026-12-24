package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;

/**
 * The open ground to which OpenStreetMap gives no name and no use, between the mapped places and the houses. In the country it is grass; in
 * a town it is not: the quays of the harbour are slabs of stone and, behind them, asphalt; in the old town between the sea and the sea
 * whatever is not a house is paved; round the blocks of flats there are yards of concrete (photographs of Wikimedia Commons: Via
 * Ammiraglio Staiti, the ferry terminal, the garden of Viale Regina Elena, PalaIlio). What the map does give a use to, a bed, a
 * pitch, stays as the map has it. Pure, unit-tested in {@code PiazzaliTest}.
 */
public final class Piazzali {
	/** What the ground is made of. */
	public enum Ground {
		/** Grass and earth, as the map leaves it. */
		EARTH,
		ASPHALT,
		/** The paving of the old town. */
		PAVING,
		/** The big light slabs of the quays. */
		QUAY,
		/** Concrete: the yards of the boatyards and of the blocks of flats. */
		YARD,
		/** Interlocking pavers. */
		PAVERS
	}

	/** The middle of the sports hall, how far its asphalt goes, and the strip of it towards the car park: Piazzale Ilio. */
	private static final int HALL_X = 1075, HALL_Z = 391, ROUND = 74, WEST = 946, NORTH = 318, SOUTH = 506;
	/** The garden of Viale Regina Elena and the one of the Casina delle Palme: {x0, z0, x1, z1}. */
	private static final int[][] GARDENS = {{-456, 348, -401, 394}, {-398, 360, -355, 407}};
	/** How far from the water the slabs of a quay go, in blocks. */
	private static final int SLABS = 10;
	/** Where the quays of the ferries end and those of the fishermen and of the boatyards begin. */
	private static final int BOATYARDS = 270;
	/** South of here, across the water, the docks of the fishing harbour. */
	private static final int DOCKS = 540;
	/** How far from a block of flats its yard goes. */
	public static final double YARD = 8;

	private Piazzali() {
	}

	/** The ground of a column without a use of its own. */
	public static Ground of(CityData data, CityIndex index, int x, int z) {
		return of(data, index.buildings(x - 8, z - 8, x + 8, z + 8), x, z);
	}

	/** The same, with the buildings that may be near. */
	public static Ground of(CityData data, int[] near, int x, int z) {
		if (x >= WEST && x <= HALL_X + ROUND && z >= NORTH && z <= SOUTH && (x < HALL_X || Math.hypot(x - HALL_X, z - HALL_Z) <= ROUND)) {
			return Ground.ASPHALT;
		}
		if (it.trapanimafia.world.Spianate.y(x, z) != Integer.MIN_VALUE) {
			return Ground.ASPHALT;
		}
		for (int[] g : GARDENS) {
			if (x >= g[0] && x <= g[2] && z >= g[1] && z <= g[3]) {
				return Ground.PAVERS;
			}
		}
		if (HarbourWorks.harbour(x, z)) {
			if (water(data, x, z, SLABS)) {
				return x < BOATYARDS || !HarbourWorks.trapani(x, z) ? Ground.QUAY : Ground.YARD;
			}
			if (water(data, x, z, 48) || z >= DOCKS && HarbourWorks.trapani(x, z)) {
				return Ground.ASPHALT;
			}
		}
		if (oldTown(x, z)) {
			return x < -880 ? Ground.ASPHALT : Ground.PAVING; // out there the barracks and the yards of the port
		}
		return house(data, near, x, z, YARD) <= YARD ? Ground.YARD : Ground.EARTH;
	}

	/** By the water of a small port of the province: the slabs of the quay, the asphalt of what is behind it, null farther from the water. */
	static Ground quayside(CityData data, int x, int z) {
		return water(data, x, z, SLABS) ? Ground.QUAY : water(data, x, z, 36) ? Ground.ASPHALT : null;
	}

	/** The old town, from the barracks on the point to Via XXX Gennaio and Piazza Vittorio Veneto, between the two seas; to the south it goes as far as the bastion. */
	public static boolean oldTown(int x, int z) {
		return x >= -1240 && (x <= 100 || x <= 205 && z >= 230) && z >= -90 && z <= 460;
	}

	/**
	 * How far the nearest house is whose ground is paved up to its walls, up to {@code reach} blocks and {@link Double#MAX_VALUE} beyond: one
	 * of the old towns, or a block of flats of three storeys or more; a low house out of town has its garden.
	 */
	public static double house(CityData data, int[] near, int x, int z, double reach) {
		double best = Double.MAX_VALUE, px = x * 10 + 5, pz = z * 10 + 5, r = reach * 10;
		for (int b : near) {
			Building bd = data.buildings().get(b);
			var s = bd.shape();
			if (px < s.minX - r || px > s.maxX + r || pz < s.minZ - r || pz > s.maxZ + r
					|| bd.levels() < 3 && bd.epoch() != Epoch.MEDIEVAL && bd.epoch() != Epoch.BAROQUE && bd.epoch() != Epoch.NINETEENTH) {
				continue;
			}
			double d = s.distanceToEdge(px, pz) / 10;
			if (d <= reach && d < best) {
				best = d;
			}
		}
		return best;
	}

	/** Whether there is water within some blocks of a column. */
	private static boolean water(CityData data, int x, int z, int reach) {
		int step = reach <= SLABS ? 3 : 6, ways = reach <= SLABS ? 16 : 24;
		for (int r = step; r < reach + step; r += step) {
			int far = Math.min(r, reach);
			for (int k = 0; k < ways; k++) {
				double a = k * 2 * Math.PI / ways;
				if (!data.landMask().isLand(x + (int) Math.round(far * Math.cos(a)), z + (int) Math.round(far * Math.sin(a)))) {
					return true;
				}
			}
		}
		return false;
	}
}
