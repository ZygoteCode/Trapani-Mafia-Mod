package it.trapanimafia.vehicles.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tracks on the screen, and how a heavy vehicle lies on the ground (phase 28 [FA-44]). */
class CingoliTest {
	/** A step ahead goes through the four drawings one after the other, backwards through them, and begins again. */
	@Test
	void theTracksRun() {
		double q = Cingoli.PASSO / Cingoli.FASI;
		int before = Cingoli.fase(0.01);
		for (int k = 1; k <= 9; k++) {
			int now = Cingoli.fase(0.01 + k * q);
			assertEquals(Math.floorMod(before - 1, Cingoli.FASI), now, "ahead");
			before = now;
		}
		assertEquals(Cingoli.fase(0.02), Cingoli.fase(0.02 + Cingoli.PASSO));
		// on the spot one goes ahead and the other back; to the right it is the left one that goes ahead
		assertTrue(Cingoli.corso(0, 1, true) < 0 && Cingoli.corso(0, 1, false) > 0);
		assertEquals(5, (Cingoli.corso(5, 0.7, true) + Cingoli.corso(5, 0.7, false)) / 2, 1e-9);
		assertEquals(0, Cingoli.rinculo(-1));
		assertTrue(Cingoli.rinculo(1.5f) > 0.99 && Cingoli.rinculo(5) < Cingoli.rinculo(3) && Cingoli.rinculo(40) == 0);
	}

	/** On a step in front its nose goes up and it is half way up; on level ground nothing; never more than it can. */
	@Test
	void howItLies() {
		float[] flat = Assetto.posa(new double[] {0, 0, 0, 0}), step = Assetto.posa(new double[] {1, 1, 0, 0}), side = Assetto.posa(new double[] {0.5, 0, 0.5, 0}), wall = Assetto.posa(new double[] {9, 9, -9, -9});
		assertEquals(0, flat[0] + flat[1] + flat[2], 1e-6);
		assertTrue(step[0] > 0.1 && step[1] == 0 && Math.abs(step[2] - 0.5) < 1e-6);
		assertTrue(side[1] > 0.1 && side[0] == 0);
		assertTrue(wall[0] <= 0.5001);
	}
}
