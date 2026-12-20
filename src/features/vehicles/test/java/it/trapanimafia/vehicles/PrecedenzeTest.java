package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Right of way: two ways that cross just ahead, not those that run side by side or meet head on, nor a crossing far away or behind. */
class PrecedenzeTest {
	@Test
	void waysThatCrossJustAhead() {
		// going north (0, -1); the other eight blocks ahead and five to the right (east), going west
		assertTrue(PathDriver.crosses(0, -1, 5, -8, -1, 0), "a crossing just ahead");
		// the other going east, away from the meeting point
		assertFalse(PathDriver.crosses(0, -1, 5, -8, 1, 0), "it goes away");
		// side by side, the same way
		assertFalse(PathDriver.crosses(0, -1, 3, 0, 0, -1), "parallel");
		// head on
		assertFalse(PathDriver.crosses(0, -1, 0, -9, 0, 1), "head on is not a crossing");
		// the crossing far ahead
		assertFalse(PathDriver.crosses(0, -1, 5, -30, -1, 0), "too far");
		// the crossing behind
		assertFalse(PathDriver.crosses(0, -1, 5, 6, -1, 0), "behind");
	}

	@Test
	void whoComesFromTheRightIsOnTheRight() {
		// heading north, the right is east: a vehicle at +x is on the right
		double fx = 0, fz = -1, rx = -fz, rz = fx;
		assertTrue(5 * rx + -8 * rz > 0, "east is on the right of who goes north");
		// and for the other, coming from the east going west, the first one (at -5, +8 from it) is on its left
		double gx = -1, gz = 0, ox = -gz, oz = gx;
		assertFalse(-5 * ox + 8 * oz > 0, "the first is on its left: it does not wait");
	}
}
