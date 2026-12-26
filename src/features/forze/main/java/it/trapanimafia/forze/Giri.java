package it.trapanimafia.forze;

import it.trapanimafia.world.gen.monument.CampoManovra;

/**
 * The two rounds of the training ground (phase 28 [FA-42, FA-44]): that of the ring, on the right side of it, and that over the humps, for what is driven there by the instructors. Where one is after so many blocks, on the ground and
 * looking the right way. Pure.
 */
final class Giri {
	/** How far on the outer side of the middle of the ring they go. */
	private static final double FUORI = 1.4;
	/** The way over the humps: a closed line through these points of the earth, rounded. */
	private static final double[][] DOSSI = {{-52, 66}, {-70, 68}, {-80, 78}, {-76, 92}, {-66, 100}, {-60, 110}, {-46, 112}, {-32, 110}, {-24, 100}, {-24, 84}, {-34, 74}};
	private static final int PEZZI = 24;
	private static double[][] linea;
	private static double[] lungo;

	private Giri() {
	}

	/** How long the ring is. */
	static double anello() {
		double r = CampoManovra.ANELLO_R + FUORI, a = CampoManovra.ANELLO_HU - CampoManovra.ANELLO_R, b = CampoManovra.ANELLO_HV - CampoManovra.ANELLO_R;
		return 4 * a + 4 * b + 2 * Math.PI * r;
	}

	/** A point of the ring in the columns of the plan, from the middle of its near side towards the left: {u, v, du, dv}. */
	static double[] sull_anello(double way) {
		double r = CampoManovra.ANELLO_R + FUORI, a = CampoManovra.ANELLO_HU - CampoManovra.ANELLO_R, b = CampoManovra.ANELLO_HV - CampoManovra.ANELLO_R, q = Math.PI * r / 2;
		double s = ((way % anello()) + anello()) % anello(), cu = CampoManovra.ANELLO_U, cv = CampoManovra.ANELLO_V;
		// half of the near side, then a corner and a side at a time, and the other half
		double[] sides = {a, q, 2 * b, q, 2 * a, q, 2 * b, q, a};
		int k = 0;
		while (k < sides.length - 1 && s > sides[k]) {
			s -= sides[k++];
		}
		double t = s / r;
		return switch (k) {
			case 0 -> new double[] {cu - s, cv - b - r, -1, 0};
			case 1 -> new double[] {cu - a - r * Math.sin(t), cv - b - r * Math.cos(t), -Math.cos(t), Math.sin(t)};
			case 2 -> new double[] {cu - a - r, cv - b + s, 0, 1};
			case 3 -> new double[] {cu - a - r * Math.cos(t), cv + b + r * Math.sin(t), Math.sin(t), Math.cos(t)};
			case 4 -> new double[] {cu - a + s, cv + b + r, 1, 0};
			case 5 -> new double[] {cu + a + r * Math.sin(t), cv + b + r * Math.cos(t), Math.cos(t), -Math.sin(t)};
			case 6 -> new double[] {cu + a + r, cv + b - s, 0, -1};
			case 7 -> new double[] {cu + a + r * Math.cos(t), cv - b - r * Math.sin(t), -Math.sin(t), -Math.cos(t)};
			default -> new double[] {cu + a - s, cv - b - r, -1, 0};
		};
	}

	private static double[] mondo(double[] p) {
		return new double[] {Terrequiete.x(p[0], p[1]), Terrequiete.suolo(p[0], p[1]), Terrequiete.z(p[0], p[1]), Terrequiete.yaw(p[2], p[3])};
	}

	/** Where one is on the ring after so many blocks: {x, y, z, yaw}. */
	static double[] anello(double way) {
		return mondo(sull_anello(way));
	}

	private static synchronized void traccia() {
		if (linea != null) {
			return;
		}
		int n = DOSSI.length;
		double[][] pts = new double[n * PEZZI + 1][];
		for (int k = 0; k < n; k++) {
			double[] p0 = DOSSI[(k + n - 1) % n], p1 = DOSSI[k], p2 = DOSSI[(k + 1) % n], p3 = DOSSI[(k + 2) % n];
			for (int j = 0; j < PEZZI; j++) {
				double t = j / (double) PEZZI, t2 = t * t, t3 = t2 * t;
				double[] at = new double[2];
				for (int c = 0; c < 2; c++) {
					at[c] = 0.5 * (2 * p1[c] + (p2[c] - p0[c]) * t + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * t2 + (3 * p1[c] - p0[c] - 3 * p2[c] + p3[c]) * t3);
				}
				pts[k * PEZZI + j] = at;
			}
		}
		pts[n * PEZZI] = pts[0];
		double[] far = new double[pts.length];
		for (int k = 1; k < pts.length; k++) {
			far[k] = far[k - 1] + Math.hypot(pts[k][0] - pts[k - 1][0], pts[k][1] - pts[k - 1][1]);
		}
		lungo = far;
		linea = pts;
	}

	static double dossi() {
		traccia();
		return lungo[lungo.length - 1];
	}

	/** A point of the way over the humps, in the columns of the plan: {u, v, du, dv}. */
	static double[] sui_dossi(double way) {
		double all = dossi(), s = ((way % all) + all) % all;
		int k = 1;
		while (k < lungo.length - 1 && lungo[k] < s) {
			k++;
		}
		double len = Math.max(1e-6, lungo[k] - lungo[k - 1]), t = (s - lungo[k - 1]) / len;
		double[] a = linea[k - 1], b = linea[k];
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, (b[0] - a[0]) / len, (b[1] - a[1]) / len};
	}

	static double[] dossi(double way) {
		return mondo(sui_dossi(way));
	}
}
