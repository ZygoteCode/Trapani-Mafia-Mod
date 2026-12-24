package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.pompieri.Presidi.Stato;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The posts of the fire brigade in the far towns (phase 26 [VF-32, VF-33]). */
class PresidiTest {
	/** Looks for a yard in each town without a station, and writes them; only when asked. */
	@Test
	void theYards() throws IOException {
		if (System.getenv("TRAPANI_PRESIDI") == null) {
			return;
		}
		List<String> out = Comuni.all().parallelStream().filter(c -> !c.isola() && Sedi.fisse().stream().noneMatch(s -> s.comune().equals(c.id()) && s.territorio())).map(c -> PompieriTest.cercaSede(new String[] {"presidio_" + c.id(), c.id()}, false)).toList();
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/presidi.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	@Test
	void everyFarTownHasAYard() {
		Set<String> towns = new HashSet<>();
		for (Sedi.Sede p : Presidi.tutti()) {
			assertTrue(Presidi.presidio(p) && p.territorio() && !p.mappa() && towns.add(p.comune()), p.id());
			assertEquals(p.comune(), Comuni.at(p.x(), p.z()).id());
			assertTrue(Sedi.fisse().stream().noneMatch(s -> s.comune().equals(p.comune()) && s.territorio()), p.id());
			CityRepository.Loaded data = CityRepository.over(p.x() - 90, p.z() - 90, p.x() + 90, p.z() + 90);
			assertFalse(CityTerrain.built(data.data(), data.index(), (int) p.mx(), (int) p.mz()), p.id());
			assertTrue(Math.hypot(p.bx() - p.mx(), p.bz() - p.mz()) > 3.4 && Math.hypot(p.bx() - p.mx(), p.bz() - p.mz()) < 34, p.id());
			assertEquals(2, Flotta.di(p).size());
			assertEquals(p, Sedi.di(p.id()));
		}
		for (Comuni.Profilo c : Comuni.all()) {
			assertTrue(c.isola() || towns.contains(c.id()) || Sedi.fisse().stream().anyMatch(s -> s.comune().equals(c.id()) && s.territorio()), c.id());
		}
		Set<String> plates = new HashSet<>();
		Sedi.con(Presidi.tutti()).forEach(s -> Flotta.di(s).forEach(m -> assertTrue(plates.add(m.targa()), m.targa())));
	}

	/** Every town is reached in a time one can say; with the post of Custonaci on duty help is at San Vito much sooner; and every town belongs to one station, whichever posts there are. */
	@Test
	void theTimesOfTheProvince() {
		List<Sedi.Sede> custonaci = List.of(Presidi.di("custonaci"));
		TreeMap<Integer, String> slow = new TreeMap<>();
		int better = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.isola()) {
				continue;
			}
			int now = Presidi.minuti(c, List.of()), then = Presidi.minuti(c, custonaci), all = Presidi.minuti(c, Presidi.tutti());
			assertTrue(now <= 32, c.id() + " " + now);
			assertTrue(then <= now && all <= then, c.id());
			assertTrue(all <= 9 && (Presidi.di(c.id()) == null || all <= 5), "with a post in every town nobody waits: " + c.id() + " " + all);
			better += then < now ? 1 : 0;
			slow.merge(now, c.nome(), (a, b) -> a + ", " + b);
		}
		System.out.println("  minuti dalla sede più vicina: " + slow.descendingMap());
		assertTrue(better >= 2, "Custonaci serves more than itself: " + better);
		assertTrue(Presidi.minuti(Comuni.of("san_vito_lo_capo"), custonaci) <= Presidi.minuti(Comuni.of("san_vito_lo_capo"), List.of()) - 8);
		for (List<Sedi.Sede> posts : List.of(List.<Sedi.Sede>of(), custonaci, Presidi.tutti())) {
			Sedi.presidi(posts);
			try {
				assertEquals(Sedi.fisse().size() + posts.size(), Sedi.all().size());
				int towns = 0;
				for (Sedi.Sede s : Sedi.all()) {
					towns += Sedi.zona(s).size();
				}
				assertEquals(Comuni.all().size(), towns, "with " + posts.size() + " posts");
				assertEquals(6, Centrale.sedi().size(), "the operations room is played with the stations of always");
			} finally {
				Sedi.presidi(List.of());
			}
		}
		assertEquals(9, Sedi.all().size());
	}

	/** Custonaci has its post from June to September and not in winter, from the first day of any world. */
	@Test
	void theSummerPost() {
		StatoProvincia s = StatoProvincia.nuovo(40);
		for (long day = 28; day < 56; day++) {
			int m = Tempo.mese(day);
			assertEquals(m >= 6 && m <= 9, Presidi.attivi(s, day).stream().anyMatch(p -> p.comune().equals("custonaci")), "day " + day);
		}
		assertTrue(Presidi.attivi(null, 28 + 14).stream().anyMatch(p -> p.comune().equals("custonaci")), "also before the province is known");
		// a world saved before the posts were there
		StatoProvincia old = StatoProvincia.leggi(s.scrivi().replaceAll("\"presidio\":\\{[^}]*\\},?", ""));
		assertNotNull(old);
		assertEquals(Stato.STAGIONALE, Presidi.stato(old, "custonaci"));
		assertEquals(Stato.NIENTE, Presidi.stato(old, "alcamo"));
	}

	/** Nobody gets one without need nor without money; who asks is answered after nine days, and the year after the first no it is yes. */
	@Test
	void aMayorAsks() {
		StringBuilder said = new StringBuilder();
		int given = 0, refused = 0;
		StatoProvincia last = null;
		for (long from : new long[] {40, 47, 55}) {
			StatoProvincia s = StatoProvincia.nuovo(from);
			int[] n = chiedono(s, from, said);
			given += n[0];
			refused += n[1];
			last = s;
		}
		System.out.println("  presidi chiesti, " + given + " sì e " + refused + " no:" + said);
		assertTrue(given >= 12 && refused >= 2 && given > 2 * refused, given + " " + refused);
		// and from the summer to all the year
		Presidi.Dati d = last.paesi.get("custonaci").presidio;
		assertTrue(d.stato == Stato.PERMANENTE.ordinal() || Presidi.chiede(last, "custonaci") == Stato.PERMANENTE);
		d.stato = Stato.PERMANENTE.ordinal();
		assertNull(Presidi.chiede(last, "custonaci"));
		assertEquals("tutto", Presidi.perche(last, "custonaci", 100, 300));
		assertTrue(Presidi.attivi(last, 28).stream().anyMatch(p -> p.comune().equals("custonaci")), "in January too");
	}

	/** All the towns that may ask on a day, and what they are told. */
	private static int[] chiedono(StatoProvincia s, long from, StringBuilder said) {
		int given = 0, refused = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			String why = Presidi.perche(s, c.id(), 100, from);
			if (why != null) {
				assertTrue(why.equals("sede") || why.equals("vicina"), c.id() + " " + why);
				continue;
			}
			assertEquals("cassa", Presidi.perche(s, c.id(), 3, from), "not without money");
			Presidi.domanda(s, c.id(), from);
			assertEquals("chiesto", Presidi.perche(s, c.id(), 100, from + 1));
		}
		for (long day = from + 1; day <= from + Presidi.RISPOSTA; day++) {
			Presidi.avanza(s, day);
		}
		for (Comuni.Profilo c : Comuni.all()) {
			Presidi.Dati d = s.paesi.get(c.id()).presidio;
			if (d.chiesto == from) {
				long answered = from + Presidi.RISPOSTA;
				boolean yes = d.dal == answered;
				given += yes ? 1 : 0;
				refused += yes ? 0 : 1;
				said.append(' ').append(c.id()).append(yes ? " sì" : " no").append(" (").append(Presidi.minuti(c, List.of())).append(" min, ").append(Presidi.chiamate(c.id(), answered)).append(" chiamate)");
				if (yes) {
					assertTrue(Presidi.chiamate(c.id(), answered) >= Presidi.CHIAMATE);
					assertTrue(Presidi.inaugura(s, c.id(), answered));
				} else {
					assertEquals("presto", Presidi.perche(s, c.id(), 100, answered + 1));
					long again = answered + Presidi.RIPROVA;
					if (Presidi.chiamate(c.id(), again + Presidi.RISPOSTA) >= Presidi.CHIAMATE) {
						Presidi.domanda(s, c.id(), again);
						Presidi.avanza(s, again + Presidi.RISPOSTA);
						assertEquals(again + Presidi.RISPOSTA, s.paesi.get(c.id()).presidio.dal, "the second time there are people for " + c.id());
					}
				}
			}
		}
		return new int[] {given, refused};
	}
}
