package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityWeatherTest {
	@Test
	void mostDaysAreCalmSomeHaveScirocoOrMaestrale() {
		int scirocco = 0, maestrale = 0;
		for (long day = 0; day < 2000; day++) {
			switch (CityWeather.of(day)) {
				case SCIROCCO -> scirocco++;
				case MAESTRALE -> maestrale++;
				default -> {
				}
			}
			assertEquals(CityWeather.of(day), CityWeather.of(day), "the same wind in every world");
		}
		assertTrue(scirocco > 160 && scirocco < 320, "scirocco days: " + scirocco + " of 2000");
		assertTrue(maestrale > 240 && maestrale < 440, "maestrale days: " + maestrale + " of 2000");
	}

	@Test
	void theSciroccoAfternoonLastsUntilSix() {
		long day = 0;
		while (CityWeather.of(day) != CityWeather.Wind.SCIROCCO) {
			day++;
		}
		assertTrue(CityWeather.sciroccoAfternoon(day, 15));
		assertFalse(CityWeather.sciroccoAfternoon(day, 19));
		assertFalse(CityWeather.sciroccoAfternoon(day, 10));
		CityWeather.force(day + 1, CityWeather.Wind.SCIROCCO);
		assertEquals(CityWeather.Wind.SCIROCCO, CityWeather.of(day + 1), "an administrator can force the wind of a day");
		CityWeather.force(-1, CityWeather.Wind.CALMO);
	}

	@Test
	void santAlbertoIsAHolidayTheDayBeforeTheMadonna() {
		assertTrue(CityCalendar.holiday(CityCalendar.SANT_ALBERTO_DAY));
		assertTrue(CityCalendar.holiday(CityCalendar.SANT_ALBERTO_DAY + CityCalendar.CYCLE * 3L));
		assertFalse(CityCalendar.holiday(CityCalendar.FESTA_DAY));
		assertEquals(CityCalendar.FESTA_DAY - 1, CityCalendar.SANT_ALBERTO_DAY);
	}
}
