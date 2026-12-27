package it.trapanimafia.core;

import it.trapanimafia.core.SanSilvestro.Fase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The end of the year (phase 31 [CB-5]): by the cycle, by the real date, and whoever looks for the next working day finds one. */
class SanSilvestroTest {
	private static final ZoneId ROME = ZoneId.of("Europe/Rome");

	@AfterEach
	void back() {
		TrapaniConfig.get().events.realNewYear = false;
		TrapaniConfig.get().events.realHolyWeek = false;
		SanSilvestro.follow(null, Fase.NIENTE);
		SanSilvestro.clock(Clock.system(ROME));
		HolyWeek.clock(Clock.system(ROME));
		CityCalendar.corrente(Long.MIN_VALUE);
	}

	private static void on(LocalDate date) {
		TrapaniConfig.get().events.realNewYear = true;
		SanSilvestro.clock(Clock.fixed(date.atTime(12, 0).atZone(ROME).toInstant(), ROME));
	}

	@Test
	void theDates() {
		for (int year : new int[] {2024, 2026, 2028, 2031}) { // a leap year is a year like the others
			assertEquals(Fase.NIENTE, SanSilvestro.di(LocalDate.of(year, 12, 21)));
			assertEquals(Fase.STAGIONE, SanSilvestro.di(LocalDate.of(year, 12, 22)));
			assertEquals(Fase.STAGIONE, SanSilvestro.di(LocalDate.of(year, 12, 30)));
			assertEquals(Fase.SILVESTRO, SanSilvestro.di(LocalDate.of(year, 12, 31)));
			assertEquals(Fase.PRIMO, SanSilvestro.di(LocalDate.of(year, 1, 1)));
			assertEquals(Fase.FESTE, SanSilvestro.di(LocalDate.of(year, 1, 5)));
			assertEquals(Fase.EPIFANIA, SanSilvestro.di(LocalDate.of(year, 1, 6)));
			assertEquals(Fase.NIENTE, SanSilvestro.di(LocalDate.of(year, 1, 7)));
			assertEquals(Fase.NIENTE, SanSilvestro.di(LocalDate.of(year, 2, 28)));
		}
	}

	@Test
	void byTheCycle() {
		assertEquals(Fase.NIENTE, SanSilvestro.di(0), "nobody comes into being on New Year's Day");
		assertFalse(CityCalendar.holiday(0));
		for (long day = 1; day < 200; day++) {
			int c = (int) (day % 28);
			assertEquals(c == 26 ? Fase.STAGIONE : c == 27 ? Fase.SILVESTRO : c == 0 ? Fase.PRIMO : Fase.NIENTE, SanSilvestro.di(day), "day " + day);
			assertEquals(c == 0, CityCalendar.holiday(day) && c != CityCalendar.SANT_ALBERTO_DAY && c != CityCalendar.EASTER_DAY, "the first of January is a holiday: day " + day);
			assertEquals(c >= 26 || c == 0, SanSilvestro.feste(day));
			assertEquals(c >= 26, SanSilvestro.stagione(day));
		}
		assertTrue(SanSilvestro.notte(27, 22) && SanSilvestro.notte(27, 23.99) && SanSilvestro.notte(28, 0) && SanSilvestro.notte(28, 1.99));
		assertFalse(SanSilvestro.notte(27, 21.9) || SanSilvestro.notte(28, 2) || SanSilvestro.notte(27, 0.5) || SanSilvestro.notte(28, 23) || SanSilvestro.notte(0, 0.5));
		assertEquals(-0.5, SanSilvestro.daMezzanotte(27, 23.5), 1e-9);
		assertEquals(0.25, SanSilvestro.daMezzanotte(28, 0.25), 1e-9);
		assertTrue(Double.isNaN(SanSilvestro.daMezzanotte(12, 23.5)) && Double.isNaN(SanSilvestro.daMezzanotte(28, 9)));
		// the evening of the first day, and the morning after it
		assertTrue(SanSilvestro.befana(28, 18) && SanSilvestro.befana(29, 8));
		assertFalse(SanSilvestro.befana(28, 12) || SanSilvestro.befana(29, 11) || SanSilvestro.befana(1, 8) || SanSilvestro.befana(27, 18));
	}

	@Test
	void byTheRealDate() {
		on(LocalDate.of(2026, 12, 31));
		CityCalendar.corrente(100);
		for (long day = 99; day <= 101; day++) {
			assertEquals(Fase.SILVESTRO, SanSilvestro.di(day), "all that day every midnight is the one of the year");
		}
		assertTrue(SanSilvestro.notte(100, 23) && SanSilvestro.notte(101, 1));
		assertEquals(LocalDate.of(2026, 12, 31), SanSilvestro.prossimo());
		on(LocalDate.of(2027, 1, 1));
		assertTrue(CityCalendar.holiday(100) && SanSilvestro.notte(100, 1));
		assertFalse(SanSilvestro.notte(100, 23));
		on(LocalDate.of(2027, 1, 6));
		assertTrue(SanSilvestro.befana(100, 12) && SanSilvestro.feste(100));
		on(LocalDate.of(2027, 1, 7));
		assertFalse(SanSilvestro.feste(100));
		CityCalendar.corrente(28);
		assertEquals(Fase.NIENTE, SanSilvestro.di(28), "the cycle goes by without it");
		assertFalse(CityCalendar.holiday(28));
	}

	/** Every day of the game is what today is: but not those to come, or a judge who looks for a working day would never find one, and the server with him. */
	@Test
	void somebodyLooksForAWorkingDay() {
		on(LocalDate.of(2027, 1, 1));
		CityCalendar.corrente(100);
		long day = 100;
		while (CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day)) {
			assertTrue(++day < 120, "never");
		}
		TrapaniConfig.get().events.realNewYear = false;
		TrapaniConfig.get().events.realHolyWeek = true;
		for (LocalDate feast : new LocalDate[] {LocalDate.of(2027, 3, 28), LocalDate.of(2027, 3, 26)}) { // Easter, Good Friday
			HolyWeek.clock(Clock.fixed(feast.atTime(12, 0).atZone(ROME).toInstant(), ROME));
			assertTrue(CityCalendar.holiday(100) || CityCalendar.cycleDay(100) == CityCalendar.MISTERI_DAY, "today it is so");
			day = 100;
			while (CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day) || CityCalendar.solemn(day) || CityCalendar.cycleDay(day) == CityCalendar.MISTERI_DAY) {
				assertTrue(++day < 140, "never");
			}
		}
	}

	@Test
	void aScreenFollowsItsServer() {
		SanSilvestro.follow(true, Fase.SILVESTRO);
		assertTrue(SanSilvestro.reale() && SanSilvestro.vigilia(55));
		SanSilvestro.follow(false, Fase.NIENTE);
		assertFalse(SanSilvestro.reale());
		assertTrue(SanSilvestro.vigilia(27), "by the cycle, as the server");
	}
}
