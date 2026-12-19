package it.trapanimafia.phone;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Numbers are exchanged face to face. */
class ScambioTest {
	@Test
	void faceToFace() {
		assertTrue(Scambio.near(2));
		assertTrue(Scambio.near(6));
		assertFalse(Scambio.near(6.5));
	}
}
