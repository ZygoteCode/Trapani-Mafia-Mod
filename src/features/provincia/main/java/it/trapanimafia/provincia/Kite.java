package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * Who rides the kite on the lagoon when the maestrale blows (phase 12 [SO 6]): the water of the Stagnone is a metre deep and flat, and the wind comes over the islands. Where each one is, how the kite
 * stands in the sky and when somebody jumps come from the time alone, so there is nothing to send and nothing to keep: the client draws them, the tests look at them. Pure.
 */
public final class Kite {
	/** How many there are, the middle of the water where they ride, how far from it they go along the reach, how far apart the lanes are. */
	public static final int QUANTI = 9;
	public static final double X = -4190, Z = 14380, REACH = 74, LANE = 12;
	/** From when to when, in the year and in the day. */
	static final int DAL = 5, AL = 22;
	static final double DALLE = 10, ALLE = 18.6;
	/** The wind comes from the north-west: it goes this way. */
	private static final double W = Math.sqrt(0.5);
	private static final double SPEED = 8.5, LINES = 19;

	private Kite() {
	}

	/** Whether they are out. */
	public static boolean fuori(long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		return c >= DAL && c <= AL && hour >= DALLE && hour < ALLE && CityWeather.of(day) == CityWeather.Wind.MAESTRALE;
	}

	/** Where one is: the feet on the board, how far over the water, which way along the reach (1 or -1), and where the kite is. */
	public record Posa(double x, double y, double z, int verso, double[] vela) {
	}

	/** How the one number k is at a moment, in seconds. */
	public static Posa posa(int k, double seconds) {
		long h = CityHash.mix(k * 7_919L + 31);
		double reach = REACH * (0.72 + Math.floorMod(h, 100L) / 360.0), round = 4 * reach / (SPEED * (0.86 + Math.floorMod(h >>> 9, 100L) / 330.0));
		double turn = 2 * Math.PI * (seconds / round + Math.floorMod(h >>> 20, 1000L) / 1000.0), top = Math.asin(0.985);
		double along = reach * Math.asin(0.985 * Math.sin(turn)) / top;
		int way = Math.cos(turn) >= 0 ? 1 : -1;
		double across = (k - (QUANTI - 1) / 2.0) * LANE + 1.6 * Math.sin(seconds * 0.5 + k);
		// now and then one jumps: three seconds in the air, only in the middle of the reach
		double slot = seconds / 11 + Math.floorMod(h >>> 33, 100L) / 100.0, in = (slot - Math.floor(slot)) * 11;
		double middle = turn + 2 * Math.PI * (1.5 - in) / round; // where they are half way through it
		boolean jumps = Math.floorMod(CityHash.mix((long) Math.floor(slot) * 31L + k), 4L) == 0 && in < 3 && Math.abs(Math.cos(middle)) > 0.6;
		double air = jumps ? Math.sin(Math.PI * in / 3) : 0, up = jumps ? 4 * 4.4 * (in / 3) * (1 - in / 3) : 0.05 + 0.06 * Math.sin(seconds * 5 + k);
		double x = X + along * W + across * W, z = Z - along * W + across * W;
		// the kite stands downwind and ahead of who it pulls, goes up and down, and up over the head at the turns and in a jump
		double slow = Math.abs(Math.cos(turn)), high = Math.toRadians(46 + 9 * Math.sin(seconds * 0.9 + k * 1.7) + 26 * Math.max(air, Math.pow(1 - slow, 3)));
		double aside = Math.toRadians(40) * way * slow;
		double wx = W * Math.cos(aside) + W * Math.sin(aside), wz = W * Math.cos(aside) - W * Math.sin(aside);
		double y = TrapaniGrid.SEA_SURFACE_Y + up;
		return new Posa(x, y, z, way, new double[] {x + wx * Math.cos(high) * LINES, y + 1.2 + Math.sin(high) * LINES, z + wz * Math.cos(high) * LINES});
	}

