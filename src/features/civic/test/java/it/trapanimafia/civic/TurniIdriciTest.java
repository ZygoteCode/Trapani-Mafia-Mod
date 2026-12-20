package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The water by turns (phase 19 [UL-5, UL-8]): every quarter covered, the phases and their length, never more than 36 hours without water. */
class TurniIdriciTest {
	@Test
	void everyQuarterHasItsGroup() {
		assertEquals(12, TurniIdrici.quarters().size(), "the twelve quarters of the census");
		assertEquals("A", TurniIdrici.group("CENTRO"), "the old town first");
		assertEquals("B", TurniIdrici.group("FONTANELLE_MILO"));
	}

	@Test
	void everyOtherYearEightDays() {
		int crises = 0;
		for (long day = 0; day < CityCalendar.CYCLE * 8L; day++) {
			if (TurniIdrici.start(day) == day) {
				crises++;
				assertEquals(TurniIdrici.Fase.ALLERTA, TurniIdrici.fase(day));
				assertEquals(TurniIdrici.Fase.TURNI, TurniIdrici.fase(day + TurniIdrici.ALERT));
				assertEquals(TurniIdrici.Fase.RIENTRO, TurniIdrici.fase(day + TurniIdrici.ALERT + TurniIdrici.TURNS));
				assertEquals(TurniIdrici.Fase.NESSUNA, TurniIdrici.fase(day + TurniIdrici.ALERT + TurniIdrici.TURNS + TurniIdrici.RETURN));
				assertEquals(TurniIdrici.Fase.NESSUNA, TurniIdrici.fase(day - 1));
				int length = TurniIdrici.ALERT + TurniIdrici.TURNS + TurniIdrici.RETURN;
				assertTrue(length >= 8 && length <= 12, "eight to twelve days: " + length);
			}
		}
		assertEquals(4, crises, "one every two cycles");
		assertEquals(TurniIdrici.Fase.NESSUNA, TurniIdrici.fase(TurniIdrici.START), "never in the first cycle of a world");
	}

	@Test
	void neverMoreThanThirtySixHoursDry() {
		long crisis = CityCalendar.CYCLE + TurniIdrici.START;
		for (String q : TurniIdrici.quarters()) {
			int dry = TurniIdrici.longestDry(q, crisis);
			assertTrue(dry > 0 && dry <= 36, q + " dry for " + dry + " hours");
			boolean some = false, none = false;
			for (int k = 0; k < TurniIdrici.TURNS; k++) {
				boolean w = TurniIdrici.dayWithWater(q, crisis + TurniIdrici.ALERT + k);
				some |= w;
				none |= !w;
			}
			assertTrue(some && none, q + ": days with water and days without");
		}
		long first = crisis + TurniIdrici.ALERT;
		assertTrue(TurniIdrici.acqua("CENTRO", first, 10), "the old town on the first day of the turns");
		assertFalse(TurniIdrici.acqua("VILLA_ROSINA", first, 10));
		assertTrue(TurniIdrici.acqua("VILLA_ROSINA", first + 1, 10), "the new town the day after");
		assertFalse(TurniIdrici.acqua("CENTRO", first, 23), "not at night");
		assertTrue(TurniIdrici.acqua("CONTRADE", 3, 3), "outside the crisis always");
	}
}
