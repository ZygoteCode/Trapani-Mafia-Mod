package it.trapanimafia.provincia;

import it.trapanimafia.world.gen.CityHash;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ticket of the weighbridge (phase 20 [PV-20, PV-21]). */
class ConferimentoTest {
	@Test
	void theTicket() {
		for (String id : new String[] {"vino", "olio"}) {
			Filiera f = Filiera.di(id);
			double least = 99, most = 0;
			for (int n = 0; n < 400; n++) {
				long day = 28 * 3 + n * 5L, seed = CityHash.mix(n * 31L);
				Conferimento.Bolletta b = Conferimento.Bolletta.pesa(f, day, seed, 0), spilt = Conferimento.Bolletta.pesa(f, day, seed, 40);
				assertTrue(b.netto() >= 2_300 && b.netto() <= 3_700 && b.netto() % 20 == 0, "net " + b);
				assertTrue(spilt.netto() < b.netto() * 0.62 && spilt.netto() > 0, "what fell off is not weighed");
				assertEquals(b.alChilo() * b.netto(), b.valore());
				assertTrue(b.alChilo() > f.quota(day) * 0.75 && b.alChilo() < f.quota(day) * 1.25, "the price follows the market " + b);
				least = Math.min(least, b.qualita());
				most = Math.max(most, b.qualita());
			}
			System.out.println("  " + id + ": da " + least + " a " + most);
			assertTrue(id.equals("vino") ? least > 16 && most < 25 : least > 10 && most < 21);
		}
	}

	@Test
	void theWageOfADay() {
		// ten baskets are a day: never under the sixty-odd euros of a farmhand's day, declared in the text of whoever takes one on
		assertTrue(Raccolta.A_CESTA * Raccolta.GIORNATA >= 6_500 && Raccolta.A_CESTA * Raccolta.GIORNATA <= 9_000);
	}

	@Test
	void theFourWeeksOfAugust() {
		// August has four days, July one: how far into the month tells them apart
		assertEquals(7.5, Filiera.mese(28 * 5 + 14), 1e-9);
		assertEquals(8.125, Filiera.mese(28 * 5 + 15), 1e-9);
		assertEquals(8.875, Filiera.mese(28 * 5 + 18), 1e-9);
		int grapes = 0, olives = 0;
		for (int d = 0; d < 28; d++) {
			grapes += Filiera.di("vino").raccoglie(d) ? 1 : 0;
			olives += Filiera.di("olio").raccoglie(d) ? 1 : 0;
		}
		assertTrue(grapes >= 3 && grapes <= 5 && olives >= 5 && olives <= 7, grapes + " " + olives);
	}
}
