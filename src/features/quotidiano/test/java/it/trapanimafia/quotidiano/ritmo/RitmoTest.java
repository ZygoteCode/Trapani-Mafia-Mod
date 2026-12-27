package it.trapanimafia.quotidiano.ritmo;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** To pull all together, on the beat (phase 32 [NC3-116, AD-24, AD-26]). */
class RitmoTest {
	/** Somebody who moves on every beat that is for them, so many ticks off it. */
	private static double prova(Ritmo r, int off, double wide) {
		for (long now = 0; !r.finito(now); now++) {
			r.perse(now);
			int k = r.prossima(now);
			if (k >= 0 && now == r.quando(k) + off) {
				assertTrue(r.muove(now, wide) >= 0);
			}
		}
		r.perse(100_000);
		return r.media();
	}

	@Test
	void exactIsOneAndLateIsLess() {
		double before = 2;
		for (int off = 0; off <= 6; off++) {
			double now = prova(Ritmo.tutte(40, 21, 12, 5), off, 1);
			assertTrue(now <= before, "to be later is worth more");
			before = now;
		}
		assertEquals(1, prova(Ritmo.tutte(40, 21, 12, 5), 0, 1), 1e-9);
		assertEquals(0, before, 1e-9);
		assertTrue(prova(Ritmo.tutte(40, 21, 12, 5), 4, 2) > prova(Ritmo.tutte(40, 21, 12, 5), 4, 1), "a wider hand forgives");
	}

	@Test
	void whoeverDoesNotMoveHasLostTheBeat() {
		Ritmo r = Ritmo.giri(0, 20, 5, 4, 5);
		assertEquals(20, r.battute());
		int lost = 0, heard = 0, mine = 0;
		for (long now = 0; !r.finito(now); now++) {
			lost += r.perse(now);
			int k = r.suona(now);
			if (k >= 0) {
				heard++;
				mine += r.tira(k) ? 1 : 0;
			}
		}
		lost += r.perse(100_000);
		assertEquals(20, heard);
		assertEquals(5, mine);
		assertEquals(5, lost);
		assertEquals(5, r.giudicate());
		assertEquals(0, r.media(), 1e-9);
	}

	/** A key pressed at random is worth little: one has to listen. */
	@Test
	void keysAtRandomAreWorthLittle() {
		SplittableRandom luck = new SplittableRandom(3);
		double sum = 0;
		for (int n = 0; n < 200; n++) {
			Ritmo r = Ritmo.tutte(30, 21, 20, 5);
			for (long now = 0; !r.finito(now); now++) {
				r.perse(now);
				if (luck.nextInt(12) == 0) {
					r.muove(now, 1);
				}
			}
			r.perse(100_000);
			sum += r.media();
		}
		System.out.printf("RITMO at random %.2f%n", sum / 200);
		assertTrue(sum / 200 < 0.45, "at random one gets " + sum / 200);
		assertFalse(Ritmo.tutte(0, 20, 3, 5).muove(-400, 1) >= 0, "long before the first beat it is for none");
	}
}
