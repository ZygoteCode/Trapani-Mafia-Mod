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

	/** What each of those who go by shuts: a procession, a ceremony, a band (phase 28). */
	private static final java.util.Map<String, java.util.Set<Long>> PASSANO = new java.util.HashMap<>();

	/** Says where a procession is going by. Server side. */
	public static void passing(java.util.Set<Long> legs) {
		passing("processioni", legs);
	}

	/** The same for whoever else goes by: each says its own legs, and none to open them again. */
	public static synchronized void passing(String who, java.util.Set<Long> legs) {
		if (legs.isEmpty() ? PASSANO.remove(who) != null : !legs.equals(PASSANO.put(who, java.util.Set.copyOf(legs)))) {
			java.util.Set<Long> all = new java.util.HashSet<>();
			PASSANO.values().forEach(all::addAll);
			passing = java.util.Set.copyOf(all);
		}
	}

	/** The legs of the streets that come nearer than so many blocks to a place. */
	public static java.util.Set<Long> intorno(it.trapanimafia.world.CityRepository.Loaded city, double x, double z, double reach) {
		java.util.Set<Long> legs = new java.util.HashSet<>();
		for (int ri : city.index().roads((int) (x - reach), (int) (z - reach), (int) (x + reach), (int) (z + reach))) {
			it.trapanimafia.world.city.Polyline2 l = city.data().roads().get(ri).line();
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, dx = l.x(i) / 10.0 - ax, dz = l.z(i) / 10.0 - az, len = dx * dx + dz * dz, t = len == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len, 0, 1);
				if (Math.hypot(ax + dx * t - x, az + dz * t - z) < reach) {
					legs.add(key(ri, i - 1));
				}
			}
		}
		return legs;
	}

	/** A number that changes when a street is closed or opened: who keeps a way worked out before looks for it again. */
	public static int version() {
		return version;
	}
}
