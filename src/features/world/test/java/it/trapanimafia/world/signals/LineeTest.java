package it.trapanimafia.world.signals;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The timetable of the buses: the lines of winter and of summer, of working days and of Sundays, as the company publishes them. */
class LineeTest {
	/** A day of the cycle that is neither a Sunday nor a feast, in a season. */
	private static long day(boolean summer, boolean feast) {
		for (long d = 1; d < 400; d++) {
			if (Linee.summer(d) == summer && (CityCalendar.weekday(d) == 6 || CityCalendar.holiday(d)) == feast && CityCalendar.cycleDay(d) != CityCalendar.MISTERI_DAY && CityCalendar.cycleDay(d - 1) != CityCalendar.MISTERI_DAY) {
				return d;
			}
		}
		throw new AssertionError("no such day");
	}

	private static Set<String> running(long day) {
		Set<String> out = new HashSet<>();
		for (Linee.Linea l : Linee.all()) {
			if (l.departures(day).length > 0) {
				out.add(l.label);
			}
		}
		return out;
	}

	@Test
	void theLinesOfEachDay() {
		assertEquals(18, Linee.all().size());
		assertEquals(Set.of("2", "10", "12", "21", "22", "23", "24", "25", "26", "27", "28", "30", "31N", "31R", "BIRGI"), running(day(false, false)));
		assertEquals(Set.of("2", "10", "21", "22", "23", "25", "26", "28", "30", "31N", "31R", "BIRGI"), running(day(true, false)));
		assertEquals(Set.of("2", "12", "200", "202", "BIRGI"), running(day(false, true)));
		assertEquals(Set.of("2", "200", "201", "202", "BIRGI"), running(day(true, true)));
		assertTrue(Linee.of("10").small && Linee.of("12").small && !Linee.of("23").small);
	}

	@Test
	void theyPassWhenTheyAreWritten() {
		long d = day(false, false);
		Linee.Linea l = Linee.of("23");
		// the first leaves at ten to seven, the second at twenty past
		assertEquals(List.of(50, 80), l.waits(d, 6, 0, 2));
		assertEquals(0, l.next(d, 6 + 50 / 60.0 + 1e-6, 0));
		assertEquals(29, l.next(d, 6 + 51 / 60.0 + 1e-6, 0));
		assertEquals(-1, l.next(d, 23, 0));
		// half way round it passes later, and it is going back
		assertTrue(l.next(d, 6, l.length / 2) > 50 + 10, "half way at " + l.next(d, 6, l.length / 2));
		assertEquals("Ospedale", l.towards(0));
		assertEquals("Terminal", l.towards(l.length * 0.9));
		for (Linee.Linea any : Linee.all()) {
			assertTrue(any.minutes >= 12 && any.minutes <= 150, any.label + " goes round in " + any.minutes);
			double speed = any.length / 1000 / any.minutes * 60;
			assertTrue(speed > 8 && speed < 45, any.label + " at " + speed + " km/h");
		}
	}

	@Test
	void onTheNightOfTheMisteriTheyGoOnForNothing() {
		long friday = CityCalendar.MISTERI_DAY + CityCalendar.CYCLE;
		for (String label : List.of("2", "10")) {
			Linee.Linea l = Linee.of(label);
			assertTrue(l.gratis(friday, 22) && l.gratis(friday + 1, 2) && !l.gratis(friday, 10) && !l.gratis(friday + 1, 3), label);
			int[] t = l.departures(friday);
			assertTrue(t[t.length - 1] > 26 * 60 && t[t.length - 1] <= 26 * 60 + 45, label + ": the last at " + t[t.length - 1]);
			assertTrue(l.next(friday + 1, 1.5, 0) >= 0, label + ": one after one o'clock");
			for (int i = 1; i < t.length; i++) {
				assertTrue(t[i] > t[i - 1], label);
			}
		}
		assertFalse(Linee.of("23").gratis(friday, 22));
	}

	@Test
	void whatAStopPromises() {
		long d = day(false, false);
		Linee.Linea l = Linee.of("23");
		int served = 0;
		for (Linee.Fermata f : l.stops) {
			List<Linee.Passa> here = Linee.at(f.x(), f.z(), BusStops.SERVED_WITHIN, d, 10);
			served += here.stream().anyMatch(p -> p.line() == l) ? 1 : 0;
			for (int i = 1; i < here.size(); i++) {
				assertTrue(here.get(i).minutes() >= here.get(i - 1).minutes());
			}
		}
		assertEquals(l.stops.size(), served);
		// at the terminal every line of the day leaves
		List<Linee.Passa> all = Linee.at(Linee.TERMINAL_X, Linee.TERMINAL_Z, BusStops.SERVED_WITHIN, d, 7);
		assertTrue(all.size() >= 12, "departures at seven: " + all.size());
		assertTrue(all.stream().allMatch(p -> p.way() == 0 && !p.towards().equals("Terminal")));
		// at two in the morning one can only read when the first is: the shuttle for the flight of seven
		assertTrue(Linee.at(Linee.TERMINAL_X, Linee.TERMINAL_Z, BusStops.SERVED_WITHIN, d, 2.2).isEmpty());
		assertEquals(5 * 60 + 30, Linee.first(Linee.TERMINAL_X, Linee.TERMINAL_Z, BusStops.SERVED_WITHIN, d, 2.2));
		assertNotNull(Linee.table(d));
	}
}
