package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The calendar of the collection: a fraction a day, every fraction every week, nothing on Sunday, the holiday recovered, the bins out and taken in order. */
class RifiutiCalendarioTest {
	@Test
	void everyQuarterEveryWeek() {
		assertEquals(12, RifiutiCalendario.quarters().size(), "every quarter of the town");
		for (String q : RifiutiCalendario.quarters()) {
			Set<String> week = new HashSet<>();
			int sundays = 0;
			for (long day = 0; day < 7 * 4; day++) {
				String f = RifiutiCalendario.fraction(q, day);
				if (CityCalendar.weekday(day) == 6) {
					assertTrue(f == null || CityCalendar.holiday(day - 1), q + ": nothing on Sunday");
					sundays++;
				} else if (!CityCalendar.holiday(day) && f != null) {
					assertTrue(RifiutiCalendario.FRACTIONS.contains(f), f);
					week.add(f);
				}
			}
			assertEquals(Set.copyOf(RifiutiCalendario.FRACTIONS), week, q + ": every fraction goes out");
			assertEquals(4, sundays);
		}
		assertTrue(RifiutiCalendario.evening("CENTRO"), "the old town collects in the evening");
		assertFalse(RifiutiCalendario.evening("BORGO"));
		assertEquals("marrone", RifiutiCalendario.colour("umido"));
	}

	@Test
	void theHolidayIsRecovered() {
		for (long day = 1; day < 28 * 12; day++) {
			if (CityCalendar.holiday(day)) {
				assertNull(RifiutiCalendario.fraction("BORGO", day), "skipped on the holiday");
				return;
			}
		}
	}

	@Test
	void outThenTaken() {
		long out = 3;
		// the dawn quarters: out from eight, still there at night, taken from five to nine of the next day
		assertFalse(RifiutiCalendario.standing("BORGO", out, out, 19));
		assertTrue(RifiutiCalendario.standing("BORGO", out, out, 22));
		assertTrue(RifiutiCalendario.standing("BORGO", out, out + 1, 3));
		assertFalse(RifiutiCalendario.collecting("BORGO", out, out + 1, 3));
		assertTrue(RifiutiCalendario.collecting("BORGO", out, out + 1, 6));
		// the old town: out at eight, taken from nine to eleven that same evening
		assertTrue(RifiutiCalendario.standing("CENTRO", out, out, 20.5));
		assertTrue(RifiutiCalendario.collecting("CENTRO", out, out, 21.5));
		assertFalse(RifiutiCalendario.collecting("CENTRO", out, out + 1, 6));
	}
}
