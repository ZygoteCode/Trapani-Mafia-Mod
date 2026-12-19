package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Sundays of the granata and the waterspouts of the windy days: what the clock alone decides. */
class GranataTromboTest {
	@Test
	void aSeasonOfTheGranata() {
		int wins = 0, draws = 0, losses = 0, home = 0, matches = 0;
		for (long day = 6; day < 7 * 400; day += 7) {
			assertEquals(6, CityCalendar.weekday(day));
			if (!Granata.matchDay(day)) {
				continue;
			}
			Granata.Partita p = Granata.of(day);
			matches++;
			home += p.home() ? 1 : 0;
			switch (p.outcome()) {
				case "vittoria" -> wins++;
				case "pareggio" -> draws++;
				default -> losses++;
			}
			assertTrue(p.us() <= 5 && p.them() <= 5, "a football score");
		}
		System.out.printf("partite %d: %d vinte, %d pari, %d perse; in casa %d%n", matches, wins, draws, losses, home);
		assertTrue(wins > matches / 4 && losses > matches / 8 && draws > matches / 10, "a season with a bit of everything");
		assertTrue(Math.abs(home - matches / 2) <= matches / 8, "at home one Sunday in two");
		assertTrue(!Granata.matchDay(CityCalendar.CYCLE + 13) || CityCalendar.weekday(CityCalendar.CYCLE + 13) != 6, "no football in the summer");
	}

	@Test
	void waterspoutsOnlyWithTheWind() {
		int windy = 0, spouts = 0;
		for (long day = 1; day < 2000; day++) {
			Trombe.Tromba t = Trombe.of(day);
			if (CityWeather.of(day) == CityWeather.Wind.CALMO) {
				assertNull(t);
				continue;
			}
			windy++;
			if (t != null) {
				spouts++;
				assertTrue(t.from() >= 14.5 && t.to() <= 17.2);
				assertTrue(t.grown(t.from() + 0.5) == 1 && t.grown(t.to() + 0.01) == 0);
				assertTrue(t.cut() > t.from() && t.cut() < t.to(), "the old man cuts it before it breaks");
			}
		}
		assertTrue(spouts > windy / 6 && spouts < windy / 2, "about one windy day in four: " + spouts + " of " + windy);
		Trombe.Tromba some = null;
		for (long day = 1; some == null; day++) {
			some = Trombe.of(day);
		}
		assertNotNull(some);
		assertTrue(some.z0() < -400, "at sea, north of the walls: " + some.z0());
	}
}
