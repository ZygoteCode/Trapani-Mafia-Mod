package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.world.gen.CityHash;

/**
 * The run along the sea, as a matter of legs and breath (phase 32 [AD-41]): twelve people, each with their own pace that goes up and down a little; and the breath of who plays, that goes when one runs fast and comes back when one does not. Whoever
 * starts too fast finds out half way. Pure.
 */
final class Gara {
	static final int CORRONO = 11;
	/** Breath: how much there is, how much goes and comes in a second, what a glass of water gives back. */
	static final double PIENO = 100, SPENDE = 1.6, RENDE = 1.3, FERMO = 2.4, ACQUA = 26;

	private Gara() {
	}

	/** The pace of one of them, in blocks a second: from who walks half of it to who does it every Sunday. */
	static double passo(long day, int runner) {
		return 4.15 + 1.2 * runner / (CORRONO - 1) + (Math.floorMod(CityHash.mix(day * 31 + runner), 100L) - 50) / 500.0;
	}

	/** How far one of them is after so many seconds. */
	static double dove(long day, int runner, double seconds) {
		if (seconds <= 0) {
			return 0;
		}
		double v = passo(day, runner), w = 0.11 + runner % 4 * 0.03, turn = runner * 1.7;
		return Math.max(0, v * seconds + 3.2 * (Math.sin(w * seconds + turn) - Math.sin(turn)));
	}

	/** After how many seconds one of them is at the end. */
	static double arriva(long day, int runner, double length) {
		double a = 0, b = length / 2;
		for (int k = 0; k < 40; k++) {
			double m = (a + b) / 2;
			if (dove(day, runner, m) < length) {
				a = m;
			} else {
				b = m;
			}
		}
		return b;
	}

	/** The breath after a fraction of a second. */
	static double fiato(double now, boolean fast, boolean still, double seconds) {
		return Math.clamp(now + (fast ? -SPENDE : still ? FERMO : RENDE) * seconds, 0, PIENO);
	}

	/** Which place one has who is there after so many seconds: the first is 1. */
	static int posto(long day, double seconds, double at) {
		int before = 0;
		for (int k = 0; k < CORRONO; k++) {
			before += dove(day, k, seconds) > at ? 1 : 0;
		}
		return before + 1;
	}

	/** Which place one has at the end, by the time. */
	static int arrivo(long day, double seconds, double length) {
		int before = 0;
		for (int k = 0; k < CORRONO; k++) {
			before += arriva(day, k, length) < seconds ? 1 : 0;
		}
		return before + 1;
	}
}
