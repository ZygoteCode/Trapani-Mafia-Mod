package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Way for the siren (phase 26 [VF-4]). */
class PrecedenzaTest {
	@Test
	void theyDrawAsideAsFarAsTheStreetAllows() {
		assertTrue(TrafficDirector.spazio(5, 2.4, 1.8) > 0.9, "a wide street");
		assertTrue(TrafficDirector.spazio(2.6, 1.4, 1.8) < 0.2, "a narrow one: no room, it only stops");
		for (double half = 1.5; half < 9; half += 0.25) {
			double d = TrafficDirector.spazio(half, Math.min(1.6, half / 2), 1.8);
			assertTrue(d >= 0 && d <= 1);
			assertTrue(d == 0 || Math.min(1.6, half / 2) + d + 0.9 <= half, "never on the pavement");
		}
	}

	@Test
	void whoIsBeforeItAndGoesTheSameWay() {
		// yaw 0 looks at +z
		assertTrue(Precedenza.davanti(0, 0, 20, 5));
		assertFalse(Precedenza.davanti(0, 0, -20, 0), "behind it");
		assertFalse(Precedenza.davanti(0, 3, 20, 180), "who comes the other way goes on");
		assertFalse(Precedenza.davanti(0, 12, 20, 0), "in another street");
		assertFalse(Precedenza.davanti(0, 0, 80, 0), "too far to hear");
		assertTrue(Precedenza.davanti(90, -20, 1, 100), "yaw 90 looks at -x");
	}
}
