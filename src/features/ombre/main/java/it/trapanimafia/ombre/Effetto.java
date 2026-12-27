package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Catalogo.Famiglia;
import it.trapanimafia.ombre.Catalogo.Sostanza;

/** What one feels in the game, and how it ends (phase 30 [DD-4]): it comes up, stays a little, goes; then one falls, for longer. Whatever it gives it takes back with interest. Pure. */
final class Effetto {
	private Effetto() {
	}

	static double liscio(double v) {
		double t = Math.clamp(v, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** How strong it is so many ticks after, 0 to 1. */
	static double sale(Sostanza s, double gone) {
		double t = gone / s.dura();
		return t <= 0 || t >= 1 ? 0 : liscio(t / 0.16) * liscio((1 - t) / 0.3);
	}

	/** How far down one is so many ticks after, 0 to 1: it begins while the rest is going, and lasts longer. */
	static double cade(Sostanza s, double gone) {
		double t = (gone - s.dura() * 0.85) / s.cade();
		return t <= 0 || t >= 1 ? 0 : liscio(t / 0.18) * liscio((1 - t) / 0.35);
	}

	/** When all of it is over, in ticks. */
	static int lungo(Sostanza s) {
		return (int) Math.ceil(s.dura() * 0.85) + s.cade();
	}

	/** By how much one walks faster or slower: {@code su} how strong it is, {@code giu} how far down one is, {@code bisogno} out of a hundred. */
	static double passo(Famiglia f, double su, double giu, double bisogno) {
		double up = switch (f) {
			case CALMA -> -0.24;
			case SVEGLIA -> 0.14;
			case VISIONE -> -0.09;
		};
		return up * su - 0.30 * giu - (bisogno >= Stato.ASTINENZA ? 0.12 : 0);
	}

	/** What is left of it from the beginning to the end, in seconds of walking: always less than nothing. */
	static double conto(Sostanza s) {
		double sum = 0;
		for (int t = 0; t < lungo(s); t += 10) {
			sum += passo(s.famiglia(), sale(s, t), cade(s, t), 0) / 2;
		}
		return sum;
	}
}
