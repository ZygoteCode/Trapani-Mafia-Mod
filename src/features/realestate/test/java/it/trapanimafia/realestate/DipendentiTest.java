package it.trapanimafia.realestate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The employee's hours: mornings and late afternoons, not on Sunday. */
class DipendentiTest {
	@Test
	void shopHours() {
		assertTrue(Dipendenti.working(0, 10));
		assertTrue(Dipendenti.working(5, 17));
		assertFalse(Dipendenti.working(6, 10), "Sunday");
		assertFalse(Dipendenti.working(2, 14), "the controra");
		assertFalse(Dipendenti.working(2, 21));
	}
}
