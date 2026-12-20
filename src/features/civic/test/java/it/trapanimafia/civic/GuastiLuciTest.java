package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The street lights that fail (phase 19 [UL-33]): how often, how soon they are mended, the blackout of the summer. */
class GuastiLuciTest {
	@Test
	void howOftenAndHowSoon() {
		int failed = 0, all = 0;
		for (long lamp = 0; lamp < 400; lamp++) {
			for (long day = 0; day < 160; day++) {
				all++;
				failed += GuastiLuci.fails(lamp * 1_000_003L + 77, day) ? 1 : 0;
			}
		}
		double share = failed / (double) all;
		assertTrue(share > 0.7 / GuastiLuci.ONE_IN && share < 1.3 / GuastiLuci.ONE_IN, "about once in 160 days: " + share);
		assertEquals(12, GuastiLuci.repairDay(10, Long.MIN_VALUE), "two days later");
		assertEquals(11, GuastiLuci.repairDay(10, 10), "the day after it was told");
		assertEquals(12, GuastiLuci.repairDay(10, 11), "told late: never later than two days");
		assertEquals(GuastiLuci.fails(42, 7), GuastiLuci.fails(42, 7), "the same on the same day");
	}

	@Test
	void theBlackoutOfTheSummer() {
		int dark = 0;
		for (long day = 0; day < CityCalendar.CYCLE * 6L; day++) {
			String q = GuastiLuci.blackout(day);
			if (q == null) {
				continue;
			}
			dark++;
			int hours = GuastiLuci.blackoutHours(day);
			assertTrue(hours >= 3 && hours <= 5, "three to five hours: " + hours);
			assertTrue(GuastiLuci.BLACKOUT_FROM + hours <= 24, "over by midnight");
			assertTrue(GuastiLuci.dark(q, day, GuastiLuci.BLACKOUT_FROM + 0.5));
			assertFalse(GuastiLuci.dark(q, day, 12), "not by day");
			assertTrue(it.trapanimafia.core.DailyEvents.bathing(day), "in the summer");
		}
		assertEquals(6, dark, "once a cycle");
		assertNull(GuastiLuci.blackout(3));
		assertNotNull(GuastiLuci.blackout(GuastiLuci.BLACKOUT_DAY));
	}
}
