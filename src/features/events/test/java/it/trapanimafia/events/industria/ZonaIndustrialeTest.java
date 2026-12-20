package it.trapanimafia.events.industria;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The industrial zone of phase 19 [UL-30]: the warehouses, the rents with the special economic zone, the yield of the activities. */
class ZonaIndustrialeTest {
	@Test
	void theRent() {
		assertEquals(2_700, ZonaIndustriale.rent(600), "so much a square metre");
		assertTrue(ZonaIndustriale.rent(1200) > ZonaIndustriale.rent(600));
		assertEquals(1_000, ZonaIndustriale.rent(50), "at least ten euros");
		assertEquals(Math.round(2_700 * 0.8 / 100.0) * 100, ZonaIndustriale.rent(600, 10, 12), "the special economic zone: a fifth less at first");
		assertEquals(2_700, ZonaIndustriale.rent(600, 10, 10 + ZonaIndustriale.ZES_DAYS), "then the full rent");
		assertEquals(ZonaIndustriale.rent(600) * ZonaIndustriale.DEPOSIT_DAYS, ZonaIndustriale.deposit(600));
		assertTrue(ZonaIndustriale.warehouse(300) && !ZonaIndustriale.warehouse(120));
	}

	@Test
	void theYield() {
		for (ZonaIndustriale.Attivita a : ZonaIndustriale.Attivita.values()) {
			assertEquals(0, ZonaIndustriale.income(a, 600, 6), "closed on Sunday");
			assertTrue(ZonaIndustriale.income(a, 600, 1) > ZonaIndustriale.rent(600), "a working day pays the rent and more");
			long week = ZonaIndustriale.week(a, 600);
			assertTrue(week > 0, "a week leaves something: " + a);
			assertTrue(week < ZonaIndustriale.rent(600) * 7, "but not more than a week of rent: " + a);
		}
		assertFalse(ZonaIndustriale.week(ZonaIndustriale.Attivita.DEPOSITO, 600) > ZonaIndustriale.week(ZonaIndustriale.Attivita.FRIGORIFERO, 600), "the cold store makes the most");
	}
}
