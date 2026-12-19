package it.trapanimafia.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real calendar of Holy Week (NC-20): Easter as Meeus has it, and the cycle as it always was without the option. */
class HolyWeekTest {
	private static final ZoneId ROME = ZoneId.of("Europe/Rome");

	@AfterEach
	void back() {
		HolyWeek.follow(null, HolyWeek.Phase.NONE);
		TrapaniConfig.get().events.realHolyWeek = false;
		HolyWeek.clock(Clock.system(ROME));
	}

	private static void on(LocalDate date) {
		TrapaniConfig.get().events.realHolyWeek = true;
		HolyWeek.clock(Clock.fixed(date.atTime(12, 0).atZone(ROME).toInstant(), ROME));
	}

	@Test
	void easter() {
		// dates everybody can look up
		assertEquals(LocalDate.of(2024, 3, 31), HolyWeek.easter(2024));
		assertEquals(LocalDate.of(2025, 4, 20), HolyWeek.easter(2025));
		assertEquals(LocalDate.of(2026, 4, 5), HolyWeek.easter(2026));
		assertEquals(LocalDate.of(2027, 3, 28), HolyWeek.easter(2027));
		assertEquals(LocalDate.of(2038, 4, 25), HolyWeek.easter(2038), "the latest it can be");
		assertEquals(LocalDate.of(2285, 3, 22), HolyWeek.easter(2285), "the earliest");
		for (int y = 1900; y < 2300; y++) {
			LocalDate e = HolyWeek.easter(y);
			assertEquals(DayOfWeek.SUNDAY, e.getDayOfWeek(), "Easter " + y);
			assertFalse(e.isBefore(LocalDate.of(y, 3, 22)) || e.isAfter(LocalDate.of(y, 4, 25)), "Easter " + y);
		}
	}

	@Test
	void withoutTheOptionNothingChanges() {
		for (long d = 0; d < 60; d++) {
			assertEquals((int) (d % 28), CityCalendar.cycleDay(d));
		}
		assertEquals(HolyWeek.Phase.NONE, HolyWeek.now());
		// in the cycle the whole week is there, a day after the other
		long from = 28 * 3;
		assertEquals(HolyWeek.Phase.TUESDAY, HolyWeek.of(from + CityCalendar.MISTERI_DAY - 2));
		assertEquals(HolyWeek.Phase.WEDNESDAY, HolyWeek.of(from + CityCalendar.MISTERI_DAY - 1));
		assertEquals(HolyWeek.Phase.GOOD_FRIDAY, HolyWeek.of(from + CityCalendar.MISTERI_DAY));
		assertEquals(HolyWeek.Phase.SATURDAY, HolyWeek.of(from + CityCalendar.MISTERI_DAY + 1));
		assertEquals(HolyWeek.Phase.EASTER, HolyWeek.of(from + CityCalendar.EASTER_DAY));
		assertTrue(CityCalendar.holiday(from + CityCalendar.EASTER_DAY));
		assertEquals(HolyWeek.Phase.NONE, HolyWeek.of(from + 20));
	}

	@Test
	void withTheRealCalendar() {
		LocalDate friday = LocalDate.of(2027, 3, 26);
		on(friday);
		for (long d = 0; d < 60; d++) {
			assertEquals(CityCalendar.MISTERI_DAY, CityCalendar.cycleDay(d), "all that day is Good Friday");
			assertEquals(DailyEvents.Event.NONE, DailyEvents.of(d), "and nothing else happens");
		}
		on(friday.minusDays(1));
		assertEquals(CityCalendar.MISTERI_DAY - 1, CityCalendar.cycleDay(20), "the eve");
		on(friday.minusDays(4));
		assertEquals(HolyWeek.Phase.HOLY_WEEK, HolyWeek.now());
		on(friday.minusDays(3));
		assertEquals(HolyWeek.Phase.TUESDAY, HolyWeek.of(400), "the painting of the porters leaves");
		on(friday.minusDays(2));
		assertEquals(HolyWeek.Phase.WEDNESDAY, HolyWeek.of(3));
		on(friday.plusDays(1));
		assertEquals(HolyWeek.Phase.SATURDAY, HolyWeek.of(12));
		on(friday.plusDays(2));
		assertTrue(CityCalendar.holiday(3), "Easter is a holiday");
		on(LocalDate.of(2026, 12, 15));
		for (long d = 0; d < 60; d++) {
			assertNotEquals(CityCalendar.MISTERI_DAY, CityCalendar.cycleDay(d), "for the rest of the year the Misteri stay in church");
			if (d % 28 != 7 && d % 28 != 6) {
				assertEquals((int) (d % 28), CityCalendar.cycleDay(d), "and the other days are where they were");
			}
		}
		assertEquals(friday, HolyWeek.nextGoodFriday());
	}

	@Test
	void aClientFollowsItsServer() {
		HolyWeek.follow(true, HolyWeek.Phase.GOOD_FRIDAY);
		assertEquals(CityCalendar.MISTERI_DAY, CityCalendar.cycleDay(12));
		HolyWeek.follow(false, HolyWeek.Phase.NONE);
		assertEquals(12, CityCalendar.cycleDay(12));
	}
}
