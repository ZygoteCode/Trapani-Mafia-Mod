package it.trapanimafia.client.mesh;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How a vehicle lies on the ground under its four wheels (phase 32-bis [NC2-14]). */
class AssettoTest {
	/** Ahead on the right, ahead on the left, behind on the right, behind on the left. */
	private static float[] posa(double a, double b, double c, double d, double length, double width) {
		return Assetto.posa(new double[] {a, b, c, d}, length, width);
	}

	@Test
	void flatUphillHumpAndKerb() {
		float[] flat = posa(0, 0, 0, 0, 1.3, 0.8);
		assertEquals(0, Math.abs(flat[0]) + Math.abs(flat[1]) + Math.abs(flat[2]), 1e-6);
		// a street that climbs a quarter of a block in a block, seen from the middle of the car
		float[] up = posa(1.3 * 0.25, 1.3 * 0.25, -1.3 * 0.25, -1.3 * 0.25, 1.3, 0.8);
		assertEquals(Math.toRadians(14.04), up[0], 1e-3);
		assertEquals(0, up[1] + up[2], 1e-6);
		float[] down = posa(-1.3 * 0.25, -1.3 * 0.25, 1.3 * 0.25, 1.3 * 0.25, 1.3, 0.8);
		assertEquals(-up[0], down[0], 1e-6);
		// the front wheels on a hump: the nose goes up, and the middle by half as much
		float[] hump = posa(0.1, 0.1, 0, 0, 1.3, 0.8);
		assertTrue(hump[0] > 0.03 && hump[0] < 0.05 && Math.abs(hump[2] - 0.05) < 1e-6);
		// two wheels on the kerb, on the right: that side is up
		float[] kerb = posa(0.125, 0, 0.125, 0, 1.3, 0.8);
		assertTrue(kerb[1] > 0.07 && kerb[1] < 0.09 && kerb[0] == 0, "" + kerb[1]);
	}

	@Test
	void neverMoreThanItCan() {
		float[] wall = posa(9, 9, -9, -9, 2.1, 1.1), side = posa(5, -5, 5, -5, 2.1, 1.1);
		assertTrue(wall[0] <= 0.6001 && wall[0] > 0.5);
		assertTrue(side[1] <= 0.4001 && side[1] > 0.3);
		// a car on a lorry does not come down to the street
		float[] loaded = posa(-1, -1, -1.1, -1.1, 1.3, 0.8);
		assertEquals(0, Math.abs(loaded[0]) + Math.abs(loaded[1]) + Math.abs(loaded[2]));
		// what has two wheels stands up by itself
		assertEquals(0, posa(0.2, -0.2, 0.2, -0.2, 0.6, 0)[1]);
	}
}
