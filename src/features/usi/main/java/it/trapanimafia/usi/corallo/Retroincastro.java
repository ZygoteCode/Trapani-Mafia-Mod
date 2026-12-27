package it.trapanimafia.usi.corallo;

import java.util.Random;

/**
 * The «retroincastro» of the coral makers of Trapani (phase 11 [20]; docs/studi/CULTURA_SICILIANA.md, 3): the beads of coral are set into a plate of gilded copper
 * from behind, each filed to the measure of its hole so that it holds without glue. Here: seven holes in a flower, each with its measure; a bead that starts too big
 * and is filed while the button is held; let go, and it goes in if it is no more than a hair too big, wobbles if it is too small. Two spare beads in the branch.
 * Pure: the client plays it and says only when the file was on the bead; the server does it all again from that, and judges what comes out (phase 32 [NC3-344]).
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
		return FILE * (0.55f + 0.45f * (float) Math.abs(StrictMath.sin(tick * 0.45))); // strict: the same to the last figure wherever it is worked out
	}

	/** What happens when the bead is let go over its hole: 1 it goes in, 0 still too big, -1 too small (lost). */
	public static int fit(float bead, float hole) {
		float d = bead - hole;
		return d > TIGHT ? 0 : d < -LOOSE ? -1 : 1;
	}

	/** A pendant while it is being made: the same at the bench and for who judges it afterwards. */
	public static final class Opera {
		public final float[] fori, errori = new float[HOLES];
		public int foro, scorta = SPARE;
		public float grano = 1;

		public Opera(long seed) {
			fori = holes(seed);
			java.util.Arrays.fill(errori, Float.NaN);
		}

		public boolean finita() {
			return foro >= HOLES;
		}

		/** A tick of the file. */
		public void lima(int tick) {
			if (!finita()) {
				grano = Math.max(0.2f, grano - filed(tick));
			}
		}

		/** One lets go over the hole: what comes of it, in the words of who teaches; nothing when the file has not touched the bead. */
		public String prova() {
			if (finita() || grano >= 0.999f) {
				return "";
			}
			int fit = fit(grano, fori[foro]);
			if (fit == 0) {
				return "grande";
			}
			if (fit < 0 && scorta > 0) {
				scorta--;
				grano = 1;
				return "piccolo";
			}
			String said = "vuoto";
			if (fit == 1) {
				errori[foro] = grano - fori[foro];
				said = Math.abs(errori[foro]) <= 0.012f ? "perfetto" : "dentro";
			}
			foro++;
			grano = 1;
			return said;
		}
	}

	/** How many times one may take up the file, at the most. */
	public static final int COLPI = 400;

	/**
	 * The same gestures made again by who judges: {@code strokes} are the ticks at which each time the file was taken up and put down, one after the other, counted from when the bench was opened.
	 *
	 * @param passed how many ticks have gone by since then: nobody can have filed for longer than they have been sitting there
	 * @return the error of each hole, or null when nobody can have worked like that
	 */
	public static float[] rifatta(long seed, int[] strokes, long passed) {
		if (strokes == null || strokes.length % 2 != 0 || strokes.length > COLPI * 2) {
			return null;
		}
		Opera o = new Opera(seed);
		int before = 0;
		for (int k = 0; k < strokes.length; k += 2) {
			int from = strokes[k], to = strokes[k + 1];
			if (from < before || to < from || to > passed) {
				return null;
			}
			for (int t = from + 1; t <= to && t - from < 400; t++) { // after so long there is nothing left of the bead
				o.lima(t);
			}
			o.prova();
			before = to;
		}
		return o.errori;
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
