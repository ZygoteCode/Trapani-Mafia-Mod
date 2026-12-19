package it.trapanimafia.justice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pickpockets: only in the crowds, only some of the cash. */
class BorseggiTest {
	@Test
	void onlyInTheCrowds() {
		assertTrue(Borseggi.crowded(3, 10), "Thursday market morning");
		assertTrue(Borseggi.crowded(5, 18), "Saturday walk");
		assertFalse(Borseggi.crowded(3, 15));
		assertFalse(Borseggi.crowded(0, 10), "Monday");
	}

	@Test
	void someOfTheCash() {
		assertEquals(0, Borseggi.taken(300, 7), "less than five euros: nothing worth it");
		for (long seed = -50; seed < 50; seed++) {
			long t = Borseggi.taken(100_000, seed * 7919);
			assertTrue(t >= Borseggi.MIN_CENTS && t <= Borseggi.MAX_CENTS, "between five and twenty-five euros: " + t);
		}
		assertEquals(800, Borseggi.taken(800, 2_000), "never more than the cash");
	}

	@Test
	void theCrowdedStreetsAreOnTheMap() {
		for (String street : Borseggi.STREETS) {
			org.junit.jupiter.api.Assertions.assertNotNull(it.trapanimafia.world.CityRepository.get().streetMidpoint(street), street);
		}
	}
}
