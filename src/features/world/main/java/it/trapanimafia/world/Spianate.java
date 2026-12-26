package it.trapanimafia.world;

/**
 * Yards that were levelled when they were built, and the houses that stand on them: the terrain of the province has a metre more here and a metre less there, a yard where trucks turn has not. One level for the generator and for whoever
 * asks where the ground is. Pure.
 */
public final class Spianate {
	/** The headquarters of the fire brigade in contrada Milo (phase 26 [VF-1]): its garage and its yard, up to the service road; its building and its training tower, by their references in OSM. */
	public static final long CASERMA_MILO = -21815853L, TORRE_MILO = 1573147041L;
	private static final int MILO = 99;
	/** {x0, z0, x1, z1, the ground block}. */
	private static final int[][] YARDS = {{5695, 806, 5741, 872, MILO}, {5689, 842, 5694, 868, MILO}, {3169, -1061, 3202, -1027, it.trapanimafia.world.gen.monument.PiantaPronto.QUOTA}, {3206, -1078, 3216, -1018, 94}};

	private Spianate() {
	}

	/** The ground block of a levelled yard at a column, or {@link Integer#MIN_VALUE}. */
	public static int y(int x, int z) {
		for (int[] r : YARDS) {
			if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) {
				return r[4];
			}
		}
		return Integer.MIN_VALUE;
	}

	/** The ground block a house stands on, whatever there is before its door, or {@link Integer#MIN_VALUE}. */
	static int casa(long osmRef) {
		return osmRef == CASERMA_MILO || osmRef == TORRE_MILO ? MILO : osmRef == it.trapanimafia.world.gen.monument.PiantaPronto.OSM ? it.trapanimafia.world.gen.monument.PiantaPronto.QUOTA : Integer.MIN_VALUE;
	}
}
