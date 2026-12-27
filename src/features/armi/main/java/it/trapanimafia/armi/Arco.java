package it.trapanimafia.armi;

/**
 * The bow of the workshop of the young (phase 29 [AR-46]): a toy of wood, an arrow that ends in a rubber cup, a round of straw some steps away. How fast it leaves, how much it falls, where it has stuck. Pure.
 */
final class Arco {
	/** How many arrows somebody has for a turn; in how many ticks the string is drawn all the way, after how many the arm begins to shake. */
	static final int FRECCE = 3, TESO = 16, STANCO = 60;
	/** Blocks a tick, hardly drawn and drawn all the way; how much it falls, in blocks a tick each tick. */
	static final double PIANO = 0.42, FORTE = 1.12, CADE = 0.02;
	/** Where the middle of the rings is over the floor and how large they are, in blocks (tools/gen_sedi.py), and what each is worth. */
	static final double CENTRO = 15.6 / 16;
	private static final double[] RAGGI = {1.22 / 16, 2.45 / 16, 3.6 / 16, 4.76 / 16, 5.98 / 16};
	private static final int[] PUNTI = {10, 8, 6, 4, 2};

	private Arco() {
	}

	/** How fast an arrow leaves when the string has been held so many ticks; 0 when it was hardly touched. */
	static double spinta(int held) {
		if (held < 4) {
			return 0;
		}
		double k = Math.clamp(held / (double) TESO, 0, 1);
		return PIANO + (FORTE - PIANO) * k * (2 - k);
	}

	/** By how many degrees the hand may be off: whoever waits too long shakes. */
	static double trema(int held) {
		return 0.35 + Math.clamp((held - STANCO) / 40.0, 0, 1) * 3.2;
	}

	/** What an arrow is worth that has stuck so far from the middle, across and upwards, in blocks: 0 on the straw outside the rings. */
	static int punti(double aside, double above) {
		double far = Math.hypot(aside, above);
		for (int k = 0; k < RAGGI.length; k++) {
			if (far <= RAGGI[k]) {
				return PUNTI[k];
			}
		}
		return 0;
	}

	/** How far below the line of the eyes it is after so many blocks. */
	static double cala(double blocks, double speed) {
		double t = blocks / speed;
		return CADE * t * t / 2;
	}
}
