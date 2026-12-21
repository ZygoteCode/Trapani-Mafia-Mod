package it.trapanimafia.world.gen;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;

/**
 * How closely a place of the province is built on (phase 20 [PV-2]): the share of the ground under the houses in the eighty metres round it. A town has pavements and kerbs
 * along its streets, a row of houses of a contrada has its lamps, the country has neither. Worked out once for a dataset.
 */
public final class Abitato {
	/** From here on it is a town, with pavements; from here on people live along the street, and there are lamps. */
	private static final double TOWN = 0.17, HAMLET = 0.045;
	private static final int CELL = 16, ROUND = 2;

	private static final Derivato<Abitato> KEPT = new Derivato<>((data, index) -> new Abitato(data));

	private final int minX, minZ, cols, rows;
	private final float[] share;

	public static Abitato of(CityData data) {
		return KEPT.of(data);
	}

	private Abitato(CityData data) {
		minX = data.regionMinX();
		minZ = data.regionMinZ();
		cols = (data.regionMaxX() - minX) / CELL + 1;
		rows = (data.regionMaxZ() - minZ) / CELL + 1;
		float[] built = new float[cols * rows];
		for (Building b : data.buildings()) {
			if (b.kind() == it.trapanimafia.world.city.CityEnums.BuildingKind.GREENHOUSE || b.kind() == it.trapanimafia.world.city.CityEnums.BuildingKind.RUINS) {
				continue; // nobody lives there
			}
			int c0 = col(b.shape().minX / 10), c1 = col(b.shape().maxX / 10), r0 = row(b.shape().minZ / 10), r1 = row(b.shape().maxZ / 10);
			float each = (float) (b.shape().areaSquareMetres() / ((c1 - c0 + 1) * (r1 - r0 + 1)));
			for (int r = r0; r <= r1; r++) {
				for (int c = c0; c <= c1; c++) {
					built[r * cols + c] += each;
				}
			}
		}
		share = new float[cols * rows];
		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				float sum = 0;
				int n = 0;
				for (int dr = -ROUND; dr <= ROUND; dr++) {
					for (int dc = -ROUND; dc <= ROUND; dc++) {
						if (r + dr >= 0 && c + dc >= 0 && r + dr < rows && c + dc < cols) {
							sum += built[(r + dr) * cols + c + dc];
							n++;
						}
					}
				}
				share[r * cols + c] = sum / (n * CELL * CELL);
			}
		}
	}

	private int col(int x) {
		return Math.clamp((x - minX) / CELL, 0, cols - 1);
	}

	private int row(int z) {
		return Math.clamp((z - minZ) / CELL, 0, rows - 1);
	}

	/** The share of the ground that is built on round a block, from 0 to 1. */
	public double at(int x, int z) {
		return share[row(z) * cols + col(x)];
	}

	public boolean town(int x, int z) {
		return at(x, z) >= TOWN;
	}

	public boolean hamlet(int x, int z) {
		return at(x, z) >= HAMLET;
	}
}
