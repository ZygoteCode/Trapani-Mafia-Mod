package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Way for the siren (phase 26 [VF-4]). */
class PrecedenzaTest {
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
