package it.trapanimafia.events;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The broken pipes: on real streets, different ones from day to day. */
class GuastiTest {
	@Test
	void onRealStreetsDayAfterDay() {
		for (String s : Guasti.STREETS) {
			assertNotNull(CityRepository.get().streetMidpoint(s), s + " on the map");
		}
		assertEquals(Guasti.street(10, 0), Guasti.street(10, 0), "the same on the same day");
		Set<String> seen = new HashSet<>();
		for (long d = 0; d < 40; d++) {
			seen.add(Guasti.street(d, 0));
		}
		assertTrue(seen.size() >= 5, "different streets break: " + seen);
	}
}
