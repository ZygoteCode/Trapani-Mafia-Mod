package it.trapanimafia.core;

import java.util.SplittableRandom;

/**
 * A round without repeats (phase 16 [NC3-348]): of some things to say or to play, each comes once before any comes back, in an order that changes at every round, and never the same one twice in a row, not even
 * between one round and the next. The same for whoever has the same number. Pure.
 */
public final class Giro {
	private Giro() {
	}

	/** Which of {@code count} things is the n-th. */
	public static int di(long seed, long n, int count) {
		if (count < 2) {
			return 0;
		}
		if (count == 2) {
			return (int) Math.floorMod(n + seed, 2L);
		}
		long round = Math.floorDiv(n, (long) count);
		int[] now = ordine(seed, round, count);
		if (now[0] == ordine(seed, round - 1, count)[count - 1]) { // the last of a round is never moved by this: there are three at least
			now[0] = now[1];
			now[1] = ordine(seed, round, count)[0];
		}
		return now[(int) Math.floorMod(n, (long) count)];
	}

	private static int[] ordine(long seed, long round, int count) {
		SplittableRandom rng = new SplittableRandom(seed * 0x9E3779B97F4A7C15L ^ round * 0xBF58476D1CE4E5B9L);
		int[] all = new int[count];
		for (int k = 0; k < count; k++) {
			int at = rng.nextInt(k + 1);
			all[k] = all[at];
			all[at] = k;
		}
		return all;
	}
}
