package it.trapanimafia.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The morning fog of Erice (TF-23): on top of the mountain, at dawn, not every day; never down in the city. */
class NebbiaTest {
	private static final double TOP = 62 + 750;

	@Test
	void itComesAtDawnOnTwoMorningsInThree() {
		int foggy = 0, mornings = 600;
		for (int day = 0; day < mornings; day++) {
			double dawn = Nebbia.density(6560, TOP, -2090, day * 24000.0, 0);
			foggy += dawn > 0.5 ? 1 : 0;
			assertEquals(0, Nebbia.density(6560, TOP, -2090, day * 24000.0 + 6000, 0), 1e-9, "at noon it is gone");
			assertEquals(0, Nebbia.density(6560, TOP, -2090, day * 24000.0 + 14000, 0), 1e-9, "and at night it is not there yet");
		}
		assertTrue(foggy > mornings * 0.55 && foggy < mornings * 0.78, "foggy mornings: " + foggy + " in " + mornings);
	}

	@Test
	void itStaysOnTheMountain() {
		for (int day = 0; day < 30; day++) {
			assertEquals(0, Nebbia.density(0, 68, 0, day * 24000.0, 1), 1e-9, "Trapani is clear");
			assertEquals(0, Nebbia.density(6560, 62 + 300, -2090, day * 24000.0, 1), 1e-9, "half way up the mountain too");
			assertEquals(0, Nebbia.density(0, TOP, 0, day * 24000.0, 1), 1e-9, "and the sky over the city");
		}
		assertTrue(Nebbia.density(6560, TOP, -2090, 6000, 1) > 0.7, "with the rain the cloud sits on the top at any hour");
	}

	/** Nobody sees it jump: from a tick to the next it changes by less than one part in five hundred. */
	@Test
	void itGathersAndLiftsSlowly() {
		double before = Nebbia.morning(0);
		for (int t = 1; t < 10 * 24000; t++) {
			double now = Nebbia.morning(t);
			assertTrue(Math.abs(now - before) < 0.002, "at tick " + t + ": " + before + " then " + now);
			before = now;
		}
	}
}
