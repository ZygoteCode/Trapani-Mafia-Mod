package it.trapanimafia.world.route;

/**
 * The stretch of street nobody drives on today, because of the road works (NC-19; live/RoadWorks says which and when). Who looks for
 * a way to drive leaves it out ({@link RouteFinder#drive}, {@link StreetGraph#driving}); the traffic turns off before it. One at a
 * time, the same on the server and on the client.
 */
public final class Closures {
	/**
	 * A stretch of a street.
	 *
	 * @param road index of the street in the dataset
	 * @param from its first point, and {@code to} its last, among those of the street
	 */
	public record Stretch(int road, int from, int to) {
		/** Whether the leg between two neighbouring points of a street is part of it. */
		public boolean leg(int road, int a, int b) {
			return road == this.road && Math.min(a, b) >= from && Math.max(a, b) <= to;
		}
	}

	private static volatile Stretch shut;
	private static volatile int version;

	private Closures() {
	}

	/** Closes a stretch, or with null opens it again. */
	public static void shut(Stretch stretch) {
		if (stretch == null ? shut != null : !stretch.equals(shut)) {
			shut = stretch;
			version++;
		}
	}

	/** What is closed now, or null. */
	public static Stretch now() {
		return shut;
	}

	public static boolean leg(int road, int a, int b) {
		Stretch s = shut;
		return s != null && s.leg(road, a, b) || !passing.isEmpty() && passing.contains(key(road, Math.min(a, b)));
	}

	/** The legs where a procession is going by now: the traffic waits or turns off, the navigator does not know. */
	private static volatile java.util.Set<Long> passing = java.util.Set.of();

	/** The number of a leg of a street, by its first point. */
	public static long key(int road, int point) {
		return (long) road << 20 | point;
	}

	/** Says where a procession is going by. Server side. */
	public static void passing(java.util.Set<Long> legs) {
		passing = java.util.Set.copyOf(legs);
	}

	/** A number that changes when a street is closed or opened: who keeps a way worked out before looks for it again. */
	public static int version() {
		return version;
	}
}