	/** A face to draw: its four corners, its colour, the way it looks. */
	public record Faccia(double[][] punti, int colore, double[] normale) {
	}

	private static final int[][] TINTE = {{0xE5483B, 0xF5F1E6}, {0x2B7FC1, 0xF2C53A}, {0xF08A2C, 0x2B2D33}, {0x37A36B, 0xF5F1E6}, {0xD94A8C, 0x57C4D8}, {0xF2C53A, 0xE5483B}, {0x7A4FB5, 0xF5F1E6}, {0x16A3A8, 0xF08A2C}, {0xF5F1E6, 0x2B7FC1}};

	/** All that is to be drawn of one, in the world. */
	public static List<Faccia> disegno(int k, double seconds) {
		Posa p = posa(k, seconds);
		List<Faccia> out = new ArrayList<>();
		int[] paint = TINTE[k % TINTE.length];
		double[] chest = {p.x - W * 0.55, p.y + 1.15, p.z - W * 0.55}, line = unit(minus(p.vela, chest)), side = unit(cross(line, new double[] {0, 1, 0})), fly = unit(cross(side, line));
		// the sail, an arch as wide as three people are tall, that looks at who holds it; the tube filled with air along its front
		int parts = 8;
		double r = 2.7, span = Math.toRadians(104);
		for (int i = 0; i < parts; i++) {
			double a = -span + 2 * span * i / parts, b = -span + 2 * span * (i + 1) / parts;
			double ca = 1.7 * (0.42 + 0.58 * Math.cos(a * 0.62)), cb = 1.7 * (0.42 + 0.58 * Math.cos(b * 0.62));
			double[] m0 = plus(p.vela, plus(times(side, r * Math.sin(a)), times(line, r * Math.cos(a) - r))), m1 = plus(p.vela, plus(times(side, r * Math.sin(b)), times(line, r * Math.cos(b) - r)));
			double[] f0 = plus(m0, times(fly, 0.6)), f1 = plus(m1, times(fly, 0.6)), t0 = plus(m0, times(fly, 0.6 - ca)), t1 = plus(m1, times(fly, 0.6 - cb));
			face(out, i % 2 == 0 || i == parts - 1 ? paint[0] : paint[1], f0, f1, t1, t0);
			double[] n = unit(plus(times(side, Math.sin((a + b) / 2)), times(line, Math.cos((a + b) / 2))));
			tube(out, 0xF4F2EA, f0, f1, 0.13, n, fly);
		}
		double[] left = plus(p.vela, plus(times(side, r * Math.sin(-span)), times(line, r * Math.cos(span) - r))), right = plus(p.vela, plus(times(side, r * Math.sin(span)), times(line, r * Math.cos(span) - r)));
		double[] bar = plus(chest, times(line, 0.75));
		wire(out, plus(bar, times(side, -0.32)), left);
		wire(out, plus(bar, times(side, 0.32)), right);
		wire(out, bar, plus(p.vela, plus(times(side, -r * 0.7), times(line, -0.8))));
		wire(out, bar, plus(p.vela, plus(times(side, r * 0.7), times(line, -0.8))));
		// who rides: leaning back against the pull, the board across under the feet
		double[] go = {W * p.verso, 0, -W * p.verso}, away = {-W, 0, -W}, up = unit(new double[] {away[0] * 0.55, 1, away[2] * 0.55}), back = unit(cross(go, up));
		double[] feet = {p.x, p.y + 0.1, p.z};
		box(out, 0xF4F2EA, feet, go, unit(new double[] {away[0] * 0.25, 1, away[2] * 0.25}), 0.72, 0.035, 0.22);
		box(out, paint[0], plus(feet, new double[] {0, 0.045, 0}), go, unit(new double[] {away[0] * 0.25, 1, away[2] * 0.25}), 0.4, 0.02, 0.2);
		int suit = 0x22262C, skin = Math.floorMod(CityHash.mix(k + 5L), 2L) == 0 ? 0xC98F66 : 0xE0B48E;
		box(out, suit, plus(plus(feet, times(up, 0.42)), times(go, 0.2)), go, up, 0.11, 0.36, 0.12);
		box(out, suit, plus(plus(feet, times(up, 0.42)), times(go, -0.2)), go, up, 0.11, 0.36, 0.12);
		box(out, suit, plus(feet, times(up, 1.08)), go, up, 0.26, 0.32, 0.14);
		box(out, paint[1], plus(feet, times(up, 0.92)), go, up, 0.27, 0.09, 0.155);
		box(out, skin, plus(feet, times(up, 1.62)), go, up, 0.2, 0.2, 0.2);
		box(out, k % 3 == 0 ? 0x3A2A20 : k % 3 == 1 ? 0xC9A24A : 0x1E1A18, plus(feet, times(up, 1.76)), go, up, 0.21, 0.09, 0.21);
		double[] neck = plus(feet, times(up, 1.32));
		for (int s = -1; s <= 1; s += 2) {
			double[] shoulder = plus(neck, times(go, 0.24 * s)), hand = plus(bar, times(side, 0.2 * s * (dot(side, go) >= 0 ? 1 : -1))), arm = minus(hand, shoulder);
			double len = Math.max(0.1, Math.sqrt(dot(arm, arm)));
			double[] u = unit(arm), v = unit(cross(u, back));
			box(out, suit, plus(shoulder, times(arm, 0.5)), v, u, 0.07, len / 2, 0.07);
		}
		box(out, 0x2B2D33, bar, side, line, 0.36, 0.035, 0.035);
		return out;
	}

