package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NomiBloccati;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The profiles of the comuni and the map of the province (phase 20 [PV-1]): whole, with their sources, and true to the real numbers. */
class ComuniProfiliTest {
	/** The day of the cycle of a date of the year, between the days the calendar of the game has fixed. */
	private static double ciclo(int day, int month) {
		double d = (month - 1) * 30.4 + day;
		double[][] fixed = {{1, -0.5}, {46, 1}, {64, 2}, {78, 3}, {94, 7}, {110, 10}, {124, 11.4}, {166, 12.3}, {197, 14}, {220, 16}, {229, 17}, {240, 18}, {263, 19.4}, {306, 23}, {330, 24.6}, {359, 26}, {366, 27}};
		for (int i = 1; i < fixed.length; i++) {
			if (d <= fixed[i][0]) {
				return fixed[i - 1][1] + (fixed[i][1] - fixed[i - 1][1]) * (d - fixed[i - 1][0]) / (fixed[i][0] - fixed[i - 1][0]);
			}
		}
		return 27;
	}

	@Test
	void theTwentyFive() {
		List<Comuni.Profilo> all = Comuni.all();
		assertEquals(25, all.size());
		Set<String> codes = new HashSet<>();
		int people = 0;
		for (Comuni.Profilo c : all) {
			assertTrue(codes.add(c.istat()) && c.istat().matches("0810[0-2]\\d"), c.nome() + " " + c.istat());
			people += c.abitanti();
			assertTrue(c.kmq() > 5 && c.quota() >= 0 && c.quota() < 800, c.nome());
			assertTrue(c.patrono().ciclo() >= 0 && c.patrono().ciclo() < CityCalendar.CYCLE, c.nome());
			assertTrue(Math.abs(c.patrono().ciclo() - ciclo(c.patrono().giorno(), c.patrono().mese())) <= 2.5,
					"the feast of " + c.nome() + ", " + c.patrono().giorno() + "/" + c.patrono().mese() + ", on day " + c.patrono().ciclo() + " and not " + ciclo(c.patrono().giorno(), c.patrono().mese()));
			assertFalse(c.filiere().isEmpty(), "trades of " + c.nome());
			assertTrue(c.fonti().size() >= 2, "sources of " + c.nome());
			for (Comuni.Problema p : Comuni.Problema.values()) {
				assertTrue(c.problema(p) >= 0 && c.problema(p) <= 3, c.nome() + " " + p);
			}
			assertFalse(NomiBloccati.contains(c.nome() + " " + c.patrono().nome()), c.nome());
			assertTrue(Set.of("citta", "A", "B", "C").contains(c.taglia()), c.nome());
			assertTrue(c.consiglieri() % 2 == 0 && c.consiglieri() >= 10 && c.consiglieri() <= 24);
		}
		assertEquals(410_602, people, "the people of the province at the 1st of January 2026");
		assertEquals(24, Comuni.of("trapani").consiglieri(), "the council of Trapani");
	}

	@Test
	void theBordersAreTheRealOnes() {
		Mappa m = Mappa.get();
		assertEquals(25, m.confini.size());
		double total = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			Mappa.Confini b = m.confini(c.istat());
			assertNotNull(b, c.nome());
			double km2 = b.anelli().stream().mapToDouble(Mappa::area).sum() / 1e6;
			total += km2;
			assertEquals(c.kmq(), km2, c.kmq() * 0.03 + 0.3, "the area of " + c.nome());
			Comuni.Profilo here = Comuni.at(b.x(), b.z());
			assertNotNull(here, c.nome());
			assertEquals(c.id(), here.id(), "the town hall of " + c.nome() + " is in its comune");
		}
		System.out.printf("provincia: %.0f km2, %d localita', %d strade, %d stazioni%n", total, m.localita.size(), m.strade.size(), m.stazioni.size());
		assertEquals(2_470, total, 60, "the province");
		assertEquals("trapani", Comuni.at(0, 0).id(), "the origin of the city");
		assertEquals(null, Comuni.at(-9_000, -9_000), "the open sea");
		assertTrue(m.vicini("081021").contains("081008"), "Trapani and Erice share a border");
		assertTrue(m.vicini("081014").isEmpty(), "Pantelleria borders on nobody");
	}

	/** The times the studies have from a real router (OSRM, without traffic), in minutes from Trapani. */
	private static final Map<String, Integer> OSRM = Map.ofEntries(Map.entry("alcamo", 55), Map.entry("castellammare_del_golfo", 56), Map.entry("calatafimi_segesta", 43), Map.entry("vita", 43), Map.entry("salemi", 50),
			Map.entry("gibellina", 59), Map.entry("santa_ninfa", 66), Map.entry("partanna", 75), Map.entry("poggioreale", 75), Map.entry("salaparuta", 79), Map.entry("marsala", 37), Map.entry("mazara_del_vallo", 60));

	@Test
	void theRoadsTakeAsLongAsTheRealOnes() {
		Mappa m = Mappa.get();
		Comuni.Profilo home = Comuni.of("trapani");
		double worst = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			Mappa.Via v = c == home ? null : m.via(home, c, Set.of());
			if (c.isola()) {
				assertEquals(null, v, "no road to " + c.nome());
				continue;
			}
			if (c == home) {
				continue;
			}
			assertNotNull(v, "a road to " + c.nome());
			Integer real = OSRM.get(c.id());
			System.out.printf("da Trapani a %s: %.0f km, %.0f min%s per %s%n", c.nome(), v.metri() / 1000, v.minuti(), real == null ? "" : " (studio " + real + ")", v.nomi(m));
			if (real != null) {
				worst = Math.max(worst, Math.abs(v.minuti() - real) / real);
				assertEquals(real, v.minuti(), real * 0.3, "minutes to " + c.nome());
			}
		}
		System.out.printf("scarto massimo dai tempi veri: %.0f%%%n", worst * 100);
	}

	@Test
	void aClosedRoadMakesOneGoRound() {
		Mappa m = Mappa.get();
		Mappa.Via v = m.via(Comuni.of("trapani"), Comuni.of("salemi"), Set.of());
		int longest = v.strade().stream().max((a, b) -> Integer.compare(m.strade.get(a).metri(), m.strade.get(b).metri())).orElseThrow();
		Mappa.Via round = m.via(Comuni.of("trapani"), Comuni.of("salemi"), Set.of(longest));
		assertNotNull(round, "there is another way");
		assertFalse(round.strade().contains(longest));
		assertTrue(round.minuti() > v.minuti(), "and it takes longer");
	}
}
