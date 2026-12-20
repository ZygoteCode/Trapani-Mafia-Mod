package it.trapanimafia.vehicles;

import java.util.ArrayList;
import java.util.List;

/**
 * The bike sharing of the seafront (phase 19 [UL-25]): «Bici di Mare», an invented firm (the Comune has the service in its plans, the game gives it a name
 * of its own). One unlocks a bike at a station along the cycle and footpath of the Lungomare Dante Alighieri, pays the unlock and so much a minute of the
 * game, never more than a ceiling in a day, and leaves it at a station; left elsewhere, the firm fetches it and charges the fetching. The path runs on the
 * pavement on the side of the sea, a little inside the parapet. Pure.
 */
public final class BiciNoleggio {
	public static final String NAME = "Bici di Mare";
	/** The unlock, each minute of the game, the most in a day, the fetching of a bike left away from the stations (cents). Figures of the game. */
	public static final long UNLOCK = 50, PER_MINUTE = 5, DAY_CAP = 800, OUTSIDE = 500;
	/** How near a station one leaves the bike (blocks); how many bikes a station has. */
	public static final double RETURN = 4.5;
	public static final int BIKES = 3;
	/** Where the stations stand along the path, as parts of its length. */
	static final double[] STATIONS = {0.06, 0.34, 0.62, 0.9};
	/** How far inside the wall of the promenade the path runs (blocks): the middle of the pavement of red tiles. */
	static final double INSIDE = 1.6;

	private BiciNoleggio() {
	}

	/** The minutes of the game in some ticks, a started minute counted whole (a thousand ticks an hour). */
	public static long minutes(long ticks) {
		return Math.max(0, (ticks * 60 + 999) / 1000);
	}

	/** What a ride costs: the unlock and the minutes, no more than what is left of the ceiling of the day, and the fetching when left away from a station. */
	public static long cost(long minutes, boolean outside, long spentToday) {
		long ride = UNLOCK + minutes * PER_MINUTE;
		return Math.min(ride, Math.max(0, DAY_CAP - spentToday)) + (outside ? OUTSIDE : 0);
	}

	/** The index of the nearest station, or -1 when there is none. */
	public static int nearest(List<double[]> stations, double x, double z) {
		int best = -1;
		double d = Double.MAX_VALUE;
		for (int k = 0; k < stations.size(); k++) {
			double e = Math.hypot(stations.get(k)[0] - x, stations.get(k)[1] - z);
			if (e < d) {
				d = e;
				best = k;
			}
		}
		return best;
	}

	/** Whether a bike left at a point is at a station. */
	public static boolean atStation(List<double[]> stations, double x, double z) {
		int k = nearest(stations, x, z);
		return k >= 0 && Math.hypot(stations.get(k)[0] - x, stations.get(k)[1] - z) <= RETURN;
	}

	/**
	 * The path along a wall of the promenade: its points (blocks), moved {@link #INSIDE} away from the sea. {@code xs, zs} are the points of the wall in
	 * blocks, {@code side} where the sea is (1 on the left normal (-dz, dx) of the line, -1 on the other), as the promenade says.
	 */
	public static List<double[]> path(double[] xs, double[] zs, int side) {
		List<double[]> out = new ArrayList<>();
		int n = xs.length;
		for (int i = 0; i < n; i++) {
			double dx, dz;
			if (i == 0) {
				dx = xs[1] - xs[0];
				dz = zs[1] - zs[0];
			} else if (i == n - 1) {
				dx = xs[n - 1] - xs[n - 2];
				dz = zs[n - 1] - zs[n - 2];
			} else {
				dx = xs[i + 1] - xs[i - 1];
				dz = zs[i + 1] - zs[i - 1];
			}
			double len = Math.hypot(dx, dz);
			if (len < 1e-9) {
				continue;
			}
			// the left normal is (-dz, dx); the sea is on side * normal, the street on the other
			double nx = -dz / len, nz = dx / len;
			out.add(new double[] {xs[i] - side * nx * INSIDE, zs[i] - side * nz * INSIDE});
		}
		return out;
	}

	/** The length of a path. */
	public static double length(List<double[]> path) {
		double l = 0;
		for (int i = 1; i < path.size(); i++) {
			l += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
		}
		return l;
	}

	/** The point at a distance along a path, with the heading there: {x, z, dx, dz}; the ends beyond it. */
	public static double[] at(List<double[]> path, double s) {
		double left = Math.max(0, s);
		for (int i = 1; i < path.size(); i++) {
			double[] a = path.get(i - 1), b = path.get(i);
			double seg = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (left <= seg || i == path.size() - 1) {
				double t = seg < 1e-9 ? 0 : Math.min(1, left / seg);
				return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, seg < 1e-9 ? 0 : (b[0] - a[0]) / seg, seg < 1e-9 ? 1 : (b[1] - a[1]) / seg};
			}
			left -= seg;
		}
		double[] only = path.getFirst();
		return new double[] {only[0], only[1], 0, 1};
	}

	/** Where the stations stand along a path: at {@link #STATIONS} of its length, with the heading of the path there. */
	public static List<double[]> stations(List<double[]> path) {
		List<double[]> out = new ArrayList<>();
		double total = length(path);
		for (double f : STATIONS) {
			out.add(at(path, total * f));
		}
		return out;
	}
}
