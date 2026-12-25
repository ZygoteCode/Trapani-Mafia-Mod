package it.trapanimafia.world.live.treno;

import java.util.ArrayList;
import java.util.List;

/**
 * The regional trains between Trapani and Marsala (phase 9 [18]): two-car diesel units, invented, that leave Trapani every five hours or so and cross the one coming the
 * other way at Paceco, where the track is double; beyond Paceco they go on towards Marsala until the haze takes them. On one track and with a clock that runs
 * seventy-two times faster than the day, more of them would not pass each other: so they are fewer than the real ones. Pure: where a train is follows from the clock.
 */
public final class Treni {
	/** How long a train is: two cars of twenty-six blocks. */
	public static final double CAR = 26, LONG = 2 * CAR;
	/** Where the middle of a train stands at Trapani, at Paceco, where it goes into the haze. */
	public static final double TRAPANI = Ferrovia.TRAPANI - 24, PACECO = Ferrovia.PACECO, FAR = 2 * PACECO - TRAPANI;
	/** How fast it goes and how quickly it gets there, in blocks a tick; how long it stops at Paceco and turns round at Trapani, in ticks. */
	static final double TOP = 2.2, PUSH = 0.006, DWELL = 300, TURN = 400;
	/** How far apart the two tracks are at Paceco, and how long the second one is. */
	private static final double LOOP = 4.4, LOOP_LONG = 170;
	/** From one platform to the other, Trapani–Paceco; and the time a whole round of the line takes. */
	public static final double HALF = travel(PACECO - TRAPANI), PERIOD = 2 * HALF + DWELL + TURN;
	/** When the first train of the day leaves Trapani, in hours, and until when they leave. */
	private static final double FIRST = 6, LAST = 21.6;

	/** A train at a moment: the middle of it, which way it looks along the line (+1 towards Marsala), how fast; and its run. */
	public record Treno(long run, boolean out, double middle, double speed, float fade) implements Convoglio {
		@Override
		/** The middle of a car, 0 the front one, {x, y, z, yaw, pitch}: on the rails, beside them at Paceco for who comes back. */
		public double[] car(int k) {
			double sign = out ? 1 : -1, s = middle + sign * (CAR / 2 - k * CAR);
			double[] a = Ferrovia.at(s - sign * CAR / 2 + sign * 2), b = Ferrovia.at(s + sign * CAR / 2 - sign * 2);
			double ya = Ferrovia.railY(s - sign * (CAR / 2 - 2)), yb = Ferrovia.railY(s + sign * (CAR / 2 - 2));
			double side = out ? 0 : loop(s);
			double[] mid = Ferrovia.at(s);
			double x = (a[0] + b[0]) / 2 - mid[3] * side, z = (a[1] + b[1]) / 2 + mid[2] * side, dx = b[0] - a[0], dz = b[1] - a[1];
			return new double[] {x, (ya + yb) / 2, z, Math.toDegrees(Math.atan2(-dx, dz)), Math.toDegrees(Math.atan2(yb - ya, Math.hypot(dx, dz)))};
		}
	}

	private Treni() {
	}

	/** How long a stretch takes from a stop to a stop, in ticks. */
	static double travel(double d) {
		double up = TOP / PUSH, gone = TOP * up;
		return d >= gone ? 2 * up + (d - gone) / TOP : 2 * Math.sqrt(d / PUSH);
	}

	/** How far it has gone so many ticks after it left a stop, on a stretch so long. */
	static double gone(double t, double d) {
		double total = travel(d), up = Math.min(TOP / PUSH, total / 2), top = PUSH * up;
		t = Math.clamp(t, 0, total);
		if (t < up) {
			return PUSH * t * t / 2;
		}
		if (t > total - up) {
			double left = total - t;
			return d - PUSH * left * left / 2;
		}
		return PUSH * up * up / 2 + top * (t - up);
	}

	/** How far beside the line the second track of Paceco is, where one is along it. */
	static double loop(double s) {
		double off = Math.abs(s - PACECO);
		return off > LOOP_LONG ? 0 : LOOP * Math.clamp((LOOP_LONG - off) / 40, 0, 1);
	}

	/** When run k leaves Trapani: the first of the day, then one a round. */
	static double leaves(long day, int k) {
		return day * 24000.0 - 6000 + FIRST * 1000 + k * PERIOD;
	}

