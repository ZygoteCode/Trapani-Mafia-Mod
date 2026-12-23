package it.trapanimafia.economy.shop;

import it.trapanimafia.economy.shop.Trattare.Modo;
import it.trapanimafia.economy.shop.Trattare.Stato;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Haggling, and what is written down in the exercise book (phase 22). */
class TrattareTest {
	@Test
	void neverUnderTheCost() {
		double stranger = 0, friend = 0;
		int offended = 0, n = 4_000;
		for (int k = 0; k < n; k++) {
			for (int affinity : new int[] {0, 60}) {
				Stato s = Stato.NUOVO;
				for (int ask = 0; ask < 5; ask++) {
					s = Trattare.chiede(s, Modo.values()[(k + ask) % 3], k, 30, 10, affinity);
					assertTrue(s.sconto() <= Trattare.margine(k, 30, affinity) && s.sconto() <= 30 && s.sconto() >= Trattare.OFFESA);
				}
				assertTrue(s.chiuso(), "nobody goes on for ever");
				if (affinity == 0) {
					stranger += s.sconto();
					offended += s.sconto() < 0 ? 1 : 0;
				} else {
					friend += s.sconto();
				}
			}
		}
		System.out.println("  trattare: uno sconosciuto che insiste " + stranger / n + "%, un amico " + friend / n + "%, offesi " + offended * 100 / n + "%");
		assertTrue(friend > stranger + 3 * n);
		double once = 0;
		for (int k = 0; k < n; k++) {
			once += Trattare.chiede(Stato.NUOVO, Modo.GENTILE, k, 30, 10, 0).sconto();
		}
		assertTrue(once > stranger, "asking once, politely, is better than going on: " + once / n);
	}

	@Test
	void theExerciseBook() {
		assertEquals(0, Conto.limite(10));
		assertTrue(Conto.limite(100) == 15_000 && Conto.limite(30) >= 5_000);
		assertFalse(Conto.puo(null, 200, 5, 30), "not for a stranger");
		Conto c = Conto.aggiunge(null, 7, "Il forno", 300, 30);
		c = Conto.aggiunge(c, 7, "Il forno", 450, 33);
		assertEquals(750, c.cents(), "what was taken, not a cent more");
		assertEquals(30, c.dal());
		assertFalse(c.daRicordare(35));
		assertTrue(c.daRicordare(37) && !c.ricorda().daRicordare(38));
		assertTrue(Conto.puo(c, 100, 40, 40) && !Conto.puo(c, 100, 40, 44) && !Conto.puo(c, 14_900, 40, 31));
	}
}
