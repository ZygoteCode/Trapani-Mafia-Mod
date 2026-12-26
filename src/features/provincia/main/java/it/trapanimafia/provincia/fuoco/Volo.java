package it.trapanimafia.provincia.fuoco;

/**
 * A run of an aircraft over a fire (phase 20 [PV-15], phase 26 [VF-14]): it comes from where the water is, lets it go on a point and leaves by another side. The same for the
 * server, that wets the ground at the right moment, and for the screen, that draws it: a pure function of the clock.
 *
 * @param plane whether it is the amphibious plane, or else the helicopter with its bucket
 * @param militare whether the helicopter is that of the Aeronautica Militare, from Birgi, that comes for the worst of them (phase 28 [FA-34])
 * @param start the tick of the clock of the world it begins, in time from there it takes {@link #lungo}
 * @param x     where the water falls; {@code y} the ground there
 * @param fromX the way it comes from, as long as one block; {@code toX} the way it leaves
 */
public record Volo(int incendio, boolean plane, boolean militare, long start, double x, double y, double z, double fromX, double fromZ, double toX, double toZ) {
	/** How far off it begins and ends, in blocks; how fast it goes, in blocks a tick. */
	static final double FAR = 1300;

	/** Where it is: the point, the way it looks, how it banks and pitches in degrees, whether it still has its water. */
	public record Punto(double x, double y, double z, float yaw, float bank, float pitch, boolean carico) {
	}

	double speed() {
		return plane ? 3.4 : 1.9;
	}

	/** The ticks from the first moment to the drop; as many again to go. The helicopter stops over the fire for three seconds. */
	public int alLancio() {
		return (int) (FAR / speed()) + (plane ? 0 : 30);
	}

	public int lungo() {
		return 2 * alLancio();
	}

	/** Where it is at a moment, or null before and after its run. */
	public Punto at(double clock) {
		double t = clock - start;
		int drop = alLancio();
		if (t < 0 || t > 2 * drop) {
			return null;
		}
		boolean before = t < drop;
		// how far from the drop, along the way in or the way out: the helicopter slows down over it
		double left = Math.abs(t - drop), far = plane ? left * speed() : Math.max(0, left - 30) * speed() + 14 * smooth(Math.min(1, left / 30)) - 14 * (left > 30 ? 1 : smooth(left / 30));
		double dx = before ? fromX : toX, dz = before ? fromZ : toZ;
		double low = plane ? 30 : 24, high = plane ? 210 : 130, up = low + (high - low) * smooth(Math.min(1, far / 620));
		// the way it looks: towards the fire, then away; it turns while it is over it
		double inYaw = Math.toDegrees(Math.atan2(fromX, -fromZ)), outYaw = Math.toDegrees(Math.atan2(-toX, toZ)), turn = wrap(outYaw - inYaw);
		double span = plane ? 70 : 34, k = smooth(Math.clamp((t - drop + span) / (2 * span), 0, 1));
		float yaw = (float) (inYaw + turn * k), bank = (float) (Math.clamp(turn, -60, 60) * 0.55 * Math.sin(Math.PI * k));
		float pitch = plane ? (float) (far < 620 ? before ? 9 * Math.sin(Math.PI * far / 620) : -11 * Math.sin(Math.PI * far / 620) : 0) : (float) (far > 6 ? before ? 8 : 10 : 0);
		return new Punto(x + dx * far, y + up, z + dz * far, yaw, bank, pitch, before);
	}

	private static double smooth(double v) {
		double t = Math.clamp(v, 0, 1);
		return t * t * (3 - 2 * t);
	}

	static double wrap(double degrees) {
		double d = degrees % 360;
		return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
	}
}
