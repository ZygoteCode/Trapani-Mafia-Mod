package it.trapanimafia.events.corrieri;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The round of a player courier of phase 19 [UL-40]: ten doors near the depot in the van's order, the pay by outcome under its ceiling, the words at the door. */
class MestiereCorriereTest {
	private static List<int[]> doors() {
		Random rng = new Random(40);
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < 400; k++) {
			out.add(new int[] {rng.nextInt(3000) - 1000, rng.nextInt(2000) - 1000});
		}
		return out;
	}

	@Test
	void tenDoorsNearTheDepotInTheOrderOfTheVan() {
		List<int[]> round = GiroGiocatore.round(doors(), 7, 0, 0);
		assertEquals(GiroGiocatore.STOPS, round.size());
		int x = 0, z = 0;
		List<int[]> left = new ArrayList<>(round);
		for (int[] stop : round) {
			assertTrue(Math.hypot(stop[0], stop[1]) <= GiroGiocatore.FAR, "near the depot");
			double here = Math.hypot(stop[0] - x, stop[1] - z);
			for (int[] other : left) {
				assertTrue(here <= Math.hypot(other[0] - x, other[1] - z) + 1e-9, "the nearest stop each time");
			}
			left.remove(stop);
			x = stop[0];
			z = stop[1];
		}
		List<int[]> again = GiroGiocatore.round(doors(), 7, 0, 0), other = GiroGiocatore.round(doors(), 8, 0, 0);
		assertEquals(round.get(0)[0], again.get(0)[0], "the same day, the same round");
		assertNotEquals(round.get(0)[0] * 10_000 + round.get(0)[1], other.get(0)[0] * 10_000 + other.get(0)[1], "another day, another");
	}

	@Test
	void thePayAndItsCeiling() {
		assertTrue(GiroGiocatore.pay(GiroCorrieri.Esito.CONSEGNATO) > GiroGiocatore.pay(GiroCorrieri.Esito.VICINO));
		assertTrue(GiroGiocatore.pay(GiroCorrieri.Esito.VICINO) > GiroGiocatore.pay(GiroCorrieri.Esito.GIACENZA));
		assertEquals(GiroGiocatore.A_MANO, GiroGiocatore.earns(GiroCorrieri.Esito.CONSEGNATO, 0));
		assertEquals(50, GiroGiocatore.earns(GiroCorrieri.Esito.CONSEGNATO, GiroGiocatore.TETTO - 50), "up to the ceiling");
		assertEquals(0, GiroGiocatore.earns(GiroCorrieri.Esito.CONSEGNATO, GiroGiocatore.TETTO), "not past it");
		assertTrue(GiroGiocatore.STOPS * GiroGiocatore.A_MANO <= GiroGiocatore.TETTO, "a whole round by hand fits in a day");
	}

	@Test
	void everyOutcomeHasItsWords() {
		for (GiroCorrieri.Esito e : GiroCorrieri.Esito.values()) {
			for (long seed = 0; seed < 6; seed++) {
				assertTrue(GiroGiocatore.reaction(e, seed).matches("trapani_mafia\\.giro\\.reazione\\.[a-z]+\\.[0-2]"));
			}
		}
	}
}
