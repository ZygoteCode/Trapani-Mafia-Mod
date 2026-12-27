package it.trapanimafia.ombre.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** At the wheel when one is not oneself (phase 30 [DD-16]): only harder, never better, and always still in one's hands. */
class ManiTest {
	@Test
	void whoIsWellDrivesAsAlways() {
		for (int t = 0; t < 400; t++) {
			for (float s : new float[] {-1, 0, 1}) {
				assertEquals(s, Mani.volante(s, 0, 0.03, t));
				assertEquals(s, Mani.pedale(s, 0.15, 0, t));
			}
		}
	}

	@Test
	void itWandersAndBrakesLate() {
		double sum = 0, most = 0, before = 0, jump = 0;
		int braked = 0, n = 20_000;
		for (int t = 0; t < n; t++) {
			float w = Mani.volante(0, 1, 0, t);
			sum += w;
			most = Math.max(most, Math.abs(w));
			jump = Math.max(jump, Math.abs(w - before));
			before = w;
			assertTrue(Mani.volante(1, 1, 0, t) > 0.2 && Mani.volante(-1, 0, 1, t) < -0.2, "one can still turn where one wants to go");
			braked += Mani.pedale(-1, 0, 1, t) < 0 ? 1 : 0;
			assertEquals(1, Mani.pedale(1, 1, 1, t));
			assertTrue(Mani.pedale(-1, 1, 1, t) <= 0);
		}
		assertTrue(most > 0.4 && most <= 0.45 && Math.abs(sum / n) < 0.02 && jump < 0.06, most + " " + sum / n + " " + jump);
		assertEquals(0.4, 1.0 * braked / n, 0.01, "at its worst it takes two and a half times as long to stop");
	}
}
