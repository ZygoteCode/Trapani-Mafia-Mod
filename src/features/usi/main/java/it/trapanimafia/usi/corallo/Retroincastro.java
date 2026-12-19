package it.trapanimafia.usi.corallo;

import java.util.Random;

/**
 * The «retroincastro» of the coral makers of Trapani (phase 11 [20]; docs/studi/CULTURA_SICILIANA.md, 3): the beads of coral are set into a plate of gilded copper
 * from behind, each filed to the measure of its hole so that it holds without glue. Here: seven holes in a flower, each with its measure; a bead that starts too big
 * and is filed while the button is held; let go, and it goes in if it is no more than a hair too big, wobbles if it is too small. Two spare beads in the branch.
 * Pure: the client plays it, the server judges the result.
 */
public final class Retroincastro {
	public static final int HOLES = 7, SPARE = 2;
	/** How much a bead may be too big and still go in by pressing, and too small and still hold. */
	public static final float TIGHT = 0.035f, LOOSE = 0.05f;
	/** How fast the file takes the bead down, a share of its size each tick, with the strokes of the hand. */
	public static final float FILE = 0.0125f;

	private Retroincastro() {
	}

	/** The measures of the holes, from the seed: between half and nine tenths of a bead. */
	public static float[] holes(long seed) {
		Random r = new Random(seed);
		float[] out = new float[HOLES];
		for (int k = 0; k < HOLES; k++) {
			out[k] = 0.5f + r.nextFloat() * 0.4f;
		}
		return out;
	}

	/** How much the file takes away in a tick: more in the middle of the stroke. */
	public static float filed(int tick) {
		return FILE * (0.55f + 0.45f * (float) Math.abs(Math.sin(tick * 0.45)));
	}

	/** What happens when the bead is let go over its hole: 1 it goes in, 0 still too big, -1 too small (lost). */
	public static int fit(float bead, float hole) {
		float d = bead - hole;
		return d > TIGHT ? 0 : d < -LOOSE ? -1 : 1;
	}

	/** How the pendant came out, from the error of each hole (NaN where no bead holds): 3 a regola d'arte, 2 good, 1 crooked, 0 nothing to show. */
	public static int grade(float[] errors) {
		if (errors == null || errors.length != HOLES) {
			return 0;
		}
		int filled = 0;
		double sum = 0;
		for (float e : errors) {
			if (!Float.isNaN(e) && e <= TIGHT + 1e-4f && e >= -LOOSE - 1e-4f) {
				filled++;
				sum += Math.abs(e);
			}
		}
		if (filled < HOLES - 2) {
			return 0;
		}
		double mean = sum / filled;
		return filled == HOLES && mean <= 0.012 ? 3 : filled >= HOLES - 1 && mean <= 0.025 ? 2 : 1;
	}
}
