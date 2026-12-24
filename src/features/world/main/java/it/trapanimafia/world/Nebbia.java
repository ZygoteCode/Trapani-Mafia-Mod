package it.trapanimafia.world;

/**
 * The morning fog of Erice (TF-23): the cloud that sits on the top of the mountain at dawn, two mornings in three, and
 * lifts by half past nine; whenever it rains on the mountain the cloud is there too. How often it comes is a guess, to
 * be checked with who lives there (docs/studi/TRAPANI_FEDELTA_VISIVA.md, open questions).
 * <p>
 * A pure rule of place and time; the client turns it into the distance one sees ({@code client.Atmosphere}).
 */
public final class Nebbia {
	/** The middle of the summit, in blocks, and how far round it the cloud reaches. */
	private static final double X = 6560, Z = -2090, REACH = 1500;
	/** The heights between which one walks into the cloud, in metres over the sea. */
	private static final double FOOT = 560, HEART = 680;
	/** Ticks of the day of the game, which starts at six in the morning: it gathers, it is thick, it lifts. */
	private static final double GATHERS = 21500, THICK = 23200, LIFTS = 25600, GONE = 27500, DAY = 24000;
	private static final double RAIN = 0.8;

	private Nebbia() {
	}

	/**
	 * How thick the fog is, from 0 to 1.
	 *
	 * @param y     the height of the eyes, in blocks of the world
	 * @param clock the time of the world, in ticks since the first morning
	 * @param rain  how hard it rains, from 0 to 1
	 */
	public static double density(double x, double y, double z, double clock, double rain) {
		double up = smooth((y - it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y - FOOT) / (HEART - FOOT));
		double near = smooth((REACH - Math.hypot(x - X, z - Z)) / 400);
		return up * near == 0 ? 0 : up * near * Math.max(morning(clock), RAIN * Math.clamp(rain, 0, 1));
	}

	/** How thick the fog of the morning is at a time of the world, on top of the mountain. */
	static double morning(double clock) {
		// the night before belongs to the morning it ends in
		double day = Math.floor((clock - GATHERS) / DAY), t = clock - day * DAY;
		int chance = Math.floorMod((int) ((long) day * 0x9E3779B1L >>> 7), 6);
		double thick = chance < 2 ? 0 : chance < 4 ? 0.75 : 1; // clear two mornings in six, light two, thick two
		return thick * Math.min(smooth((t - GATHERS) / (THICK - GATHERS)), smooth((GONE - t) / (GONE - LIFTS)));
	}

	/** How far one sees in the smoke of a room, in blocks, by how thick it is, 0 to 1 (phase 26 [VF-20]): from one wall to the other, down to one's own hand. */
	public static double nelFumo(double thick) {
		return 18 * Math.pow(1.7 / 18, Math.clamp(thick, 0, 1));
	}

	private static double smooth(double t) {
		double k = Math.clamp(t, 0, 1);
		return k * k * (3 - 2 * k);
	}
}
