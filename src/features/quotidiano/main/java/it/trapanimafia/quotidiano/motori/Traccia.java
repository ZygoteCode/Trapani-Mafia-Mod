package it.trapanimafia.quotidiano.motori;

import java.util.ArrayList;
import java.util.List;

/** A way made of points, for who walks it or drives along it: where one is after so many blocks, and which way one looks. Pure. */
public final class Traccia {
	private final double[] x, z, lungo;

	/** @param points {x, z}; two that are in the same place count for one */
	public Traccia(List<double[]> points) {
		List<double[]> p = new ArrayList<>();
		for (double[] q : points) {
			if (p.isEmpty() || Math.hypot(q[0] - p.getLast()[0], q[1] - p.getLast()[1]) > 1e-4) {
				p.add(q);
			}
		}
		if (p.isEmpty()) {
			throw new IllegalArgumentException("a way without points");
		}
		x = new double[p.size()];
		z = new double[p.size()];
		lungo = new double[p.size()];
		for (int k = 0; k < x.length; k++) {
			x[k] = p.get(k)[0];
			z[k] = p.get(k)[1];
			lungo[k] = k == 0 ? 0 : lungo[k - 1] + Math.hypot(x[k] - x[k - 1], z[k] - z[k - 1]);
		}
	}

	public double lunga() {
		return lungo[lungo.length - 1];
	}

	/** Where one is after so many blocks, and which way one looks: {x, z, yaw}. */
	public double[] a(double s) {
		if (x.length == 1) {
			return new double[] {x[0], z[0], 0};
		}
		int k = 1;
		while (k < x.length - 1 && lungo[k] < s) {
			k++;
		}
		double t = Math.clamp((s - lungo[k - 1]) / (lungo[k] - lungo[k - 1]), 0, 1);
		return new double[] {x[k - 1] + (x[k] - x[k - 1]) * t, z[k - 1] + (z[k] - z[k - 1]) * t, Math.toDegrees(Math.atan2(-(x[k] - x[k - 1]), z[k] - z[k - 1]))};
	}

	/** The points of a bend that leaves a place in one direction and comes to another in another: directions of length one. */
	public static List<double[]> curva(double[] from, double[] leaves, double[] to, double[] comes) {
		double pull = Math.hypot(to[0] - from[0], to[1] - from[1]) * 0.42;
		double bx = from[0] + leaves[0] * pull, bz = from[1] + leaves[1] * pull, cx = to[0] - comes[0] * pull, cz = to[1] - comes[1] * pull;
		List<double[]> out = new ArrayList<>();
		for (int k = 0; k <= 16; k++) {
			double t = k / 16.0, u = 1 - t, a = u * u * u, b = 3 * u * u * t, c = 3 * u * t * t, d = t * t * t;
			out.add(new double[] {a * from[0] + b * bx + c * cx + d * to[0], a * from[1] + b * bz + c * cz + d * to[1]});
		}
		return out;
	}
}
