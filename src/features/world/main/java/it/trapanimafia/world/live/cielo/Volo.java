package it.trapanimafia.world.live.cielo;

/**
 * A flight seen from the town: a way through some points of the sky, {x, height, z}, at one speed, between two moments of the clock. Pure, the same for everybody.
 */
public final class Volo {
	/** What flies. */
	public enum Aereo {
		/** An airliner, from or to the airport of Birgi. */
		LINEA("aereo", 37, 4.6, 4, 1),
		/** A jet of the base of Birgi: of no real kind (phase 28 [FA-37]). */
		CACCIA("caccia", 13, 9, 1, 3);

		public final String id;
		/** How long it is, in blocks, and how fast it goes, in blocks a tick. */
		public final double length, speed;
		/** How many blocks sixteen units of its model are, and how many liveries it has. */
		public final float scale;
		public final int livree;

		Aereo(String id, double length, double speed, float scale, int livree) {
			this.id = id;
			this.length = length;
			this.speed = speed;
			this.scale = scale;
			this.livree = livree;
		}
	}

	/** Where it is: the place, which way it looks, how much the nose is up and how much it leans into the turn, in degrees. */
	public record Punto(double x, double y, double z, float yaw, float climb, float bank) {
	}

	private static final int STEP = 20;
	public final Aereo kind;
	/** Which of the liveries of its kind it has. */
	public final int livrea;
	/** When it is first there, and when it is last, on the clock of the town. */
	public final double from, to;
	private final double[][] way;
	/** How far to the side and behind the first one flies, for who goes in pairs. */
	private final double aside, behind;

	public Volo(Aereo kind, double[][] points, double from, double aside, double behind) {
		this(kind, points, from, aside, behind, 0);
	}

	public Volo(Aereo kind, double[][] points, double from, double aside, double behind, int livrea) {
		this.kind = kind;
		this.livrea = livrea;
		this.from = from;
		this.aside = aside;
		this.behind = behind;
		way = smooth(points);
		to = from + (way.length - 1) * STEP / kind.speed + behind / kind.speed;
	}

	/** Samples every twenty blocks along a line without corners. */
	private static double[][] smooth(double[][] p) {
		java.util.List<double[]> out = new java.util.ArrayList<>();
		out.add(p[0]);
		double gone = 0, next = STEP;
		double[] last = p[0];
		for (int i = 0; i + 1 < p.length; i++) {
			double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
			int n = Math.max(2, (int) (distance(b, c) / 4));
			for (int k = 1; k <= n; k++) {
				double t = k / (double) n, t2 = t * t, t3 = t2 * t;
				double[] q = new double[3];
				for (int m = 0; m < 3; m++) {
					q[m] = 0.5 * (2 * b[m] + (c[m] - a[m]) * t + (2 * a[m] - 5 * b[m] + 4 * c[m] - d[m]) * t2 + (3 * b[m] - a[m] - 3 * c[m] + d[m]) * t3);
				}
				double l = distance(last, q);
				while (l > 0 && gone + l >= next) {
					double f = (next - gone) / l;
					out.add(new double[] {last[0] + (q[0] - last[0]) * f, last[1] + (q[1] - last[1]) * f, last[2] + (q[2] - last[2]) * f});
					next += STEP;
				}
				gone += l;
				last = q;
			}
		}
		return out.toArray(double[][]::new);
	}

	private static double distance(double[] a, double[] b) {
		return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
	}

	/** Where it is at a moment, or null. */
	public Punto at(double clock) {
		double way_ = (clock - from) * kind.speed - behind;
		int n = way.length;
		if (clock < from || clock > to || way_ < 0 || way_ > (n - 1) * STEP) {
			return null;
		}
		int i = (int) Math.min(n - 2, way_ / STEP);
		double f = way_ / STEP - i;
		double[] a = way[i], b = way[i + 1], before = way[Math.max(0, i - 12)], after = way[Math.min(n - 1, i + 12)];
		double dx = after[0] - before[0], dy = after[1] - before[1], dz = after[2] - before[2], flat = Math.max(1e-6, Math.hypot(dx, dz));
		// how fast it turns says how much it leans: to the right when it turns to the right
		double[] e = {a[0] - before[0], a[2] - before[2]}, g = {after[0] - a[0], after[2] - a[2]};
		double turn = Math.toDegrees(Math.atan2(e[0] * g[1] - e[1] * g[0], e[0] * g[0] + e[1] * g[1]));
		double rx = -dz / flat, rz = dx / flat;
		return new Punto(a[0] + (b[0] - a[0]) * f + rx * aside, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f + rz * aside, (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) Math.toDegrees(Math.atan2(dy, flat)), (float) Math.clamp(turn * 3, -38, 38));
	}

	/** When it is nearest to a point of the ground. */
	public double nearest(double x, double z) {
		double best = Double.MAX_VALUE;
		int at = 0;
		for (int i = 0; i < way.length; i++) {
			double d = Math.hypot(way[i][0] - x, way[i][2] - z);
			if (d < best) {
				best = d;
				at = i;
			}
		}
		return from + (at * STEP + behind) / kind.speed;
	}
}
