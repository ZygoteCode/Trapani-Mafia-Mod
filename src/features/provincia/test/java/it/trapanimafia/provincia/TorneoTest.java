package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tournament of the towns (phase 20 [PV-28]). */
class TorneoTest {
	@Test
	void everybodyMeetsEverybody() {
		Set<String> all = new HashSet<>();
		Torneo.GIRONI.forEach(all::addAll);
		assertEquals(Comuni.all().size() - 1, all.size(), "every town but the city");
		Map<String, Integer> champions = new HashMap<>();
		int goals = 0, matches = 0, derbies = 0;
		for (long season = 0; season < 40; season++) {
			Map<String, Set<String>> met = new HashMap<>();
			for (int t = 0; t < 5; t++) {
				Set<String> playing = new HashSet<>();
				List<Torneo.Gara> round = Torneo.turno(season, t);
				assertEquals(12, round.size());
				for (Torneo.Gara g : round) {
					assertTrue(playing.add(g.casa()) && playing.add(g.ospiti()), "one match each: " + g);
					assertTrue(met.computeIfAbsent(g.casa(), k -> new HashSet<>()).add(g.ospiti()), "once against each: " + g);
					met.computeIfAbsent(g.ospiti(), k -> new HashSet<>()).add(g.casa());
					assertEquals(g.golCasa() + g.golOspiti(), g.reti().size());
					assertEquals(g.golCasa(), g.punteggio(23)[0]);
					assertEquals(0, g.punteggio(15)[0]);
					goals += g.golCasa() + g.golOspiti();
					matches++;
					derbies += g.derby() ? 1 : 0;
				}
			}
			met.values().forEach(m -> assertEquals(5, m.size()));
			Torneo.Gara last = Torneo.turno(season, 6).getFirst();
			assertTrue(last.golCasa() != last.golOspiti(), "somebody wins");
			champions.merge(Torneo.vince(last), 1, Integer::sum);
			assertEquals(6, Torneo.turno(Torneo.quando(season, 6)));
			assertEquals(season, Torneo.stagione(Torneo.quando(season, 6)));
		}
		System.out.printf("  gol a partita %.2f, derby %.0f%%, campioni diversi in 40 anni: %d%n", goals / (double) matches, 100.0 * derbies / matches, champions.size());
		assertTrue(goals / (double) matches > 1.8 && goals / (double) matches < 4.2);
		assertTrue(champions.size() >= 12 && champions.values().stream().allMatch(n -> n <= 7), champions.toString());
	}
}
