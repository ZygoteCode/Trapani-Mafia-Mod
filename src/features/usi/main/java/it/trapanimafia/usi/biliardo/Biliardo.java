package it.trapanimafia.usi.biliardo;

import java.util.random.RandomGenerator;

/**
 * The billiards of the Italian clubs, without pockets: "cinque birilli". Each has a ball of their own (the player the white one, the other the yellow one), and the red one is of nobody. One must hit
 * the other's ball first: the pins that it, or the red one, knock down are points, and so are the caroms; what one's own ball knocks down goes to the other. Pure and the same on every machine: the
 * server plays a shot, and the client sees it run from the same numbers.
 *
 * <p>Lengths in metres: the cloth is 2.84 by 1.42, x along it, z across.
 */
public final class Biliardo {
	public static final double LONG = 2.84, WIDE = 1.42, R = 0.034;
	/** The pins, in a cross in the middle: the first is the red one. */
	public static final double[][] PINS = {{LONG / 2, WIDE / 2}, {LONG / 2 + 0.085, WIDE / 2}, {LONG / 2 - 0.085, WIDE / 2}, {LONG / 2, WIDE / 2 + 0.085}, {LONG / 2, WIDE / 2 - 0.085}};
	/** The points that win a game. */
	public static final int GAME = 30;
	private static final double PIN = 0.006, STEP = 1 / 240.0, ROLL = 0.34, CUSHION = 0.82, HIT = 0.95, FASTEST = 5.2;
	private static final int LONGEST = 240 * 16;

	private Biliardo() {
	}

	/** Where the balls lie at the beginning of a game: the white, the yellow, the red. */
	public static double[] start() {
		return new double[] {LONG * 0.22, WIDE * 0.5, LONG * 0.78, WIDE * 0.3, LONG * 0.86, WIDE * 0.62};
	}

	/**
	 * What a shot has done.
	 *
	 * @param balls  where the balls lie at the end (x, z of the white, the yellow, the red)
	 * @param down   the pins knocked down, one bit each
	 * @param mine   the points of who has played it
	 * @param theirs the points it gives to the other
	 * @param event  what one says of it: "fallo", "filotto" (all the pins), "carambola", "birilli", or nothing
	 */
	public record Esito(double[] balls, int down, int mine, int theirs, String event) {
	}

	/** Looks on while the balls roll: the time in seconds, where they are, which pins are down. */
	@FunctionalInterface
	public interface Occhio {
		void see(double time, double[] balls, int down);
	}

