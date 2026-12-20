package it.trapanimafia.events.industria;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The wholesaler of fruit and vegetables of phase 19 [UL-29]: the season, the hours, the wholesale price. */
class GrossistaTest {
	@Test
	void theSeason() {
		assertTrue(Grossista.today(14).stream().anyMatch(c -> c.item().endsWith("aglio_nubia")), "the red garlic in summer");
		assertFalse(Grossista.today(2).stream().anyMatch(c -> c.item().endsWith("aglio_nubia")), "not in winter");
		assertTrue(Grossista.today(1).stream().anyMatch(c -> c.item().endsWith("olive_condite")), "the olives over the new year");
		for (int day = 0; day < 28; day++) {
			assertFalse(Grossista.today(day).isEmpty(), "something every day of the year: " + day);
		}
	}

	@Test
	void theHoursAndThePrice() {
		assertTrue(Grossista.open(0, false, 5.5) && !Grossista.open(0, false, 9.5) && !Grossista.open(6, false, 6));
		for (Grossista.Cassetta c : Grossista.CATALOGO) {
			assertTrue(Grossista.unit(c) <= 175, "the wholesale price of one: " + c.item());
		}
	}
}
