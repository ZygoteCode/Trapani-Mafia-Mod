package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The potholes (phase 19 [UL-20]): how many, more after the rains, where, how soon the patch comes. */
class BucheStradaliTest {
	@Test
	void densityAndRain() {
		long dry = 0, wet = 0;
		while (BucheStradali.wet(dry)) {
			dry++;
		}
		while (!BucheStradali.wet(wet)) {
			wet++;
		}
		int inDry = 0, inWet = 0;
		for (int road = 0; road < 4000; road++) {
			inDry += BucheStradali.has(road, dry) ? 1 : 0;
			inWet += BucheStradali.has(road, wet) ? 1 : 0;
		}
		assertTrue(inDry > 60 && inDry < 140, "one street in forty, dry: " + inDry);
		assertTrue(inWet > inDry * 2, "more after the rains: " + inWet + " against " + inDry);
		for (int road = 0; road < 200; road++) {
			long o = BucheStradali.opens(road, 100);
			assertEquals(Math.floorDiv(100, CityCalendar.CYCLE), Math.floorDiv(o, CityCalendar.CYCLE), "in its cycle");
			double a = BucheStradali.along(road, 100);
			assertTrue(a >= 0.1 && a <= 0.9);
		}
	}

	@Test
	void thePatch() {
		for (int road = 0; road < 300; road++) {
			long p = BucheStradali.patched(road, 50, Long.MIN_VALUE);
			assertTrue(p >= 52 && p <= 71, "two days to three weeks: " + (p - 50));
			assertTrue(BucheStradali.patched(road, 50, 51) <= 53, "two days after it was told");
			assertTrue(BucheStradali.patched(road, 50, 51) <= p);
		}
	}
}
