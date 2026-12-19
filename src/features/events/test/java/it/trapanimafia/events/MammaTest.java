package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mother's Sunday call: in the morning, lunch at two, a little patience after. */
class MammaTest {
	@Test
	void theHoursOfSundayLunch() {
		assertTrue(Mamma.CALL < Mamma.LUNCH && Mamma.LUNCH < Mamma.GIVE_UP, "call, lunch, giving up, in this order");
		assertTrue((Mamma.LUNCH - Mamma.CALL) * 50 >= 150, "at least two and a half real minutes to get there");
	}
}
