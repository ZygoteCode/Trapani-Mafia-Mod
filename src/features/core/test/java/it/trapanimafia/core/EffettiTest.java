package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What moves and flashes on the screen has a ceiling (phase 26 [VF-50]). */
class EffettiTest {
	@Test
	void noFireGoesOverTheCeiling() {
		for (boolean few : new boolean[] {false, true}) {
			Effetti e = new Effetti();
			int all = 0, most = 0;
			for (long tick = 0; tick < 200; tick++) {
				int now = 0;
				for (int k = 0; k < 500; k++) { // five hundred flames asked for in a tick
					now += e.passa(tick, few) ? 1 : 0;
				}
				most = Math.max(most, now);
				all += now;
			}
			assertEquals(few ? Effetti.AL_TICK_POCHI : Effetti.AL_TICK, most);
			assertTrue(all > 0);
		}
		// a small fire is drawn whole, and with few effects a third of it
		Effetti e = new Effetti(), f = new Effetti();
		int whole = 0, third = 0;
		for (long tick = 0; tick < 300; tick++) {
			for (int k = 0; k < 6; k++) {
				whole += e.passa(tick, false) ? 1 : 0;
				third += f.passa(tick, true) ? 1 : 0;
			}
		}
		assertEquals(1_800, whole);
		assertEquals(600, third);
	}

	/** Never more than three flashes in a second, wherever one begins to count; with few effects the lamps never go dark together. */
	@Test
	void theBlueLamps() {
		int most = 0;
		for (float from = 0; from < 2 * Effetti.GIRO; from += 0.1f) {
			int flashes = 0;
			boolean before = Effetti.lampo(from, false, false) || Effetti.lampo(from, true, false);
			for (float t = from; t < from + 20; t += 0.05f) {
				boolean now = Effetti.lampo(t, false, false) || Effetti.lampo(t, true, false);
				flashes += now && !before ? 1 : 0;
				before = now;
			}
			most = Math.max(most, flashes);
		}
		assertTrue(most <= Effetti.LAMPI, most + " flashes in a second");
		assertTrue(most >= 2, "and still a blue light");
		int changes = 0;
		boolean left = Effetti.lampo(0, true, true);
		for (float t = 0; t < 200; t += 0.1f) {
			boolean l = Effetti.lampo(t, true, true), r = Effetti.lampo(t, false, true);
			assertTrue(l != r, "one of the two is always on");
			assertFalse(Effetti.lampo(t, true, false) && Effetti.lampo(t, false, false));
			changes += l != left ? 1 : 0;
			left = l;
		}
		assertTrue(changes <= 9, changes + " changes in ten seconds");
	}
}
