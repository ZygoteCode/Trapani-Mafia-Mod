package it.trapanimafia.realestate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Three make a full house. */
class CasaPienaTest {
	@Test
	void threeMakeAFullHouse() {
		assertFalse(CasaPiena.full(2));
		assertTrue(CasaPiena.full(3));
	}
}
