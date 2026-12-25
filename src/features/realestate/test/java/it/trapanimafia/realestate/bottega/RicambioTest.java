package it.trapanimafia.realestate.bottega;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.bottega.Contratto.Fatto;
import it.trapanimafia.realestate.bottega.Ricambio.Stato;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shops that shut and open over the years, and those one rents (phase 22 [CO-49, CO-50]). */
class RicambioTest {
	private static final int SHOPS = 4_000;

	private static long seme(int k) {
		return CityHash.mix(k * 7_919L + 13);
	}

	private static double aperti(boolean centre, long day, double together) {
		int up = 0;
		for (int k = 0; k < SHOPS; k++) {
			up += Ricambio.di(seme(k), k % 8 != 0, centre, day, y -> together).serrandaSu() ? 1 : 0;
		}
		return up / (double) SHOPS;
	}

	@Test
	void theTownKeepsItsShopsForTwentyYears() {
		for (boolean centre : new boolean[] {true, false}) {
			for (int year = 0; year <= 20; year++) {
				double up = aperti(centre, year * 28L, 0);
				assertTrue(up > 0.82 && up < 0.95, centre + " " + year + ": " + up);
			}
			int shut = 0, open = 0;
			for (int k = 0; k < SHOPS; k++) {
				boolean before = Ricambio.di(seme(k), k % 8 != 0, centre, 280, y -> 0).serrandaSu(), after = Ricambio.di(seme(k), k % 8 != 0, centre, 308, y -> 0).serrandaSu();
				open += before ? 1 : 0;
				shut += before && !after ? 1 : 0;
			}
			double share = shut / (double) open;
			System.out.println("RICAMBIO " + (centre ? "centro" : "fuori") + ": chiude il " + Math.round(share * 1000) / 10.0 + "% in un anno; aperti dopo vent'anni " + aperti(centre, 560, 0) + ", insieme " + aperti(centre, 560, 1));
			assertTrue(share > (centre ? 0.035 : 0.022) && share < (centre ? 0.065 : 0.05), centre + " " + share);
		}
		assertTrue(aperti(true, 560, 1) > aperti(true, 560, 0) + 0.02, "together fewer give up");
	}

	@Test
	void onlyWhoWarnsShuts() {
		for (int k = 0; k < 600; k++) {
			Stato before = Ricambio.di(seme(k), true, true, 0, y -> 0);
			for (long day = 1; day < 300; day++) {
				Stato s = Ricambio.di(seme(k), true, true, day, y -> 0);
				if (before.serrandaSu() && !s.serrandaSu()) {
					assertEquals(Stato.LIQUIDA, before, "a sale before it shuts");
				} else if (!before.serrandaSu() && s.serrandaSu()) {
					assertEquals(Stato.PROSSIMO, before, "a sheet before it opens");
					assertNotEquals(Stato.APERTO, s);
				}
				before = s;
			}
		}
	}

	private static Contratto nuovo(long number, long day) {
		return new Contratto(number, "x", "1/0", PoiKind.BAR, "Bar", 1_500, day, day + Contratto.DURATA, 10_500, 0, 50, 0, 0, "", -1);
	}

	@Test
	void theLeaseGoesByItsRules() {
		assertEquals(168, Contratto.DURATA);
		assertEquals(7, Contratto.TRE_MESI);
		double fardella = Contratto.tariffa("Via Giovanbattista Fardella", false, 50, false, 3), lane = Contratto.tariffa("Via Badiella", false, 50, false, 3), town = Contratto.tariffa("Corso", true, 50, false, 3);
		assertTrue(fardella > lane && lane > town && fardella <= 14 && town >= 4);
		long rent = Contratto.canone(60, fardella);
		System.out.println("CANONE 60 m2: Fardella " + rent + ", vicolo " + Contratto.canone(60, lane) + ", paese " + Contratto.canone(60, town) + " centesimi al giorno; passaggio " + Contratto.passaggio(fardella) + " / " + Contratto.passaggio(town));
		assertTrue(rent < 5_000 * Contratto.passaggio(fardella) * 0.6, "there is something left at the end of the day");
		Contratto c = nuovo(-65, 10);
		for (int k = 0; k < Contratto.TRE_MESI; k++) {
			assertEquals(Fatto.NIENTE, c.fatto(20 + k));
			c = c.nonPagato();
		}
		assertEquals(Fatto.SFRATTO, c.fatto(28));
		assertEquals(Fatto.NIENTE, c.pagato().fatto(28));
		Contratto gone = nuovo(-65, 10).lascia(30);
		assertEquals(Fatto.NIENTE, gone.fatto(43));
		assertEquals(Fatto.FINE_MIA, gone.fatto(44));
		int no = 0;
		for (int k = 1; k <= 600; k++) {
			Contratto one = nuovo(-k, 0);
			if (one.nonRinnova()) {
				no++;
				assertEquals(Fatto.AVVISO_DISDETTA, one.fatto(one.al() - CityCalendar.CYCLE));
				assertEquals(Fatto.FINE_LOCATORE, one.fatto(one.al()));
			} else {
				assertEquals(Fatto.NIENTE, one.fatto(one.al() - CityCalendar.CYCLE));
				assertEquals(Fatto.RINNOVO, one.fatto(one.al()));
				assertEquals(2L * Contratto.DURATA, one.rinnovato().al());
			}
		}
		assertTrue(no > 60 && no < 140, "one in six: " + no);
		assertFalse(Contratto.MESTIERI.stream().anyMatch(m -> m.cent() < 50_000));
	}
}
