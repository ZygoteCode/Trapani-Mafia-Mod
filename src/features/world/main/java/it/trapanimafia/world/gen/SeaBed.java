package it.trapanimafia.world.gen;

/**
 * What the bottom of the sea is made of (MA-04, TF-18): the meadows of posidonia that cover the sand off Trapani from three
 * metres down to some thirty, with their clearings; the ledges of calcarenite near the shore; the mud of the harbour. Broad
 * patches, the same in every world.
 */
public final class SeaBed {
	public enum Floor {
		SAND, GRAVEL, ROCK, MUD, MEADOW
	}

	/** Depths between which the posidonia grows, in metres. */
	private static final int MEADOW_TOP = 3, MEADOW_FOOT = 32;

	private SeaBed() {
	}

	/** The floor of column (x, z) under {@code depth} metres of water. */
	public static Floor at(int x, int z, int depth) {
		if (HarbourWorks.harbour(x, z)) {
			double silt = patch(x, z, 19, 0x5EB0);
			return silt > 0.36 ? Floor.MUD : silt > 0.28 ? Floor.GRAVEL : Floor.SAND;
		}
		// the ledges stand out near the shore and get rare in the deep
		double ledge = patch(x, z, 23, 0x5EB1);
		if (ledge > (depth < 8 ? 0.64 : depth < 18 ? 0.74 : 0.84)) {
			return Floor.ROCK;
		}
		if (depth >= MEADOW_TOP && depth <= MEADOW_FOOT && patch(x, z, 37, 0x5EB2) * 0.7 + patch(x, z, 11, 0x5EB3) * 0.3 > 0.47) {
			return Floor.MEADOW;
		}
		return patch(x, z, 15, 0x5EB4) > 0.82 ? Floor.GRAVEL : Floor.SAND;
	}

	/** Whether a tuft stands in column (x, z) of a meadow: four in five. */
	public static boolean tuft(int x, int z) {
		return CityHash.at(x, z, 0x5EB5) % 5 != 0;
	}

	/** A value from 0 to 1 that changes slowly, every {@code cell} blocks or so. */
	private static double patch(int x, int z, int cell, int salt) {
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		double tx = smooth((x - cx * cell) / (double) cell), tz = smooth((z - cz * cell) / (double) cell);
		return (corner(cx, cz, salt) * (1 - tx) + corner(cx + 1, cz, salt) * tx) * (1 - tz) + (corner(cx, cz + 1, salt) * (1 - tx) + corner(cx + 1, cz + 1, salt) * tx) * tz;
	}

	private static double corner(int cx, int cz, int salt) {
		return (CityHash.at(cx, cz, salt) & 0xFFFF) / 65535.0;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}
}
