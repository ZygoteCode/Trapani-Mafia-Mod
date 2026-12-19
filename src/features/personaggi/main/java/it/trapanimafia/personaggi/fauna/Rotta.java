package it.trapanimafia.personaggi.fauna;

/**
 * The way of a flock in the air: a run against the wind, up, a wide turn over the basins and down where it goes. A smooth curve walked
 * at the speed of a flamingo, slower when it leaves the water and when it comes back to it. Pure geometry.
 */
public final class Rotta {
	/** Blocks a tick: a little more than twelve metres a second. */
	public static final double SPEED = 0.62;
	private static final double START = 0.25, END = 0.3;
	private static final int RISE = 45, FALL = 40, PIECES = 24;

	private final double[][] points;
	/** The length of the curve up to every piece of it. */
	private final double[] upTo;
	private final double ticks;

	/**
	 * @param side   which way it turns, 1 or -1
	 * @param height how high it goes over the water, in blocks
	 */
	public Rotta(double x0, double y0, double z0, double x1, double y1, double z1, int side, double height) {
		double dx = x1 - x0, dz = z1 - z0, far = Math.hypot(dx, dz);
		if (far < 1) {
			dx = 1;
			dz = 0;
			far = 1;
		} else {
			dx /= far;
			dz /= far;
		}
		double px = -dz * side, pz = dx * side, top = Math.max(y0, y1) + height;
		points = new double[][] {
				{x0 - dx * 4, y0, z0 - dz * 4}, {x0, y0, z0}, {x0 + dx * 9 + px * 2, y0 + 2.2, z0 + dz * 9 + pz * 2}, {x0 + dx * 24 + px * 14, y0 + height * 0.62, z0 + dz * 24 + pz * 14},
				{(x0 + x1) / 2 + px * 40, top, (z0 + z1) / 2 + pz * 40}, {x1 + dx * 22 + px * 26, y1 + height * 0.78, z1 + dz * 22 + pz * 26}, {x1 + dx * 20 + px * 4, y1 + 3.6, z1 + dz * 20 + pz * 4},
				{x1, y1, z1}, {x1 - dx * 6, y1, z1 - dz * 6}};
		upTo = new double[(points.length - 3) * PIECES + 1];
		double[] last = curve(0);
		for (int k = 1; k < upTo.length; k++) {
			double[] now = curve(k / (double) PIECES);
			upTo[k] = upTo[k - 1] + Math.sqrt((now[0] - last[0]) * (now[0] - last[0]) + (now[1] - last[1]) * (now[1] - last[1]) + (now[2] - last[2]) * (now[2] - last[2]));
			last = now;
		}
		ticks = length() / SPEED + RISE * (1 - START) / 2 + FALL * (1 - END) / 2;
	}

	public double length() {
		return upTo[upTo.length - 1];
	}

	/** How long the flight lasts. */
	public double ticks() {
		return ticks;
	}

	/** The point of the curve at {@code u}, one for each stretch between two of its points. */
	private double[] curve(double u) {
		int i = Math.min(points.length - 4, (int) u);
		double t = u - i, t2 = t * t, t3 = t2 * t;
		double[] out = new double[3];
		for (int c = 0; c < 3; c++) {
			double a = points[i][c], b = points[i + 1][c], d = points[i + 2][c], e = points[i + 3][c];
			out[c] = 0.5 * (2 * b + (d - a) * t + (2 * a - 5 * b + 4 * d - e) * t2 + (3 * b - a - 3 * d + e) * t3);
		}
		return out;
	}

	/** How far along the curve one is at a tick. */
	private double run(double t) {
		if (t <= RISE) {
			return SPEED * (START * t + (1 - START) * t * t / (2 * RISE));
		}
		double rest = ticks - t;
		if (rest <= FALL) {
			return length() - SPEED * (END * rest + (1 - END) * rest * rest / (2 * FALL));
		}
		return SPEED * (RISE * (1 + START) / 2 + t - RISE);
	}

	/** Where one is at a tick of the flight: {x, y, z}; before it begins at its start, after it at its end. */
	public double[] at(double t) {
		double s = t <= 0 ? 0 : t >= ticks ? length() : Math.clamp(run(t), 0, length());
		int lo = 0, hi = upTo.length - 1;
		while (hi - lo > 1) {
			int mid = (lo + hi) >>> 1;
			if (upTo[mid] <= s) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		double piece = upTo[hi] - upTo[lo];
		return curve((lo + (piece < 1e-9 ? 0 : (s - upTo[lo]) / piece)) / PIECES);
	}
}
