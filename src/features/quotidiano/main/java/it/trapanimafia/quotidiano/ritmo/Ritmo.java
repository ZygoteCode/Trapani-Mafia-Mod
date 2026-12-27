package it.trapanimafia.quotidiano.ritmo;

import java.util.Arrays;

/**
 * Something one does in time with others (phase 32 [NC3-111, NC3-112]): beats one after the other, some to be listened to and some on which one pulls; how right each pull has been. The time is the same for all those who pull together. Pure.
 */
public final class Ritmo {
	/** When the first beat is, how many ticks to the next. */
	public final long da;
	public final int passo;
	/** On which beats one has to move. */
	private final boolean[] tocca;
	/** From 0 to 1 for each beat; -1 when it has not been judged. */
	private final double[] voti;
	private final double largo;
	private int giudicate;

	/** @param within how many ticks from the beat a pull is still worth something */
	public Ritmo(long from, int step, boolean[] when, double within) {
		da = from;
		passo = step;
		tocca = when.clone();
		voti = new double[when.length];
		Arrays.fill(voti, -1);
		largo = within;
	}

	/** So many beats, one pulls on all of them. */
	public static Ritmo tutte(long from, int step, int beats, double within) {
		boolean[] all = new boolean[beats];
		Arrays.fill(all, true);
		return new Ritmo(from, step, all, within);
	}

	/** So many rounds of so many beats: one listens, and pulls on the last. */
	public static Ritmo giri(long from, int step, int rounds, int beats, double within) {
		boolean[] all = new boolean[rounds * beats];
		for (int k = 0; k < all.length; k++) {
			all[k] = k % beats == beats - 1;
		}
		return new Ritmo(from, step, all, within);
	}

	public int battute() {
		return tocca.length;
	}

	public long quando(int beat) {
		return da + (long) beat * passo;
	}

	/** The beat that sounds at this tick, or -1. */
	public int suona(long now) {
		long t = now - da;
		return t < 0 || t % passo != 0 || t / passo >= tocca.length ? -1 : (int) (t / passo);
	}

	public boolean tira(int beat) {
		return tocca[beat];
	}

	/** The next beat one has to move on, not judged yet; -1 when there is none. */
	public int prossima(long now) {
		for (int k = 0; k < tocca.length; k++) {
			if (tocca[k] && voti[k] < 0 && quando(k) + largo >= now) {
				return k;
			}
		}
		return -1;
	}

	/** One moves: how right, from 0 to 1; the beat it is for has been judged. -1 when it was for none. */
	public double muove(long now, double wide) {
		int k = prossima(now);
		if (k < 0 || quando(k) - now > passo * 0.6) {
			return -1;
		}
		double w = largo * wide, off = Math.abs(now - quando(k)), v = off >= w ? 0 : off <= w * 0.22 ? 1 : 1 - (off - w * 0.22) / (w * 0.78);
		voti[k] = v;
		giudicate++;
		return v;
	}

	/** The beats that have gone by with nobody moving: judged now. How many. */
	public int perse(long now) {
		int n = 0;
		for (int k = 0; k < tocca.length; k++) {
			if (tocca[k] && voti[k] < 0 && quando(k) + largo < now) {
				voti[k] = 0;
				giudicate++;
				n++;
			}
		}
		return n;
	}

	public boolean finito(long now) {
		return now > quando(tocca.length - 1) + largo;
	}

	/** How right one has been so far, from 0 to 1. */
	public double media() {
		double sum = 0;
		int n = 0;
		for (int k = 0; k < voti.length; k++) {
			if (tocca[k] && voti[k] >= 0) {
				sum += voti[k];
				n++;
			}
		}
		return n == 0 ? 0 : sum / n;
	}

	public int giudicate() {
		return giudicate;
	}
}
