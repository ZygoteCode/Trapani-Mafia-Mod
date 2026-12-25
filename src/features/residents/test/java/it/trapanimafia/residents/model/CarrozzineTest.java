package it.trapanimafia.residents.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who goes about in a wheelchair (phase 19 [UL-39]): a few of every age, more of the old, always the same ones. */
class CarrozzineTest {
	@Test
	void aFewAndAlwaysTheSame() {
		int old = 0, others = 0, n = 40_000;
		for (int k = 0; k < n; k++) {
			long seed = new UUID(k * 7919L, k * 104729L).getLeastSignificantBits();
			boolean a = Carrozzine.usa(seed, 80, Profession.PENSIONATO), b = Carrozzine.usa(seed, 40, Profession.IMPIEGATO);
			assertEquals(a, Carrozzine.usa(seed, 80, Profession.PENSIONATO));
			old += a ? 1 : 0;
			others += b ? 1 : 0;
			assertFalse(Carrozzine.usa(seed, 8, Profession.STUDENTE), "the children run");
			assertFalse(Carrozzine.usa(seed, 40, Profession.PESCATORE));
		}
		assertTrue(old > n / 80 && old < n / 45, "one in sixty of the old: " + old);
		assertTrue(others > n / 380 && others < n / 210, "one in some hundreds of the others: " + others);
	}
}
