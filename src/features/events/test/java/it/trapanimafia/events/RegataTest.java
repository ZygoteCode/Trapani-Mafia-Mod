package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The regatta on its day of the cycle, never with the maestrale, watched from a real quay. */
class RegataTest {
	@Test
	void onItsDayFromARealQuay() {
		int held = 0;
		for (int cycle = 0; cycle < 20; cycle++) {
			long day = (long) cycle * CityCalendar.CYCLE + Regata.DAY;
			held += Regata.held(day) ? 1 : 0;
			assertFalse(Regata.held(day + 1), "only on its day");
		}
		assertTrue(held > 0, "held in some cycles");
		assertNotNull(CityRepository.get().streetMidpoint(Regata.QUAY), "the quay on the map");
	}
}
