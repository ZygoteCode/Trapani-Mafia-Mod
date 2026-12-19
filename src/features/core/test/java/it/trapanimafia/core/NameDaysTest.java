package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NameDaysTest {
	@Test
	void theFixedDaysOfTheTownKeepTheirPlaceInTheYear() {
		assertEquals(0, NameDays.cycleDayOf(1, 1));
		assertEquals(CityCalendar.MEMORIA_DAY, NameDays.cycleDayOf(3, 21), "21 March, day of memory");
		assertEquals(CityCalendar.SANT_ALBERTO_DAY, NameDays.cycleDayOf(8, 7), "7 August, Sant'Alberto");
		assertEquals(CityCalendar.FESTA_DAY, NameDays.cycleDayOf(8, 16), "16 August, the Madonna");
		assertEquals(CityCalendar.CYCLE - 1, NameDays.cycleDayOf(12, 31));
		int last = 0;
		for (int m = 1; m <= 12; m++) {
			for (int d = 1; d <= 28; d++) {
				int c = NameDays.cycleDayOf(m, d);
				assertTrue(c >= last && c < CityCalendar.CYCLE, "the year runs forward: " + m + "/" + d + " -> " + c);
				last = c;
			}
		}
	}

	@Test
	void giuseppeAlbertoAndVitoHaveTheirSaints() {
		assertEquals(3, NameDays.cycleDay("Giuseppe"), "19 March, two days before the day of memory");
		assertEquals(CityCalendar.SANT_ALBERTO_DAY, NameDays.cycleDay("Alberto"), "the patron's name on the patron's day");
		assertEquals(NameDays.cycleDayOf(6, 15), NameDays.cycleDay("Vito"));
		assertEquals(NameDays.cycleDay("Giuseppe"), NameDays.cycleDay("Giuseppina"), "feminine names keep the saint's day");
		assertTrue(NameDays.isNameDay("Giuseppe", 3) && NameDays.isNameDay("Giuseppe", 3 + CityCalendar.CYCLE));
		assertFalse(NameDays.isNameDay("Giuseppe", 4));
		assertTrue(NameDays.names(0).contains("Gaspare"), "the Magi at the start of the year: " + NameDays.names(0));
	}

	@Test
	void namesWithoutASaintHaveNoNameDay() {
		assertEquals(-1, NameDays.cycleDay("Gianluca"));
		assertEquals(-1, NameDays.cycleDay(null));
		assertNull(NameDays.saint("Aurora"));
		assertFalse(NameDays.isNameDay("Aurora", 0));
	}
}
