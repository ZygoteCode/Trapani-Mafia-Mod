package it.trapanimafia.world.live.funivia;

import java.util.ArrayList;
import java.util.List;

/**
 * The line of the cableway from Casa Santa up to Erice (phase 9 [1, 16]), as it is in OpenStreetMap: two wheels three kilometres apart, seventeen pylons, one rope that
 * goes up on the right and comes down on the left. The ground and the stations are in the real heights, from 40 to 703 metres over the sea; how tall each pylon is comes
 * from the ground, the roofs and the pines under it ({@code LineaTest} keeps the cabins off them).
 * <p>
 * Pure: where a cabin is depends only on how long ago it passed the wheel of the valley, so the server and every client see it in the same place.
 */
public final class Linea {
	/** The middle of the wheel of the lower station, and of the one of the upper station. */
	public static final double VALLE_X = 3355.2, VALLE_Z = -647.9, MONTE_X = 6135, MONTE_Z = -1920.1;
	/** The top of the platforms one gets in from. */
	public static final double VALLE_FLOOR = 103, MONTE_FLOOR = 763;
	/** From the floor of a cabin up to the rope, and how much the floor is over the platform. */
	public static final double HANG = 4.7, STEP = 0.05;
	/** Half of the distance between the two sides of the rope: how large the wheels are. */
	public static final double HALF = 2.6;
	/** How long the line is from wheel to wheel, and the way it goes, on the ground. */
	public static final double LENGTH = Math.hypot(MONTE_X - VALLE_X, MONTE_Z - VALLE_Z), UX = (MONTE_X - VALLE_X) / LENGTH, UZ = (MONTE_Z - VALLE_Z) / LENGTH;
	/** How far from a wheel the rope leaves the station. */
	public static final double OUT = 13;
	/** The curve of a rope that hangs: the radius of the circle nearest to it, in blocks. */
	private static final double CURVE = 1500;

	/** A pylon: how far along the line, where it stands, how high the rope is on it. */
	public record Pilone(int number, double s, double x, double z, double rope) {
	}

	/** {how far along the line, the height of the rope}: the places are those of OpenStreetMap. */
	private static final double[][] TOWERS = {{82.8, 126.2}, {191.3, 158.9}, {353.5, 186.5}, {502.4, 208}, {578.7, 223.2}, {645.9, 238.3}, {787, 277.3}, {990, 315}, {1153, 361.8},
			{1291.9, 413}, {1550.3, 511.2}, {1710.6, 544.3}, {1926.7, 584.4}, {2135.8, 635.5}, {2370.5, 677.8}, {2631.4, 732.3}, {2868.3, 767.9}};
	public static final List<Pilone> PILONI = towers();

	/** How fast the rope runs and a cabin goes in a station, in blocks a tick; how long it takes from one wheel to the other. */
	public static final double SLOW = 0.055, RIDE = 4700;
	/** In a station: the quarter of the wheel, the straight way at the platform, the rails that take a cabin from its step to that of the rope. */
	private static final double QUARTER = Math.PI / 2 * HALF, PLATFORM = 4, RAILS = 22;
	private static final double WAY = LENGTH + 2 * QUARTER, AT_PLATFORM = (QUARTER + PLATFORM) / SLOW;
	/** Into the store behind the wheel of the valley, and out of it, a cabin goes twice as fast as round the wheel: as far as its back wall. */
	private static final double STORE = 2;
	public static final double FAST = speed();
	private static final double PUSH = (FAST * FAST - SLOW * SLOW) / (2 * RAILS), ON_RAILS = (FAST - SLOW) / PUSH;
	/** The height of the rope, a sample a block. */
	private static final double[] ROPE = rope();

	/** Where a cabin is: the middle of its floor, the way it goes (the yaw of the game), how fast, and how far along the line. */
	public record Punto(double x, double y, double z, float yaw, double speed, double s, double side) {
	}

	private Linea() {
	}

	private static List<Pilone> towers() {
		List<Pilone> out = new ArrayList<>();
		for (double[] t : TOWERS) {
			out.add(new Pilone(out.size() + 1, t[0], VALLE_X + UX * t[0], VALLE_Z + UZ * t[0], t[1]));
		}
		return List.copyOf(out);
	}

	/** The speed of the rope with which a ride lasts {@link #RIDE}. */
	private static double speed() {
		double low = 0.1, high = 5;
		for (int k = 0; k < 60; k++) {
			double v = (low + high) / 2, rails = 2 * RAILS / (v + SLOW);
			if (2 * (AT_PLATFORM + rails) + (WAY - 2 * (QUARTER + PLATFORM + RAILS)) / v > RIDE) {
				low = v;
			} else {
				high = v;
			}
		}
		return low;
	}

	// ------------------------------------------------------------------ the rope

	private static double hang(double s) {
		double before = OUT, after = LENGTH - OUT, low = VALLE_FLOOR + STEP + HANG, high = MONTE_FLOOR + STEP + HANG;
		if (s <= before) {
			return low;
		}
		if (s >= after) {
			return high;
		}
		for (double[] t : TOWERS) {
			if (t[0] <= s) {
				before = t[0];
				low = t[1];
			} else {
				after = t[0];
				high = t[1];
				break;
			}
		}
		return low + (high - low) * (s - before) / (after - before) - (s - before) * (after - s) / (2 * CURVE);
	}

