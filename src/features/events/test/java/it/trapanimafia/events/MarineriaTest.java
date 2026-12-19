package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.Marineria;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fishing boats (idea 8 of the study): when they go out, what the fish costs, where it is sold, where the fishermen stand when they stop. */
class MarineriaTest {
	@Test
	void theBoatsAndThePrice() {
		int out = 0, stopped = 0, starts = 0, low = 999, high = 0;
		for (long d = 1; d <= 28 * 60; d++) {
			out += Marineria.out(d) ? 1 : 0;
			stopped += Marineria.stopped(d) ? 1 : 0;
			starts += Marineria.turn(d) == 1 ? 1 : 0;
			int price = Marineria.price(d);
			low = Math.min(low, price);
			high = Math.max(high, price);
			if (Marineria.stopped(d) || CityWeather.of(d) == CityWeather.Wind.MAESTRALE || CityCalendar.weekday(d) == 6) {
				assertFalse(Marineria.out(d), "nobody goes out on day " + d);
				assertTrue(price > 100, "and the fish is dearer: " + price);
			} else if (Marineria.out(d)) {
				assertTrue(price <= 100, "fresh fish costs less: " + price);
			}
		}
		System.out.println("In sixty years of the game: out " + out + " days, stopped " + stopped + " (" + starts + " times), prices from " + low + " to " + high);
		assertEquals(20, starts, "one year in three");
		assertEquals(60, stopped, "three days each");
		assertTrue(low >= 80 && high >= 150 && high <= 190);
		assertTrue(Marineria.fish("minecraft:cod") && Marineria.fish("trapani_mafia:sgombro") && !Marineria.fish("trapani_mafia:cuscus_pesce"));
	}

	@Test
	void theFishIsSoldOnTheQuay() {
		List<Fair.Stall> stands = Fairs.LANDING.stalls();
		System.out.println("Stands on the quay: " + stands.stream().map(s -> s.x() + "," + s.y() + "," + s.z()).toList());
		assertTrue(stands.size() >= 3, "stands: " + stands.size());
		for (Fair.Stall s : stands) {
			assertEquals("pescato", s.goods());
			assertTrue(Math.hypot(s.x() - Fairs.QUAY_X, s.z() - Fairs.QUAY_Z) < 90);
		}
		assertFalse(Fairs.LANDING.lanes().isEmpty(), "and who buys has where to stand");
	}

	@Test
	void theFishermenStandBeforeTheCapitaneria() {
		int[] s = Fermo.square();
		assertNotNull(s, "open ground before the Capitaneria");
		System.out.println("The sit-in: " + s[0] + "," + s[1] + " looking " + s[2]);
		assertTrue(Math.hypot(s[0] + 922, s[1] - 284) < 80 || Math.hypot(s[0] + 959, s[1] - 262) < 80, "near it");
	}
}
