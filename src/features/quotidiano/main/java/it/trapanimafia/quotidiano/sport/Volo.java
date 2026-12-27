package it.trapanimafia.quotidiano.sport;

/**
 * A ball in the air (phase 32 [NC3-102]): where it left, how fast, when; and three questions, where it is at a tick, when it comes down to a height, when it is over a line. The server says these eight numbers and every screen draws the
 * same curve by itself [NC3-344]. Blocks and ticks; {@code y} is the middle of the ball. Pure.
 *
 * @param da the tick at which it left
 */
public record Volo(double x, double y, double z, double vx, double vy, double vz, double g, long da) {
	/** What the earth takes from the speed at each tick: a little less than the real one, so that one has the time to get there. */
	public static final double G = 0.0165;

	public double[] a(double tick) {
		double t = Math.max(0, tick - da);
		return new double[] {x + vx * t, y + vy * t - g * t * t / 2, z + vz * t};
	}

	/** The speed at a tick. */
	public double[] velocita(double tick) {
		return new double[] {vx, vy - g * Math.max(0, tick - da), vz};
	}

	/** At which tick it comes down to a height; a number below nought when it never does. */
	public double scende(double height) {
		double d = vy * vy - 2 * g * (height - y);
		return d < 0 ? -1 : da + (vy + Math.sqrt(d)) / g;
	}

	/** How high it goes. */
	public double cima() {
		return vy <= 0 ? y : y + vy * vy / (2 * g);
	}

	/** At which tick it is over the line {@code x = at}; below nought when it goes the other way or not at all. */
	public double passaX(double at) {
		double t = Math.abs(vx) < 1e-9 ? -1 : (at - x) / vx;
		return t < 0 ? -1 : da + t;
	}

	/** To a point, passing so high over the higher of the two. */
	public static Volo arco(double x, double y, double z, double tx, double ty, double tz, double over, double g, long now) {
		double top = Math.max(y, ty) + Math.max(0.05, over), up = Math.sqrt(2 * g * (top - y)), t = up / g + Math.sqrt(2 * (top - ty) / g);
		return new Volo(x, y, z, (tx - x) / t, up, (tz - z) / t, g, now);
	}

	/** To a point in so many ticks, whatever the curve. */
	public static Volo teso(double x, double y, double z, double tx, double ty, double tz, double ticks, double g, long now) {
		double t = Math.max(1, ticks);
		return new Volo(x, y, z, (tx - x) / t, (ty - y) / t + g * t / 2, (tz - z) / t, g, now);
	}

	/** It has touched the ground, or something flat: it goes on from there with a part of its speed. */
	public Volo rimbalza(double tick, double up, double along) {
		double[] p = a(tick), v = velocita(tick);
		return new Volo(p[0], p[1], p[2], v[0] * along, Math.abs(v[1]) * up, v[2] * along, g, (long) Math.ceil(tick));
	}

	/** It has met a wall whose normal is (nx, nz). */
	public Volo sponda(double tick, double nx, double nz, double keep) {
		double[] p = a(tick), v = velocita(tick);
		double into = v[0] * nx + v[2] * nz;
		return new Volo(p[0], p[1], p[2], (v[0] - 2 * into * nx) * keep, v[1] * keep, (v[2] - 2 * into * nz) * keep, g, (long) Math.ceil(tick));
	}

	/** How many ticks from one point to another with {@link #arco}. */
	public static double durata(double y, double ty, double over, double g) {
		double top = Math.max(y, ty) + Math.max(0.05, over);
		return Math.sqrt(2 * (top - y) / g) + Math.sqrt(2 * (top - ty) / g);
	}
}