	/** When the trains of a day leave Trapani, on the clock of the town. */
	public static List<Double> departures(long day) {
		List<Double> out = new ArrayList<>();
		for (int k = 0; k < runs(); k++) {
			out.add(leaves(day, k));
		}
		return out;
	}

	/** When the trains of a day come in at Trapani, on the clock of the town. */
	public static List<Double> arrivals(long day) {
		List<Double> out = new ArrayList<>();
		for (int k = 0; k < runs(); k++) {
			out.add(leaves(day, k) + 2 * HALF + DWELL);
		}
		return out;
	}

	/** How many runs a day has. */
	static int runs() {
		return (int) ((LAST - FIRST) * 1000 / PERIOD) + 1;
	}

	/** The train that goes out on run k of a day, at a moment, or null: from when it stands at the platform of Trapani to when the haze takes it towards Marsala. */
	static Treno out(long day, int k, double clock) {
		double t0 = leaves(day, k), t = clock - t0, toPaceco = HALF, onward = travel(FAR - PACECO);
		double before = k == 0 ? 500 : TURN; // the first one comes out of the depot a little earlier
		if (t < -before || t > toPaceco + DWELL + onward) {
			return null;
		}
		long run = day * 16 + k;
		if (t < 0) {
			return new Treno(run, true, TRAPANI, 0, 1);
		}
		if (t < toPaceco) {
			return new Treno(run, true, TRAPANI + gone(t, PACECO - TRAPANI), speed(t, PACECO - TRAPANI), 1);
		}
		if (t < toPaceco + DWELL) {
			return new Treno(run, true, PACECO, 0, 1);
		}
		double u = t - toPaceco - DWELL;
		return new Treno(run, true, PACECO + gone(u, FAR - PACECO), speed(u, FAR - PACECO), (float) Math.clamp((onward - u) / 400, 0, 1));
	}

	/** The train that comes back on run k: out of the haze, the second track at Paceco while the other one goes by, the platform of Trapani. */
	static Treno back(long day, int k, double clock) {
		double meet = leaves(day, k) + HALF, onward = travel(FAR - PACECO), t = clock - (meet - onward);
		double arrive = onward + DWELL + HALF;
		boolean last = k == runs() - 1;
		double stays = last ? 24000.0 * (day + 1) - 6000 - (meet - onward + arrive) : 0; // the last one stays at the platform till midnight
		if (t < 0 || t > arrive + stays) {
			return null;
		}
		long run = day * 16 + 8 + k;
		if (t < onward) {
			return new Treno(run, false, FAR - gone(t, FAR - PACECO), speed(t, FAR - PACECO), (float) Math.clamp(t / 400, 0, 1));
		}
		if (t < onward + DWELL) {
			return new Treno(run, false, PACECO, 0, 1);
		}
		if (t < arrive) {
			double u = t - onward - DWELL;
			return new Treno(run, false, PACECO - gone(u, PACECO - TRAPANI), speed(u, PACECO - TRAPANI), 1);
		}
		return new Treno(run, false, TRAPANI, 0, 1);
	}

	private static double speed(double t, double d) {
		double total = travel(d);
		return Math.min(TOP, Math.min(PUSH * t, PUSH * (total - t)));
	}

	/** Every train on the line at a moment. A train that has come back and leaves again is the same one: while it turns round at Trapani only the one that leaves is there. */
	public static List<Treno> at(double clock) {
		List<Treno> out = new ArrayList<>(4);
		long day = (long) Math.floor((clock + 6000) / 24000);
		for (long d = day - 1; d <= day; d++) {
			for (int k = 0; k < runs(); k++) {
				Treno o = out(d, k, clock), b = back(d, k, clock);
				if (o != null) {
					out.add(o);
				}
				// back at the platform, it is the next one going out
				if (b != null && !(b.middle() == TRAPANI && b.speed() == 0 && k + 1 < runs() && out(d, k + 1, clock) != null)) {
					out.add(b);
				}
			}
		}
		return out;
	}

	/** A run by its number (the day times sixteen, plus eight for those coming back), at a moment; null when it is not on the line. */
	public static Treno run(long run, double clock) {
		long day = Math.floorDiv(run, 16);
		int k = (int) Math.floorMod(run, 16);
		return k >= 8 ? back(day, k - 8, clock) : out(day, k, clock);
	}

	/** Whether a train stands at a platform, doors open: one gets on and off. */
	public static boolean standing(Treno t) {
		return t.speed() == 0 && (t.middle() == TRAPANI || t.middle() == PACECO);
	}
}
