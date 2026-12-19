package it.trapanimafia.events;

import it.trapanimafia.core.DailyEvents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The heat at the controra of the summer, and the surgery that treats only who needs it. */
class CaloreAmbulatorioTest {
	@Test
	void theHeatOfTheSummerControra() {
		long summer = -1;
		for (long d = 0; d < 28 && summer < 0; d++) {
			if (DailyEvents.summer(d)) {
				summer = d;
			}
		}
		assertTrue(summer >= 0, "a summer day in the cycle");
		assertTrue(Calore.hot(summer, 14));
		assertFalse(Calore.hot(summer, 10), "the morning is bearable");
		assertFalse(Calore.hot(summer, 18), "the evening breeze");
	}

	@Test
	void careForWhoNeedsIt() {
		assertTrue(Ambulatorio.needsCare(12, 20, false), "hurt");
		assertTrue(Ambulatorio.needsCare(20, 20, true), "poisoned");
		assertFalse(Ambulatorio.needsCare(20, 20, false), "well: sent home");
	}
}