	/**
	 * Plays a shot.
	 *
	 * @param from  where the balls lie; not changed
	 * @param who   0 plays with the white, 1 with the yellow
	 * @param angle the way the ball is sent, from x towards z
	 * @param power from 0 to 1
	 */
	public static Esito play(double[] from, int who, double angle, double power, Occhio eye) {
		double[] p = from.clone(), v = new double[6];
		double speed = FASTEST * Math.clamp(power, 0.03, 1);
		v[who * 2] = StrictMath.cos(angle) * speed;
		v[who * 2 + 1] = StrictMath.sin(angle) * speed;
		int other = 1 - who, first = -1, byOther = 0, byOwn = 0;
		boolean carom = false, casino = false;
		for (int n = 0; n < LONGEST; n++) {
			if (eye != null) {
				eye.see(n * STEP, p, byOther | byOwn);
			}
			boolean still = true;
			for (int b = 0; b < 3; b++) {
				double s = Math.sqrt(v[b * 2] * v[b * 2] + v[b * 2 + 1] * v[b * 2 + 1]);
				if (s == 0) {
					continue;
				}
				still = false;
				double slower = Math.max(0, s - ROLL * STEP) / s;
				v[b * 2] *= slower;
				v[b * 2 + 1] *= slower;
				p[b * 2] += v[b * 2] * STEP;
				p[b * 2 + 1] += v[b * 2 + 1] * STEP;
				for (int a = 0; a < 2; a++) {
					double far = (a == 0 ? LONG : WIDE) - R;
					if (p[b * 2 + a] < R && v[b * 2 + a] < 0 || p[b * 2 + a] > far && v[b * 2 + a] > 0) {
						p[b * 2 + a] = Math.clamp(p[b * 2 + a], R, far);
						v[b * 2 + a] *= -CUSHION;
					}
				}
				for (int k = 0; k < PINS.length; k++) {
					double dx = p[b * 2] - PINS[k][0], dz = p[b * 2 + 1] - PINS[k][1];
					if (((byOther | byOwn) >> k & 1) == 0 && dx * dx + dz * dz < (R + PIN) * (R + PIN)) {
						if (b == who) {
							byOwn |= 1 << k;
							first = first < 0 ? 9 : first; // pins before the other's ball: a foul
						} else {
							byOther |= 1 << k;
						}
					}
				}
			}
			if (still) {
				break;
			}
			for (int a = 0; a < 3; a++) {
				for (int b = a + 1; b < 3; b++) {
					double dx = p[b * 2] - p[a * 2], dz = p[b * 2 + 1] - p[a * 2 + 1], d2 = dx * dx + dz * dz;
					if (d2 >= 4 * R * R || d2 == 0) {
						continue;
					}
					double d = Math.sqrt(d2), nx = dx / d, nz = dz / d, closing = (v[a * 2] - v[b * 2]) * nx + (v[a * 2 + 1] - v[b * 2 + 1]) * nz, over = (2 * R - d) / 2;
					p[a * 2] -= nx * over;
					p[a * 2 + 1] -= nz * over;
					p[b * 2] += nx * over;
					p[b * 2 + 1] += nz * over;
					if (closing <= 0) {
						continue;
					}
					double push = closing * (1 + HIT) / 2;
					v[a * 2] -= push * nx;
					v[a * 2 + 1] -= push * nz;
					v[b * 2] += push * nx;
					v[b * 2 + 1] += push * nz;
					if (a == who || b == who) {
						int hit = a == who ? b : a;
						first = first < 0 ? hit : first;
						carom |= hit == 2 && first == other;
					} else {
						casino |= first == other;
					}
				}
			}
		}
		return count(p, first == other, byOther, byOwn, carom, casino);
	}

	private static int worth(int pins) {
		return pins == 1 ? 10 : (pins & 1) * 4 + Integer.bitCount(pins >> 1) * 2;
	}

	private static Esito count(double[] balls, boolean fair, int byOther, int byOwn, boolean carom, boolean casino) {
		int down = byOther | byOwn;
		if (!fair) {
			return new Esito(balls, down, 0, 2 + worth(down), "fallo");
		}
		int mine = worth(byOther) + (carom ? 3 : 0) + (casino ? 4 : 0), theirs = worth(byOwn);
		return new Esito(balls, down, mine, theirs, Integer.bitCount(byOther) == 5 ? "filotto" : carom || casino ? "carambola" : byOther != 0 ? "birilli" : "");
	}

	/** What somebody who knows the game would play: {angle, power}. The better they are (0 to 1), the more they try before, and the steadier their arm. */
	public static double[] think(double[] balls, int who, double skill, RandomGenerator random) {
		int other = 1 - who;
		double dx = balls[other * 2] - balls[who * 2], dz = balls[other * 2 + 1] - balls[who * 2 + 1], far = Math.sqrt(dx * dx + dz * dz), aim = StrictMath.atan2(dz, dx),
				side = StrictMath.asin(Math.min(0.95, 2 * R / Math.max(far, 2 * R)));
		double[] best = {aim, 0.55};
		double most = Double.NEGATIVE_INFINITY;
		int tries = 20 + (int) (skill * 110);
		for (int k = 0; k < tries; k++) {
			double angle = aim + (random.nextDouble() * 1.8 - 0.9) * side, power = 0.35 + random.nextDouble() * 0.6;
			Esito e = play(balls, who, angle, power, null);
			double v = e.mine - e.theirs * 1.1 + random.nextDouble() * 0.1;
			if (v > most) {
				most = v;
				best = new double[] {angle, power};
			}
		}
		// the hand is never as good as the eye
		double shake = (1 - skill) * 0.035 + 0.002;
		return new double[] {best[0] + random.nextGaussian() * shake, Math.clamp(best[1] + random.nextGaussian() * shake * 3, 0.1, 1)};
	}
}
