package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Who is to the right of the way steps to the right, who is to the left to the left. */
class ScansatiTest {
	@Test
	void awayFromTheLine() {
		// going north (z decreasing): a man at +x is on the right... of the driver looking north, the sign follows the cross product
		assertEquals(Scansati.side(0, -1, 1, -2), -Scansati.side(0, -1, -1, -2), "the two sides of the way are opposite");
		assertEquals(Scansati.side(1, 0, 3, 0.5), Scansati.side(1, 0, 6, 0.2), "the same side stays the same along the way");
	}
}
