package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The feasts of the province as day trips: on which days the coach goes where, when it leaves, when it is back. */
class FesteTest {
	@Test
	void eachFeastItsDay() {
		long c = CityCalendar.CYCLE;
		assertEquals("san_vito", Feste.of(c + 12));
		assertEquals("castellammare", Feste.of(c + 15));
		assertEquals("mazara", Feste.of(c + 18));
		assertEquals("cous_cous", Feste.of(c + 19));
		assertEquals("custonaci", Feste.of(c + 27));
		assertNull(Feste.of(c + 26), "the first day of Christmas the coach does not go yet");
		assertNull(Feste.of(c + 8));
		Set<String> all = new HashSet<>();
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			String f = Feste.of(c + d);
			if (f != null) {
				all.add(f);
			}
		}
		assertEquals(new HashSet<>(Feste.PLACES), all, "every feast has its day in the cycle");
	}

	@Test
	void theCoachLeavesAndComesBack() {
		assertTrue(Feste.departs("san_vito", 8));
		assertFalse(Feste.departs("san_vito", 15));
		assertTrue(Feste.departs("mazara", 17), "the night of Mazara leaves in the afternoon");
		assertFalse(Feste.departs("mazara", 9));
		assertTrue(Feste.home("mazara") > Feste.home("san_vito"), "home later from the night feast");
	}
}
