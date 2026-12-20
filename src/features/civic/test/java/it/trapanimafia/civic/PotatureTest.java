package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pruning (phase 19 [UL-35]): in winter, once a year for each street, a third of the leaves, the crown full again after twelve days. */
class PotatureTest {
	@Test
	void theCalendar() {
		assertTrue(Potature.WINTER.size() >= 4 && Potature.WINTER.size() <= 9, "December to February: " + Potature.WINTER);
		for (String street : new String[] {"Via Fardella", "Piazza Vittorio Veneto", "Viale Regina Margherita", "Via Garibaldi", "Corso Italia"}) {
			int days = 0;
			for (long d = CityCalendar.CYCLE * 3L; d < CityCalendar.CYCLE * 4L; d++) {
				if (Potature.today(street, d)) {
					days++;
					assertTrue(Potature.winter(d), "in winter");
				}
			}
			assertEquals(1, days, "once a year: " + street);
		}
	}

	@Test
	void theEffect() {
		int thin = 0;
		for (long leaf = 0; leaf < 30000; leaf++) {
			thin += Potature.thin(leaf * 7919) ? 1 : 0;
		}
		double share = thin / 30000.0;
		assertTrue(share > 0.29 && share < 0.37, "a third of the leaves: " + share);
		assertFalse(Potature.regrown(100, 105));
		assertTrue(Potature.regrown(100, 112), "full again after twelve days");
	}
}