	/** The rope bends over the rollers of a pylon, some metres long: no corner anywhere. */
	private static double[] rope() {
		double[] out = new double[(int) Math.ceil(LENGTH) + 2];
		for (int i = 0; i < out.length; i++) {
			double sum = 0;
			for (int k = -8; k <= 8; k++) {
				sum += hang(i + k * 0.5);
			}
			out[i] = sum / 17;
		}
		return out;
	}

	/** The height of the rope so far from the wheel of the valley. */
	public static double ropeY(double s) {
		double at = Math.clamp(s, 0, ROPE.length - 1.001);
		int i = (int) at;
		return ROPE[i] + (ROPE[i + 1] - ROPE[i]) * (at - i);
	}

	/** The column so far along the line and so far to the right of it, as one looks up the mountain: {x, z}. */
	public static double[] column(double s, double side) {
		return new double[] {VALLE_X + UX * s - UZ * side, VALLE_Z + UZ * s + UX * side};
	}

	/** How far along the line a column is, and how far to the right of it: {s, side}. */
	public static double[] along(double x, double z) {
		double dx = x - VALLE_X, dz = z - VALLE_Z;
		return new double[] {dx * UX + dz * UZ, dz * UX - dx * UZ};
	}

	/** Whether a column is under the line, where no tree grows: so many blocks on each side of it. */
	public static boolean under(int x, int z, double wide) {
		double dx = x + 0.5 - VALLE_X, dz = z + 0.5 - VALLE_Z, side = dz * UX - dx * UZ, s = dx * UX + dz * UZ;
		return Math.abs(side) < wide && s > -8 && s < LENGTH + 8;
	}

	// ------------------------------------------------------------------ the cabins

	/** How far on its way a cabin is so many ticks after it has left the back of a wheel: the first half of the ride, the other is the same backwards. */
	private static double gone(double ticks) {
		if (ticks < AT_PLATFORM) {
			return SLOW * ticks;
		}
		double t = ticks - AT_PLATFORM;
		return t < ON_RAILS ? QUARTER + PLATFORM + SLOW * t + PUSH * t * t / 2 : QUARTER + PLATFORM + RAILS + FAST * (t - ON_RAILS);
	}

	private static double pace(double ticks) {
		return ticks < AT_PLATFORM ? SLOW : Math.min(FAST, SLOW + PUSH * (ticks - AT_PLATFORM));
	}

	/**
	 * Where a cabin is so many ticks after it passed the back of the wheel of the valley, from 0 to twice {@link #RIDE}.
	 *
	 * @param comes whether it comes out of the store of the cabins, and does not go round the wheel
	 * @param goes  whether it ends in the store
	 */
	public static Punto at(double ticks, boolean comes, boolean goes) {
		boolean down = ticks >= RIDE;
		double t = down ? ticks - RIDE : ticks, way = t <= RIDE / 2 ? gone(t) : WAY - gone(RIDE - t), speed = pace(Math.min(t, RIDE - t));
		double s, side, ds, dside;
		if (way < QUARTER) {
			double a = way / HALF;
			boolean straight = !down && comes;
			s = straight ? STORE * (way - QUARTER) : -HALF * Math.cos(a);
			side = straight ? HALF : HALF * Math.sin(a);
			ds = straight ? STORE : Math.sin(a);
			dside = straight ? 0 : Math.cos(a);
		} else if (way > WAY - QUARTER) {
			double a = (way - WAY + QUARTER) / HALF;
			boolean straight = down && goes;
			s = LENGTH + (straight ? STORE * (way - WAY + QUARTER) : HALF * Math.sin(a));
			side = straight ? HALF : HALF * Math.cos(a);
			ds = straight ? STORE : Math.cos(a);
			dside = straight ? 0 : -Math.sin(a);
		} else {
			s = way - QUARTER;
			side = HALF;
			ds = 1;
			dside = 0;
		}
		if (down) { // the way back is the same, turned about the middle of the line
			s = LENGTH - s;
			side = -side;
			ds = -ds;
			dside = -dside;
		}
		double dx = UX * ds - UZ * dside, dz = UZ * ds + UX * dside;
		return new Punto(VALLE_X + UX * s - UZ * side, ropeY(s) - HANG, VALLE_Z + UZ * s + UX * side, (float) Math.toDegrees(Math.atan2(-dx, dz)), speed, s, side);
	}

	/** The yaw of the game for whoever looks up the line. */
	public static float yawUp() {
		return (float) Math.toDegrees(Math.atan2(-UX, UZ));
	}

	/** How long a cabin is at a platform, before the wheel and after it, and how long until it runs with the rope, in ticks. */
	public static double atPlatform() {
		return AT_PLATFORM;
	}

	public static double inStation() {
		return AT_PLATFORM + ON_RAILS;
	}
}
