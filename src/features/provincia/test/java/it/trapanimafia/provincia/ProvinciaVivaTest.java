package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NomiBloccati;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.NomiVeri;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The province that lives (phase 20 [PV-7, 10, 11, 12]): who runs the comuni, the elections, the Consorzio, the roads, over twenty-eight cycles. */
class ProvinciaVivaTest {
	private static final int CYCLES = 28;

	@Test
	void whoRunsAComune() {
		StatoProvincia s = StatoProvincia.nuovo(100);
		Set<String> names = new HashSet<>();
		Map<Amministrazione.Stile, Integer> ways = new HashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			Amministrazione a = Amministrazione.di(c, s.paesi.get(c.id())), again = Amministrazione.di(c, s.paesi.get(c.id()));
			assertEquals(a, again, "the same people every time");
			assertEquals(c.consiglieri(), a.consiglio().size(), c.nome());
			assertTrue(a.maggioranza() * 2 > c.consiglieri(), "the majority of " + c.nome());
			assertEquals(1, a.consiglio().stream().filter(Amministrazione.Consigliere::presidente).count());
			assertEquals(Amministrazione.Delega.values().length, a.giunta().stream().mapToInt(q -> q.deleghe().size()).sum(), "every matter has one who looks after it");
			long women = a.giunta().stream().filter(q -> q.persona().donna()).count();
			assertTrue(women >= 1 && women < a.giunta().size(), "women and men in the giunta of " + c.nome());
			assertTrue(a.stile() != Amministrazione.Stile.MARINAIO || c.costa());
			List<String> all = new java.util.ArrayList<>(List.of(a.sindaco().intero()));
			a.giunta().forEach(q -> all.add(q.persona().intero()));
			a.consiglio().forEach(q -> all.add(q.persona().intero()));
			for (String n : all) {
				assertFalse(NomiVeri.vero(n) || NomiBloccati.contains(n), n);
			}
			names.addAll(all);
			ways.merge(a.stile(), 1, Integer::sum);
			System.out.printf("sindaco di %s: %s (%d), %s, lista %s, %d seggi su %d, consenso %.0f%n", c.nome(), a.sindaco().intero(), a.sindaco().eta(), a.stile(), a.liste().get(a.listaSindaco()).nome(), a.maggioranza(),
					c.consiglieri(), s.paesi.get(c.id()).consenso);
		}
		assertTrue(names.size() > 380, "many people: " + names.size());
		assertTrue(ways.size() >= 5, "many ways of being mayor: " + ways);
	}

	@Test
	void theListsRecallNoParty() {
		for (String n : Amministrazione.NOMI_LISTE) {
			assertFalse(n.toLowerCase().matches(".*(forza|fratelli|lega|movimento|stelle|democrat|italia|azione|viva|popolo|unione|socialist|comunist|ulivo|margherita|quercia|rete|autonomi|libert|sinistra|destra|centro).*"), n);
		}
		for (Comuni.Profilo c : Comuni.all()) {
			assertEquals(Amministrazione.quanteListe(c), new HashSet<>(Amministrazione.liste(c).stream().map(Amministrazione.Lista::nome).toList()).size());
			assertEquals(Amministrazione.quanteListe(c), new HashSet<>(Amministrazione.liste(c).stream().map(Amministrazione.Lista::colore).toList()).size());
		}
	}

	@Test
	void theVote() {
		int[] seats = Elezioni.seggi(24, 1, new int[] {300, 420, 180, 100});
		assertEquals(15, seats[1], "six in ten to who wins");
		assertEquals(24, Arrays.stream(seats).sum());
		assertTrue(seats[0] >= seats[2] && seats[2] >= seats[3]);
		Set<Long> cycles = new HashSet<>();
		int[] each = new int[Elezioni.OGNI];
		for (Comuni.Profilo c : Comuni.all()) {
			long first = Elezioni.prossima(c, 0), second = Elezioni.prossima(c, first + 1);
			assertEquals((long) Elezioni.OGNI * CityCalendar.CYCLE, second - first, "every five cycles in " + c.nome());
			for (long d : new long[] {first, Elezioni.ballottaggio(first)}) {
				assertEquals(6, CityCalendar.weekday(d), "on a Sunday");
				assertTrue(CityCalendar.cycleDay(d) != c.patrono().ciclo(), "never on the feast of the patron: " + c.nome());
			}
			each[(int) (first / CityCalendar.CYCLE)]++;
			cycles.add(first);
		}
		assertTrue(Arrays.stream(each).allMatch(n -> n == 5), "five comuni a cycle: " + Arrays.toString(each));
	}

	@Test
	void theWeightedVote() {
		Map<String, Integer> w = Consorzio.pesi();
		System.out.println("pesi: " + w);
		assertTrue(w.get("marsala") > w.get("castelvetrano") && w.get("castelvetrano") > w.get("salemi") && w.get("salemi") > w.get("vita"), "the larger the comune the more a vote weighs");
		assertEquals(w.get("marsala"), w.get("alcamo"), "the same bracket, the same weight");
		double all = 0, large = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			double v = (double) w.get(c.id()) * Consorzio.elettori(c);
			all += v;
			large += Consorzio.fascia(c) == 4 ? v : 0;
		}
		assertTrue(large / all < 0.36, "no bracket weighs more than thirty-five in a hundred: " + large / all);
	}

	@Test
	void theStretchesHaveNames() {
		List<Tratte.Tratta> all = Tratte.all();
		Set<String> ids = new HashSet<>();
		int metres = 0;
		for (Tratte.Tratta t : all) {
			assertTrue(ids.add(t.id()), t.id());
			assertFalse(t.da().isEmpty(), t.id());
			assertNotNull(Comuni.of(t.comune()), t.id());
			metres += t.metri();
		}
		System.out.printf("tratte: %d, %d km, provinciali %d; per esempio %s, tra %s e %s (%s)%n", all.size(), metres / 1000, all.stream().filter(Tratte.Tratta::provinciale).count(), all.get(40).strada(), all.get(40).da(), all.get(40).a(),
				all.get(40).comune());
		assertTrue(all.size() > 200 && metres > 700_000, "the roads of the province");
	}

	@Test
	void twentyEightCycles() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<String, Integer> what = new HashMap<>();
		Map<String, Set<String>> mayors = new HashMap<>();
		int most = 0, runoffs = 0, slips = 0;
		double low = 100, high = 0;
		Mappa m = Mappa.get();
		for (long day = 1; day <= (long) CYCLES * CityCalendar.CYCLE; day++) {
			s.fino(day);
			most = Math.max(most, s.chiusure.size());
			for (StatoProvincia.Fatto f : s.fatti) {
				if (f.giorno() == day) {
					what.merge(f.tipo(), 1, Integer::sum);
					assertNotNull(Comuni.of(f.comune()), f.tipo());
				}
			}
			for (Comuni.Profilo c : Comuni.all()) {
				StatoProvincia.Paese p = s.paesi.get(c.id());
				low = Math.min(low, p.consenso);
				high = Math.max(high, p.consenso);
				for (double i : p.indici) {
					assertTrue(i >= 3 && i <= 98, c.nome());
				}
				if (day % 28 == 0) {
					Amministrazione a = Amministrazione.di(c, p);
					mayors.computeIfAbsent(c.id(), k -> new HashSet<>()).add(a.sindaco().intero());
					assertEquals(c.consiglieri(), a.consiglio().size());
				}
			}
			assertTrue(Arrays.stream(s.consorzio.casse).allMatch(v -> v >= 0), "the money never goes under");
			assertEquals(Consorzio.CONSIGLIERI, Arrays.stream(s.consorzio.seggi).sum());
			if (day % 7 == 0) {
				assertFalse(Strade.isola(s), "no town is cut off on day " + day);
				Set<Integer> shut = Strade.chiuse(s);
				Mappa.Albero today = m.albero(Comuni.of("trapani"), shut);
				for (Comuni.Profilo c : Comuni.all()) {
					if (!c.isola() && !c.id().equals("trapani")) {
						assertTrue(today.via(c).strade().stream().noneMatch(shut::contains), "no way round over a closed road");
						assertTrue(Strade.ritardo(s, c, today).minuti() >= 0);
					}
				}
			}
		}
		System.out.println("in " + CYCLES + " cicli: " + new java.util.TreeMap<>(what) + "; chiusure al piu' " + most + "; consenso da " + Math.round(low) + " a " + Math.round(high));
		mayors.forEach((c, n) -> assertTrue(n.size() >= 2 && n.size() <= 7, "mayors of " + c + ": " + n));
		assertTrue(most <= Strade.MANY && most >= 3);
		assertTrue(what.get("strada_rinvio") > 10, "the end of the works slips");
		assertTrue(what.get("ballottaggio") > 10 && what.get("eletto") > 60 && what.getOrDefault("rieletto", 0) > 15, "runoffs, new mayors and the same again");
		assertTrue(what.get("delibera_si") > 40 && what.getOrDefault("delibera_no", 0) > 2, "the assembly says yes and no");
		assertEquals(CYCLES / Consorzio.OGNI, what.get("consorzio_eletto"), 5, "the president of the Consorzio");
	}

	@Test
	void theStateIsKept() {
		StatoProvincia s = StatoProvincia.nuovo(300), t = StatoProvincia.nuovo(300);
		assertEquals(s.scrivi(), t.scrivi(), "the same province on the same day");
		StatoProvincia back = StatoProvincia.leggi(s.scrivi());
		assertNotNull(back);
		assertEquals(s.scrivi(), back.scrivi());
		s.fino(340);
		back.fino(340);
		assertEquals(s.scrivi(), back.scrivi(), "it goes on the same after it has been read again");
		System.out.println("stato: " + s.scrivi().length() + " caratteri");
		assertTrue(s.scrivi().length() < 80_000); // the packet takes up to 262,144
		assertTrue(s.scriviPerTutti().length() < s.scrivi().length(), "the players get less than what is kept");
		assertEquals(null, StatoProvincia.leggi("{}"));
		assertEquals(null, StatoProvincia.leggi("rotto"));
	}
}