	// ------------------------------------------------------------------ small sums

	private static double[] plus(double[] a, double[] b) {
		return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
	}

	private static double[] minus(double[] a, double[] b) {
		return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	private static double[] times(double[] a, double k) {
		return new double[] {a[0] * k, a[1] * k, a[2] * k};
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}

	private static double[] cross(double[] a, double[] b) {
		return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	private static double[] unit(double[] a) {
		return times(a, 1 / Math.max(1e-9, Math.sqrt(dot(a, a))));
	}

	private static void face(List<Faccia> out, int colour, double[]... p) {
		out.add(new Faccia(p, colour, unit(cross(minus(p[1], p[0]), minus(p[3], p[0])))));
	}

	private static void tube(List<Faccia> out, int colour, double[] a, double[] b, double r, double[] n, double[] f) {
		double[] u = times(n, r), v = times(f, r);
		double[][] ring = {plus(u, v), plus(times(u, -1), v), plus(times(u, -1), times(v, -1)), plus(u, times(v, -1))};
		for (int i = 0; i < 4; i++) {
			double[] c = ring[i], d = ring[i + 1 & 3];
			face(out, colour, plus(a, c), plus(b, c), plus(b, d), plus(a, d));
		}
	}

	private static void wire(List<Faccia> out, double[] a, double[] b) {
		face(out, 0xE8E6DE, a, b, plus(b, new double[] {0, 0.025, 0}), plus(a, new double[] {0, 0.025, 0}));
	}

	/** A box about a point: along and up its axes, how far it goes each way along, up and across. */
	private static void box(List<Faccia> out, int colour, double[] c, double[] along, double[] up, double a, double u, double w) {
		double[] across = unit(cross(along, up)), x = times(along, a), y = times(up, u), z = times(across, w);
		double[][] p = new double[8][];
		for (int i = 0; i < 8; i++) {
			p[i] = plus(c, plus(times(x, (i & 1) == 0 ? -1 : 1), plus(times(y, (i & 2) == 0 ? -1 : 1), times(z, (i & 4) == 0 ? -1 : 1))));
		}
		int[][] f = {{0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}};
		double[][] n = {times(across, -1), across, times(along, -1), along, up, times(up, -1)};
		for (int i = 0; i < 6; i++) {
			out.add(new Faccia(new double[][] {p[f[i][0]], p[f[i][1]], p[f[i][2]], p[f[i][3]]}, colour, n[i]));
		}
	}
}
