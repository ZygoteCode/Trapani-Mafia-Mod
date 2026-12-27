package it.trapanimafia.forze;

import it.trapanimafia.world.gen.monument.CampoManovra;

/**
 * The pit of the training ground (phase 29 [AR-38]): one throws a piece of painted wood into a marked hole, as with bowls. Two throws for each of three holes, farther and farther; what counts is how far from the middle it falls. It is wood
 * all through: it thuds, a little flag goes up, and that is all. How long one keeps the button is how hard one throws. Pure.
 */
final class Buca {
	static final int LANCI = 2 * CampoManovra.BUCHE.length;
	/** For how many ticks one goes on winding up; how much it falls and is slowed down in the air, at each tick. */
	static final int PIENO = 26;
	static final double CADE = 0.045, FRENA = 0.99;
	/** How far from its place one may stand, how far one may go before it is given up. */
	static final double POSTO = 1.7, LONTANO = 40;

	private Buca() {
	}

	/** Which of the holes the next throw is for: {u, v}. */
	static int[] buca(int done) {
		return CampoManovra.BUCHE[Math.min(done, LANCI - 1) / 2];
	}

	/** How hard it goes who has wound up for so many ticks, in blocks a tick. */
	static double spinta(int held) {
		return 0.30 + 0.90 * Math.clamp(held / (double) PIENO, 0, 1);
	}

	/** What a throw is worth, by how far from the middle of the hole it has fallen. */
	static int vale(double far) {
		return far <= 1.5 ? 10 : far <= 2.7 ? 7 : far <= 4.3 ? 4 : far <= 6.6 ? 2 : 0;
	}

	/** The word for it, on the board. */
	static String parola(double far) {
		return switch (vale(far)) {
			case 10 -> "dentro";
			case 7 -> "orlo";
			case 4 -> "passi";
			case 2 -> "la";
			default -> "fuori";
		};
	}

	static int voto(int points) {
		return points >= 6 * LANCI ? 2 : points >= 3 * LANCI ? 1 : 0;
	}

	/** Where it comes down on a level so much under the hand, thrown up by so many degrees: how far away. */
	static double arriva(int held, double degrees, double under) {
		double v = spinta(held), x = 0, y = 0, dx = v * Math.cos(Math.toRadians(degrees)), dy = v * Math.sin(Math.toRadians(degrees));
		for (int t = 0; t < 400 && y > -under; t++) {
			x += dx;
			y += dy;
			dx *= FRENA;
			dy = dy * FRENA - CADE;
		}
		return x;
	}
}
