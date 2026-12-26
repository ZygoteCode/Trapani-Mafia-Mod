package it.trapanimafia.world.live.mare;

import java.util.ArrayList;
import java.util.List;

/**
 * A way over the water, between the open sea and a place before a berth: through some points, without corners, slow in the harbour and slower still near the quay. Pure:
 * where a ship is depends only on how long it has been under way, so the server and every client see it in the same place without telling each other.
 */
public final class Rotta {
	/** Where somebody is on a way: the place, which way the bow looks (the yaw of the game), how fast it goes in blocks a tick. */
	public record Punto(double x, double z, float yaw, double speed) {
	}

	/** Blocks from one sample to the next. */
	private static final double STEP = 2;
	/** How far from the berth the ship goes as fast as at sea, and from where on it slows down. */
	private static final double OPEN = 1900, NEAR = 1300, LAST = 90;
	private final double[] x, z, yaw, time;
	private final double speed;

	/**
	 * @param points where it passes, {x, z}, in the order it goes
	 * @param in     whether it comes into the harbour, and ends at the berth; or else it begins there
	 * @param first  which way the bow looks at the berth, in degrees
	 */
	public Rotta(double[][] points, Nave ship, boolean in, float first) {
		this(points, ship, in, first, false);
	}

	/** @param both whether it stops at the other end too, as a boat does that goes out to somebody and comes back */
	public Rotta(double[][] points, Nave ship, boolean in, float first, boolean both) {
		List<double[]> line = smooth(points);
		int n = line.size();
		x = new double[n];
		z = new double[n];
		yaw = new double[n];
		time = new double[n];
		for (int i = 0; i < n; i++) {
			x[i] = line.get(i)[0];
			z[i] = line.get(i)[1];
		}
		// a ship turns slowly: its bow looks where the way goes over some of its length
		int about = (int) Math.max(8, ship.length / STEP / 3); // a short hydrofoil turns over a longer stretch than its length
		double before = 0;
		for (int i = 0; i < n; i++) {
			int a = Math.max(0, i - about), b = Math.min(n - 1, i + about);
			double to = Math.toDegrees(Math.atan2(-(x[b] - x[a]), z[b] - z[a]));
			yaw[i] = i == 0 ? to : before + wrap(to - before);
			before = yaw[i];
		}
		// at the berth it lies along the quay
		int turn = Math.min(n - 1, 2 * about);
		for (int k = 0; k <= turn; k++) {
			int i = in ? n - 1 - k : k;
			double f = 1 - k / (double) turn, s = f * f * (3 - 2 * f);
			yaw[i] += wrap(first - yaw[i]) * s;
		}
		double total = STEP * (n - 1);
		speed = ship.cruise;
		for (int i = 1; i < n; i++) {
			double done = STEP * (i - 0.5), left = in ? total - done : done;
			time[i] = time[i - 1] + STEP / (both ? Math.min(pace(ship, left), Math.max(0.12, ship.cruise * Math.min(1, (total - left) / 70))) : pace(ship, left));
		}
	}

	private static double wrap(double degrees) {
		double d = (degrees + 180) % 360;
		return d < 0 ? d + 180 : d - 180;
	}

	/** How fast it goes so far from its berth: a hydrofoil, short and quick, runs as soon as it is out of the basin. */
	static double pace(Nave ship, double left) {
		boolean small = ship == Nave.ALISCAFO, boat = ship == Nave.PESCHERECCIO;
		if (ship == Nave.MOTOVEDETTA) { // out of the harbour as fast as it can
			return left < 24 ? Math.max(0.08, ship.harbour * Math.sqrt(left / 24)) : ship.harbour + (ship.cruise - ship.harbour) * Math.clamp((left - 50) / 160, 0, 1);
		}
		double open = small ? 520 : OPEN, near = small ? 240 : NEAR, last = small ? 45 : boat ? 36 : LAST;
		double f = Math.clamp((left - near) / (open - near), 0, 1), far = ship.harbour + (ship.cruise - ship.harbour) * f * f * (3 - 2 * f);
		return left < last ? Math.max(0.03, ship.harbour * Math.sqrt(left / last)) : far;
	}

	/** A line without corners through some points, a sample every two blocks. */
	private static List<double[]> smooth(double[][] p) {
		List<double[]> fine = new ArrayList<>();
		for (int i = 0; i + 1 < p.length; i++) {
			double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
			double long_ = Math.hypot(c[0] - b[0], c[1] - b[1]);
			// the tangents as long as the stretch, so that a long one beside a short one does not bulge
			double ta = long_ / Math.max(1, Math.hypot(c[0] - a[0], c[1] - a[1])), tb = long_ / Math.max(1, Math.hypot(d[0] - b[0], d[1] - b[1]));
			int n = Math.max(2, (int) (long_ / 0.5));
			for (int k = 0; k < n; k++) {
				double t = k / (double) n, t2 = t * t, t3 = t2 * t;
				double h0 = 2 * t3 - 3 * t2 + 1, h1 = t3 - 2 * t2 + t, h2 = -2 * t3 + 3 * t2, h3 = t3 - t2;
				fine.add(new double[] {h0 * b[0] + h1 * ta * (c[0] - a[0]) + h2 * c[0] + h3 * tb * (d[0] - b[0]), h0 * b[1] + h1 * ta * (c[1] - a[1]) + h2 * c[1] + h3 * tb * (d[1] - b[1])});
			}
		}
		fine.add(p[p.length - 1]);
		List<double[]> out = new ArrayList<>();
		out.add(fine.getFirst());
		double gone = 0, next = STEP;
		for (int i = 1; i < fine.size(); i++) {
			double[] a = fine.get(i - 1), b = fine.get(i);
			double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
			while (d > 0 && gone + d >= next) {
				double t = (next - gone) / d;
				out.add(new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
				next += STEP;
			}
			gone += d;
		}
		return out;
	}

	/** How long it takes, in ticks. */
	public double duration() {
		return time[time.length - 1];
	}

	public double length() {
		return STEP * (time.length - 1);
	}

	/** Where one is so many ticks after one has left. */
	public Punto at(double ticks) {
		int low = 0, high = time.length - 2;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (time[mid] <= ticks) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		double leg = time[low + 1] - time[low], f = Math.clamp((ticks - time[low]) / leg, 0, 1);
		return new Punto(x[low] + (x[low + 1] - x[low]) * f, z[low] + (z[low + 1] - z[low]) * f, (float) (yaw[low] + (yaw[low + 1] - yaw[low]) * f), Math.min(speed, STEP / leg));
	}
}
