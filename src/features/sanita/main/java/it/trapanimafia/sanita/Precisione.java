package it.trapanimafia.sanita;

import it.trapanimafia.world.gen.CityHash;

/**
 * The steady hand of the surgeon (phase 27 [OS-20, OS-39]), as a game that shows nothing of what it stands for: a line of light goes by, one keeps a point upon it, and presses in time when a ring comes. Whatever the marks, the operation
 * goes well: they only say how well one has slept. Pure, the same on both sides.
 */
public final class Precisione {
	/** How many ticks it goes on; how many come by the edge before the point; how wide the line is, of the height of the field; how near in ticks a ring must be. */
	public static final int DURA = 560, ANTICIPO = 60, TOLLERANZA = 7;
	public static final double LARGA = 0.075;

	private Precisione() {
	}

	private static double fase(long seed, int k) {
		return Math.floorMod(CityHash.mix(seed * 31 + k * 977L), 6_283L) / 1000.0;
	}

	/** Where the line is at a tick, from 0 to 1 of the height. */
	public static double linea(long seed, double t) {
		double grow = Math.clamp(t / 90, 0, 1); // it begins straight
		return 0.5 + grow * (0.19 * Math.sin(t / 41 + fase(seed, 1)) + 0.1 * Math.sin(t / 23 + fase(seed, 2)) + 0.05 * Math.sin(t / 13 + fase(seed, 3)));
	}

	/** Whether a point is on the line. */
	public static boolean sopra(long seed, double t, double y) {
		return Math.abs(y - linea(seed, t)) <= LARGA;
	}

	/** The ticks at which a ring comes: slow, like somebody who breathes. */
	public static int[] anelli(long seed) {
		int[] out = new int[8];
		int t = 70;
		for (int k = 0; k < out.length; k++) {
			out[k] = t;
			t += 54 + (int) Math.floorMod(CityHash.mix(seed + k * 131L), 14L);
		}
		return out;
	}

	/** Which ring a press is for, or -1. */
	public static int anello(long seed, double t) {
		int[] all = anelli(seed);
		for (int k = 0; k < all.length; k++) {
			if (Math.abs(all[k] - t) <= TOLLERANZA) {
				return k;
			}
		}
		return -1;
	}

	/** The marks, from 0 to 100: how long one has been on the line, how many rings one has caught. */
	public static int voto(int on, int hits) {
		double stay = Math.clamp((on / (double) DURA - 0.25) / 0.6, 0, 1), beat = Math.clamp(hits / (double) anelli(0).length, 0, 1);
		return (int) Math.round(100 * (0.65 * stay + 0.35 * beat));
	}
}
