package it.trapanimafia.usi.sera;

import java.util.Random;

/**
 * Darts, three hundred and one down to nothing (phase 22 [NC3-116]): three darts a turn, who goes below nothing begins the turn again. The hand trembles when it goes up, is still for a moment a little
 * after a second, then it tires. The same on both sides: where the dart goes is worked out from where one aims, for how long and the number of the throw. Pure.
 */
public final class Freccette {
	public static final int INIZIO = 301, DARDI = 3;
	/** The numbers round the board, from the top clockwise. */
	static final int[] NUMERI = {20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5};
	/** Where the rings are, one being the edge of the board. */
	static final double CENTRO = 0.05, ANELLO = 0.11, TRIPLA_DA = 0.45, TRIPLA_A = 0.52, DOPPIA_DA = 0.71, DOPPIA_A = 0.78;

	private Freccette() {
	}

	/** What a dart is worth that lands at (x, y), the middle being nothing, y going down, one being the edge. */
	public static int punti(double x, double y) {
		double r = Math.hypot(x, y);
		if (r > DOPPIA_A) {
			return 0;
		}
		if (r <= CENTRO) {
			return 50;
		}
		if (r <= ANELLO) {
			return 25;
		}
		int n = NUMERI[(int) Math.floorMod((long) Math.floor((Math.toDegrees(Math.atan2(x, -y)) + 9) / 18), 20L)];
		return n * (r > TRIPLA_DA && r <= TRIPLA_A ? 3 : r > DOPPIA_DA ? 2 : 1);
	}

	/** How far the hand strays after so many seconds. */
	public static double tremito(double seconds) {
		return 0.17 * Math.exp(-seconds / 0.42) + 0.022 + 0.05 * Math.max(0, seconds - 1.7);
	}

	/** Where the hand is, off what one aims at, at a moment of a throw: {x, y}. */
	public static double[] mano(long seed, double seconds) {
		double a = tremito(seconds), f = Math.floorMod(seed, 1000L) / 1000.0 * Math.PI * 2;
		return new double[] {a * (0.62 * Math.sin(seconds * 7.3 + f) + 0.38 * Math.sin(seconds * 15.1 + f * 2.7)), a * (0.62 * Math.cos(seconds * 6.1 + f * 1.7) + 0.38 * Math.sin(seconds * 13.7 + f * 3.1))};
	}

	/** Where a number is: the middle of its treble, of its double, or of its plain part. */
	public static double[] bersaglio(int number, int times) {
		if (number == 50 || number == 25) {
			return new double[] {0, number == 50 ? 0 : -0.08};
		}
		for (int k = 0; k < 20; k++) {
			if (NUMERI[k] == number) {
				double r = times == 3 ? (TRIPLA_DA + TRIPLA_A) / 2 : times == 2 ? (DOPPIA_DA + DOPPIA_A) / 2 : 0.62, a = Math.toRadians(k * 18);
				return new double[] {r * Math.sin(a), -r * Math.cos(a)};
			}
		}
		throw new IllegalArgumentException("no " + number);
	}

	/** What the one who plays against you aims at with so many points left. */
	static double[] mira(int left) {
		if (left > 60) {
			return bersaglio(20, 3);
		}
		if (left == 50) {
			return bersaglio(50, 1);
		}
		if (left <= 20) {
			return bersaglio(left, 1);
		}
		if (left <= 40 && left % 2 == 0) {
			return bersaglio(left / 2, 2);
		}
		return bersaglio(left <= 40 ? left - 20 : 20, 1);
	}

	/** A dart of who plays against you: the better they are the nearer it goes. */
	public static double[] tiro(int left, double bravura, Random r) {
		double[] at = mira(left);
		double spread = 0.2 - 0.14 * bravura;
		return new double[] {at[0] + r.nextGaussian() * spread, at[1] + r.nextGaussian() * spread};
	}

	/** One who plays: how many points are left, how many there were at the start of the turn, how many darts are in the hand. */
	public record Giocatore(int resto, int inizio, int dardi) {
		public static final Giocatore NUOVO = new Giocatore(INIZIO, INIZIO, DARDI);

		/** After a dart: too many points and the turn is lost, as it was at its start. */
		public Giocatore dopo(int points) {
			if (points > resto) {
				return new Giocatore(inizio, inizio, 0);
			}
			return new Giocatore(resto - points, inizio, resto == points ? 0 : dardi - 1);
		}

		public Giocatore tocca() {
			return new Giocatore(resto, resto, DARDI);
		}

		public boolean vince() {
			return resto == 0;
		}
	}
}
