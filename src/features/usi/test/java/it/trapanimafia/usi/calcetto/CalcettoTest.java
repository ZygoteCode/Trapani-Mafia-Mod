package it.trapanimafia.usi.calcetto;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The table football (phase 23 [NC3-116]): the ball never stops, never leaves the table, who plays better wins, and the whole table goes into a number. */
class CalcettoTest {
	private static int[] partita(long seed, double a, double b, int[] still, int[] ticks) {
		Calcetto c = new Calcetto(seed);
		Random r = new Random(seed * 31 + 7);
		int quiet = 0;
		double px = c.x, py = c.y;
		while (!c.finita() && c.tick < 24_000) {
			c.gioca(0, a, r);
			c.gioca(1, b, r);
			c.passo();
			assertTrue(c.x > -4.5 - 8 && c.x < Calcetto.LUNGO + 4.5 + 8 && c.y >= Calcetto.RAGGIO - 1e-6 && c.y <= Calcetto.LARGO - Calcetto.RAGGIO + 1e-6, "off the table: " + c.x + "," + c.y);
			assertTrue(Math.abs(c.mano[0]) <= 1 && Math.abs(c.mano[1]) <= 1);
			boolean waiting = Calcetto.vista(c.numero(), 0).attesa();
			quiet = !waiting && Math.hypot(c.x - px, c.y - py) < 0.05 ? quiet + 1 : 0;
			still[0] = Math.max(still[0], quiet);
			px = c.x;
			py = c.y;
		}
		ticks[0] += c.tick;
		return c.gol;
	}

	@Test
	void theBallNeverStopsAndTheBetterWins() {
		int[] still = {0}, ticks = {0};
		int strong = 0, equal = 0, n = 160;
		for (int k = 0; k < n; k++) {
			int[] g = partita(1000 + k, 0.85, 0.45, still, ticks);
			assertTrue(g[0] == Calcetto.GOL ^ g[1] == Calcetto.GOL, "no end: " + g[0] + "-" + g[1]);
			strong += g[0] > g[1] ? 1 : 0;
			g = partita(9000 + k, 0.6, 0.6, still, ticks);
			equal += g[0] > g[1] ? 1 : 0;
		}
		System.out.println("  calcetto: vince chi gioca meglio " + strong * 100 / n + "%, pari bravura " + equal * 100 / n + "%, partita di " + ticks[0] / (2 * n) / 20 + " secondi, palla ferma al massimo " + still[0] + " tick");
		assertTrue(still[0] <= 20, "the ball was still for " + still[0]);
		assertTrue(strong > n * 0.8, "the better wins " + strong + " of " + n);
		assertTrue(equal > n * 0.33 && equal < n * 0.67, "the two sides are not equal: " + equal + " of " + n);
		assertTrue(ticks[0] / (2 * n) > 20 * 25 && ticks[0] / (2 * n) < 20 * 60 * 6, "a match lasts " + ticks[0] / (2 * n) / 20 + " seconds");
	}

	/** Who does nothing loses, and is not left there for ever. */
	@Test
	void whoStandsStillLoses() {
		for (int k = 0; k < 20; k++) {
			Calcetto c = new Calcetto(k);
			Random r = new Random(k);
			while (!c.finita() && c.tick < 24_000) {
				c.gioca(1, 0.5, r);
				c.passo();
			}
			assertEquals(Calcetto.GOL, c.gol[1], "match " + k + " after " + c.tick);
		}
	}

	@Test
	void theTableGoesIntoANumber() {
		Calcetto c = new Calcetto(5);
		Random r = new Random(5);
		for (int k = 0; k < 3_000 && !c.finita(); k++) {
			c.gioca(0, 0.7, r);
			c.gioca(1, 0.7, r);
			c.passo();
			Calcetto.Vista v = Calcetto.vista(c.numero(), 0), w = Calcetto.vista(c.numero(), 1);
			assertEquals(Math.clamp(c.x, -4, Calcetto.LUNGO + 4), v.x(), 0.02);
			assertEquals(c.y, v.y(), 0.02);
			assertEquals(c.mano[0], v.mia(), 0.002);
			assertEquals(c.mano[1], v.sua(), 0.002);
			assertEquals(c.gol[0], v.mie());
			assertEquals(c.gol[1], v.sue());
			// the other side sees the same table turned round: their men where they are, on the left
			assertEquals(Calcetto.LUNGO - v.x(), w.x(), 1e-6);
			assertEquals(v.mie(), w.sue());
			for (int rod = 0; rod < 8; rod++) {
				double hand = Calcetto.di(rod) == 0 ? v.mia() : v.sua(), turned = Calcetto.di(7 - rod) == 0 ? w.mia() : w.sua();
				for (int m = 0; m < Calcetto.omini(rod); m++) {
					assertEquals(Calcetto.LARGO - Calcetto.omino(rod, m, hand), Calcetto.omino(7 - rod, Calcetto.omini(rod) - 1 - m, turned), 1e-6);
				}
			}
		}
	}
}
