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
			if (l.departures(day).length > 0 && !l.label.startsWith("C") && !l.instead()) {
				out.add(l.label);
			}
		}
		return out;
	}

	@Test
	void theLinesOfEachDay() {
		assertEquals(29, Linee.all().size(), "eighteen of the town, ten of the towns of the province, one instead of the trains");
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
		// the first leaves at ten to seven, the second at twenty past: each as late as it happens that day
		int r1 = l.ritardo(d, 410), r2 = l.ritardo(d, 440);
		assertEquals(List.of(50 + r1, 80 + r2), l.waits(d, 6, 0, 2));
		assertEquals(0, l.next(d, 6 + (50 + r1) / 60.0 + 1e-6, 0));
		assertEquals(29 + r2 - r1, l.next(d, 6 + (51 + r1) / 60.0 + 1e-6, 0));
		assertEquals(r1, l.late(d, 6, 0), "the board says how late the first one is");
		assertEquals(-1, l.next(d, 23, 0));
		// half way round it passes later, and it is going back
		assertTrue(l.next(d, 6, l.length / 2) > 50 + 10, "half way at " + l.next(d, 6, l.length / 2));
		assertEquals("Ospedale", l.towards(0));
		assertEquals("Terminal", l.towards(l.length * 0.9));
		for (Linee.Linea any : Linee.all()) {
			assertTrue(any.minutes >= 12 && any.minutes <= 150, any.label + " goes round in " + any.minutes);
			double speed = any.length / 1000 / any.minutes * 60;
			assertTrue(speed > 8 && speed < (any.coach ? 60 : 45), any.label + " at " + speed + " km/h");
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

	@org.junit.jupiter.api.Test
	void theBusesAreLateAsItHappensAndStrikeInTheGuaranteedHours() {
		int onTime = 0, runs = 0, worst = 0;
		long strike = -1;
		for (long day = 1; day < 300; day++) {
			if (Linee.sciopero(day) && strike < 0) {
				strike = day;
			}
			for (Linee.Linea l : Linee.all().stream().filter(q -> !q.instead()).toList()) {
				int[] real = l.departures(day);
				for (int k = 1; k < real.length; k++) {
					org.junit.jupiter.api.Assertions.assertTrue(real[k] >= real[k - 1], "the departures in order");
				}
				if (!Linee.sciopero(day)) {
					org.junit.jupiter.api.Assertions.assertEquals(l.scheduled(day).length, real.length, "no run lost on an ordinary day");
				}
				for (int t : l.scheduled(day)) {
					int late = l.ritardo(day, t);
					org.junit.jupiter.api.Assertions.assertTrue(late >= 0 && late <= 11, "late " + late);
					worst = Math.max(worst, late);
					onTime += late == 0 ? 1 : 0;
					runs++;
				}
			}
		}
		System.out.printf("corse puntuali: %d su %d, il ritardo più lungo %d minuti%n", onTime, runs, worst);
		org.junit.jupiter.api.Assertions.assertTrue(onTime > runs / 2, "most runs on time");
		org.junit.jupiter.api.Assertions.assertTrue(strike > 0, "a strike now and then");
		for (Linee.Linea l : Linee.all()) {
			for (int t : l.departures(strike)) {
				int planned = t - 11;
				boolean inBand = false;
				for (int p = Math.max(0, planned); p <= t; p++) {
					inBand |= Linee.garantita(p);
				}
				org.junit.jupiter.api.Assertions.assertTrue(inBand, "a bus outside the guaranteed hours on a strike day: " + l.label + " " + t);
			}
		}
		org.junit.jupiter.api.Assertions.assertTrue(it.trapanimafia.core.CityCalendar.weekday(strike) <= 4, "strikes on weekdays");
	}
}
