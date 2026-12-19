package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.TreeKind;

import java.util.ArrayList;
import java.util.List;

/**
 * The plants of the squares and of the gardens of Trapani that OpenStreetMap does not have and that one sees in the photographs of
 * Wikimedia Commons, one by one: the date palms of Viale Regina Elena, the Washingtonias that give the Casina delle Palme its name, the
 * magnolias round the fountain of Piazza Lucatelli, the palm in its round bed before the station, the dwarf palms under the Bastione
 * dell'Impossibile; and the wood of the hundred children at Fontanelle Sud. Where a photograph shows none, none is added. The trees OSM has stay where it has them. Pure, unit-tested in
 * {@code GiardiniTest}.
 */
public final class Giardini {
	/**
	 * A plant at (x, z).
	 *
	 * @param metres how tall it is
	 * @param bed    how far from it goes the bed of earth cut for it in the paving, in blocks; less than 0 for none, where it stands in a
	 *               lawn or in a bed of the map
	 * @param round  whether that bed is round and not square
	 */
	public record Pianta(int x, int z, TreeKind kind, int metres, int bed, boolean round) {
		Pianta(int x, int z, TreeKind kind, int metres) {
			this(x, z, kind, metres, -1, false);
		}
	}

	private static final List<Pianta> SEEN = List.of(
			// Viale Regina Elena: tall thin date palms towards the sea, a stout one, a Washingtonia behind the bust, clipped round shrubs
			new Pianta(-437, 378, TreeKind.PHOENIX_DACTYLIFERA, 13), new Pianta(-440, 374, TreeKind.PHOENIX_DACTYLIFERA, 11), new Pianta(-448, 372, TreeKind.PHOENIX_DACTYLIFERA, 14),
			new Pianta(-446, 362, TreeKind.PHOENIX_CANARIENSIS, 6), new Pianta(-437, 361, TreeKind.WASHINGTONIA, 13), new Pianta(-418, 371, TreeKind.OLEANDRO, 3),
			new Pianta(-417, 381, TreeKind.OLEANDRO, 3), new Pianta(-422, 382, TreeKind.WASHINGTONIA, 11),
			// the Casina delle Palme
			new Pianta(-390, 375, TreeKind.WASHINGTONIA, 10), new Pianta(-378, 369, TreeKind.WASHINGTONIA, 12), new Pianta(-371, 378, TreeKind.WASHINGTONIA, 11),
			new Pianta(-386, 386, TreeKind.WASHINGTONIA, 9),
			// Piazza Lucatelli: magnolias in beds of earth on both sides of the fountain, young fan palms before the stairs of the palace
			new Pianta(-393, 306, TreeKind.LATIFOGLIA, 11, 2, false), new Pianta(-393, 319, TreeKind.LATIFOGLIA, 11, 2, false), new Pianta(-403, 304, TreeKind.LATIFOGLIA, 9, 1, false),
			new Pianta(-404, 309, TreeKind.WASHINGTONIA, 5, 0, false), new Pianta(-404, 317, TreeKind.WASHINGTONIA, 5, 0, false),
			// and the row of tall ones along Via Turretta
			new Pianta(-407, 323, TreeKind.WASHINGTONIA, 11, 0, false), new Pianta(-402, 323, TreeKind.WASHINGTONIA, 10, 0, false), new Pianta(-397, 323, TreeKind.WASHINGTONIA, 11, 0, false),
			// Piazza Umberto I: the palm in its round lawn, a young ficus in its square bed
			new Pianta(432, 84, TreeKind.PHOENIX_DACTYLIFERA, 11, 2, true), new Pianta(431, 97, TreeKind.FICUS_TONDO, 5, 1, false),
			// under the Bastione dell'Impossibile
			new Pianta(331, 384, TreeKind.PALMA_NANA, 1), new Pianta(333, 386, TreeKind.PALMA_NANA, 1), new Pianta(330, 387, TreeKind.PALMA_NANA, 1));

	/** The wood of Fontanelle Sud, beside the church: a hundred young holm oaks and cork oaks, one for each child of the parish (docs/studi/TRAPANI.md, section 2). */
	public static final int WOOD_X = 2999, WOOD_Z = 790, WOOD = 100;
	private static final List<Pianta> PLANTS = withTheWood();

	private Giardini() {
	}

	private static List<Pianta> withTheWood() {
		List<Pianta> all = new ArrayList<>(SEEN);
		for (int k = 0; k < WOOD; k++) {
			// planted by many hands: not quite in rows
			int x = WOOD_X + (int) (4.6 * (k % 10)) + CityHash.at(k, 3, 11) % 2, z = WOOD_Z + (int) (3.9 * (k / 10)) + CityHash.at(k, 5, 12) % 2;
			all.add(new Pianta(x, z, CityHash.at(k, 7, 13) % 4 == 0 ? TreeKind.OLIVO : TreeKind.LATIFOGLIA, 3 + CityHash.at(k, 9, 14) % 2, 0, false));
		}
		return List.copyOf(all);
	}

	public static List<Pianta> all() {
		return PLANTS;
	}

	/** The plants whose crown or whose bed may reach the rectangle. */
	public static List<Pianta> near(int x0, int z0, int x1, int z1, int reach) {
		List<Pianta> near = new ArrayList<>(0);
		for (Pianta p : PLANTS) {
			if (p.x >= x0 - reach && p.x <= x1 + reach && p.z >= z0 - reach && p.z <= z1 + reach) {
				near.add(p);
			}
		}
		return near;
	}

	/** Whether a column is in the bed cut in the paving for one of these plants. */
	public static boolean bed(List<Pianta> near, int x, int z) {
		for (Pianta p : near) {
			int dx = Math.abs(x - p.x), dz = Math.abs(z - p.z);
			if (Math.max(dx, dz) <= p.bed && !(p.round && p.bed > 0 && dx + dz > p.bed + 1)) {
				return true;
			}
		}
		return false;
	}
}
