package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.usi.quartiere.Abituali.Cliente;
import it.trapanimafia.usi.quartiere.Abituali.Umore;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The day of a shopkeeper, their customers, the day of the free shops, the lists of September (phase 22 [CO-33, CO-40, CO-44, CO-47, CO-55]). */
class VitaDiBottegaTest {
	@Test
	void theDayHasItsOrder() {
		double[] hours = {9, 13, 16, 19.5};
		for (long day = 0; day < 28; day++) {
			Map<Giornata, double[]> when = new EnumMap<>(Giornata.class);
			for (double h = 0; h < 24; h += 0.02) {
				Giornata g = Giornata.di(hours, day, h, 77);
				double at = h;
				when.compute(g, (k, v) -> v == null ? new double[] {at, at} : new double[] {v[0], at});
			}
			assertEquals(9 - Giornata.PRIMA, when.get(Giornata.SPAZZA)[0], 0.03);
			assertTrue(when.get(Giornata.SPAZZA)[1] < 9 && when.get(Giornata.CASSA)[0] >= 19.5 && when.get(Giornata.CASSA)[1] < 19.9);
			int w = CityCalendar.weekday(day);
			assertEquals(w == 0 || w == 3, when.containsKey(Giornata.CONSEGNA), "the goods on Monday and Thursday");
		}
		assertEquals(Giornata.DENTRO, Giornata.di(new double[0], 3, 9, 1), "nobody sweeps before a shop that stays shut");
		assertEquals(Giornata.DENTRO, Giornata.di(hours, 3, 14.5, 1), "the controra");
	}

	@Test
	void customersPutUpWithItForAWhile() {
		Cliente patient = new Cliente(new UUID(1, 2), "A", 1, 10, 2_000, 30), hasty = new Cliente(new UUID(3, 4), "B", 1, 10, 2_000, 3);
		assertEquals(Umore.CONTENTO, Abituali.umore(patient, 125, 60));
		assertNotEquals(Umore.CONTENTO, Abituali.umore(hasty, 125, 60));
		assertEquals(Umore.ANDATO, Abituali.umore(hasty, 125, 15));
		assertEquals(Umore.CONTENTO, Abituali.umore(hasty, 90, 40), "low prices bring them back");
		assertTrue(patient.qui(1, 10.1) == (CityCalendar.weekday(1) == 1) && !patient.qui(1, 11));
	}

	@Test
	void theDayOfTheShopsIsMadeByMany() {
		CommercioLibero c = CommercioLibero.NUOVO;
		long day = 28 * 3 + CommercioLibero.GIORNO;
		assertTrue(CommercioLibero.oggi(day) && CommercioLibero.preparativi(day - 1) && !CommercioLibero.preparativi(day) && !CommercioLibero.preparativi(day - 9));
		int alone = c.indice(3, day);
		for (long ref = 1; ref <= 20; ref++) {
			c = c.locandina(ref, day - 2);
		}
		assertEquals(CommercioLibero.MASSIMO, c.locandine().size());
		for (long ref = 1; ref <= 5; ref++) {
			c = c.acquisto("io", ref, day).acquisto("io", ref, day);
		}
		assertEquals(5, c.timbri("io", day));
		assertTrue(alone < 35 && c.indice(3, day) > 70, alone + " " + c.indice(3, day));
		assertEquals(0, c.timbri("io", day + 28), "next year one begins again");
		int yes = 0;
		for (long ref = 1; ref <= 300; ref++) {
			yes += CommercioLibero.aderisce(-ref, false) ? 1 : 0;
		}
		assertTrue(yes > 70 && yes < 130, "one in three by itself: " + yes);
	}

	@Test
	void oneOfTheThreePilesIsRight() {
		Random r = new Random(5);
		for (int k = 0; k < 2_000; k++) {
			List<Scolastica.Pila> three = Scolastica.lista(r);
			assertEquals(3, new HashSet<>(three).size(), "no two alike");
			assertTrue(three.stream().allMatch(p -> p.primo() != p.secondo() && p.classe() >= 1 && p.classe() <= 3));
		}
		int days = 0;
		for (long d = 0; d < 28; d++) {
			days += Scolastica.rientro(d) ? 1 : 0;
		}
		assertTrue(days >= 1 && days <= 3, "only in September: " + days);
	}

	@Test
	void theBarberHasAPlace() {
		for (long who = 0; who < 200; who++) {
			double at = Sportelli.turno(8, who);
			assertTrue(at >= 9 && at <= 19 && !(at >= 13 && at < 16), "" + at);
			assertTrue(Sportelli.turno(10.2, who) > 10.4);
		}
		assertEquals(-1, Sportelli.turno(19.2, 5));
		for (String key : new String[] {"coraggio", "strade", "acqua", "serio", "palla", "rumore", "gola", "0", "1", "2", "3", "4", "5"}) {
			for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				assertNotEquals("trapani_mafia.sportelli.edicola." + key, ModLang.text(language, "trapani_mafia.sportelli.edicola." + key));
			}
		}
		assertEquals("coraggio", Sportelli.commento("trapani_mafia.news.special.comitato", 3));
		assertTrue(Sportelli.commento("trapani_mafia.news.7", 3).matches("[0-5]"));
	}

	@Test
	void theShoppingCentreTakesOnlyOnSundays() {
		int sundays = 0;
		for (long d = 0; d < 28; d++) {
			double old = it.trapanimafia.realestate.bottega.Periferia.fattore(-300, 200, d), far = it.trapanimafia.realestate.bottega.Periferia.fattore(1_700, 700, d);
			assertTrue(old <= 1 && old >= 0.85 && far >= 1);
			sundays += old < 1 ? 1 : 0;
			assertFalse(old < 1 && CityCalendar.weekday(d) != 6 && CityCalendar.cycleDay(d) < 24);
		}
		assertTrue(sundays >= 3 && sundays <= 9, "" + sundays);
	}
}
