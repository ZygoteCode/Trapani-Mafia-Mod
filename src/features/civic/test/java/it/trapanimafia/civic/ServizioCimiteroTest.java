package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cemetery as a service (phase 19 [UL-32]): the hours, the two days of the Dead, the offices. */
class ServizioCimiteroTest {
	private static final long MORTI = CityCalendar.CYCLE * 2L + CityCalendar.MORTI_DAY;

	@Test
	void theHours() {
		long plain = MORTI - 8;
		assertFalse(ServizioCimitero.special(plain));
		assertFalse(ServizioCimitero.open(plain, 7.2), "not before half past seven");
		assertTrue(ServizioCimitero.open(plain, 7.6));
		assertTrue(ServizioCimitero.open(plain, 16.9));
		assertFalse(ServizioCimitero.open(plain, 17), "closed at five");
		assertTrue(ServizioCimitero.closing(16.8));
		assertFalse(ServizioCimitero.closing(16.5));
	}

	@Test
	void theDaysOfTheDead() {
		assertTrue(ServizioCimitero.special(MORTI), "the Dead");
		assertTrue(ServizioCimitero.special(MORTI - 1), "All Saints");
		assertFalse(ServizioCimitero.special(MORTI + 1));
		assertEquals(7, ServizioCimitero.opens(MORTI), 1e-9, "from seven on the days of the Dead");
		assertTrue(ServizioCimitero.open(MORTI, 7.2));
		for (long d = MORTI - 3; d <= MORTI; d++) {
			assertFalse(ServizioCimitero.office(d, 10), "the offices closed to the public before the Dead");
		}
		long monday = MORTI + 7 - Math.floorMod(MORTI, 7L);
		assertTrue(ServizioCimitero.office(monday, 10) || CityCalendar.holiday(monday));
		assertFalse(ServizioCimitero.office(monday, 15), "in the morning only");
	}
}
