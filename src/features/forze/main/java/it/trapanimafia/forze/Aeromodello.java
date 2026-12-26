package it.trapanimafia.forze;

/**
 * The way of the model aeroplane that is followed from the station (phase 28 [FA-46]): over the long range and nowhere else, a wide slow turn, an eight, a quick piece up and down, and again from the beginning. The clock says where it is, the
 * same on both sides. Pure but for where the training ground is.
 */
public final class Aeromodello {
	/** Where it passes: to the right of the gate, inward, over the ground; how many blocks a tick it does there. */
	private static final double[][] PUNTI = {
			{-18, 162, 17, 0.44}, {-48, 160, 18, 0.44}, {-78, 168, 20, 0.44}, {-90, 184, 22, 0.44}, {-74, 199, 23, 0.46}, {-44, 201, 22, 0.46}, {-18, 193, 20, 0.5},
			{-10, 176, 21, 0.56}, {-28, 162, 23, 0.6}, {-52, 176, 26, 0.62}, {-76, 190, 22, 0.62}, {-91, 176, 18, 0.62}, {-76, 162, 15, 0.62}, {-52, 176, 14, 0.62}, {-28, 191, 19, 0.64}, {-9, 180, 26, 0.7},
			{-20, 163, 32, 0.82}, {-52, 157, 37, 0.92}, {-86, 164, 31, 0.98}, {-88, 184, 17, 1.0}, {-58, 192, 13, 0.98}, {-24, 188, 17, 0.92}, {-10, 171, 27, 0.9}, {-34, 157, 34, 0.9}, {-70, 162, 27, 0.94}, {-88, 180, 15, 0.96},
			{-58, 197, 15, 0.86}, {-22, 192, 19, 0.64}, {-6, 176, 19, 0.5}};
	/** Where it is at each tick of a round: {u, v, over the ground}. */
	private static double[][] via;

	private Aeromodello() {
	}

	/** A point of the curve through them, closed: {@code at} from 0 to how many they are; the k-th of its numbers. */
	private static double curva(double at, int k) {
		int n = PUNTI.length, i = (int) Math.floor(at);
		double t = at - i, a = PUNTI[Math.floorMod(i - 1, n)][k], b = PUNTI[Math.floorMod(i, n)][k], c = PUNTI[Math.floorMod(i + 1, n)][k], d = PUNTI[Math.floorMod(i + 2, n)][k];
		return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
	}

	private static synchronized double[][] via() {
		if (via == null) {
			java.util.List<double[]> out = new java.util.ArrayList<>();
			double at = 0;
			while (at < PUNTI.length) {
				out.add(new double[] {curva(at, 0), curva(at, 1), curva(at, 2)});
				double e = 1e-3, len = Math.sqrt(Math.pow(curva(at + e, 0) - curva(at, 0), 2) + Math.pow(curva(at + e, 1) - curva(at, 1), 2) + Math.pow(curva(at + e, 2) - curva(at, 2), 2)) / e;
				at += curva(at, 3) / Math.max(1, len);
			}
			via = out.toArray(double[][]::new);
		}
		return via;
	}

	/** How many ticks a round takes. */
	static int giro() {
		return via().length;
	}

	/** Where it is in the plan at a tick of the clock: {u, v, over the ground}. */
	static double[] pianta(double clock) {
		double[][] v = via();
		double t = clock - Math.floor(clock / v.length) * v.length;
		int i = (int) t;
		double[] a = v[i % v.length], b = v[(i + 1) % v.length];
		return new double[] {a[0] + (b[0] - a[0]) * (t - i), a[1] + (b[1] - a[1]) * (t - i), a[2] + (b[2] - a[2]) * (t - i)};
	}

	/**
	 * In the world.
	 *
	 * @param high how much of its height it has: less than 1 while it comes up from the grass and goes down on it
	 * @return {x, y, z, yaw, pitch, roll}: the nose up and the right wing down more than nothing, degrees
	 */
	public static double[] dove(double clock, double high) {
		double[] a = pianta(clock - 3), b = pianta(clock), c = pianta(clock + 3);
		double x = Terrequiete.x(b[0], b[1]), z = Terrequiete.z(b[0], b[1]);
		double before = Math.toDegrees(Math.atan2(-(x - Terrequiete.x(a[0], a[1])), z - Terrequiete.z(a[0], a[1]))), after = Math.toDegrees(Math.atan2(-(Terrequiete.x(c[0], c[1]) - x), Terrequiete.z(c[0], c[1]) - z));
		double turn = after - before - 360 * Math.round((after - before) / 360), flat = Math.hypot(c[0] - a[0], c[1] - a[1]);
		return new double[] {x, Terrequiete.livello() + 0.4 + b[2] * high, z, before + turn / 2, Math.toDegrees(Math.atan2((c[2] - a[2]) * high, flat)), Math.clamp(turn * 6.5, -52, 52)};
	}
}
