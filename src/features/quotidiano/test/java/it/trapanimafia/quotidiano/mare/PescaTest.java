package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.quotidiano.mare.Pesca.Luogo;
import it.trapanimafia.quotidiano.mare.Pesca.Preso;
import it.trapanimafia.quotidiano.mare.Pesca.Specie;
import it.trapanimafia.quotidiano.tempo.Previsione.Mare;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What bites, where, and what goes back (phase 32 [NC3-118, NC3-119]). */
class PescaTest {
	@Test
	void everyPlaceAndEveryHourHasItsFish() {
		SplittableRandom r = new SplittableRandom(3);
		Map<String, Integer> all = new HashMap<>();
		int small = 0, n = 0;
		for (Luogo l : Luogo.values()) {
			for (int month = 1; month <= 12; month++) {
				for (int hour = 0; hour < 24; hour += 3) {
					for (int k = 0; k < 6; k++) {
						Preso p = Pesca.prende(l, hour, month, Mare.POCO_MOSSO, r);
						if (p == null) {
							continue;
						}
						n++;
						all.merge(p.specie().id(), 1, Integer::sum);
						assertTrue(p.grammi() >= p.specie().da() && p.grammi() <= p.specie().a(), p.toString());
						assertTrue(p.cm() > 5 && p.cm() < 110, p.toString());
						small += p.cm() < p.specie().misura() ? 1 : 0;
					}
				}
			}
		}
		assertTrue(n > 800, "something bites: " + n);
		assertEquals(Pesca.specie().size(), all.size(), "every species is caught sooner or later: " + all.keySet());
		assertTrue(small > n / 25 && small < n / 2, small + " of " + n + " have to go back");
	}

	@Test
	void theDayHasALimitAndTheTaleHasNone() {
		assertTrue(Pesca.ancora(0, 900));
		assertFalse(Pesca.ancora(Pesca.AL_GIORNO, 1));
		for (Specie s : Pesca.specie()) {
			assertNotNull(Pesca.di(s.id()));
			int cm = 30, before = cm;
			for (int times = 1; times < 6; times++) {
				int told = Pesca.racconto(cm, times);
				assertTrue(told >= before, "it never gets smaller");
				before = told;
			}
			assertTrue(before > cm * 1.5, "by the fifth time it has grown");
		}
	}
}
