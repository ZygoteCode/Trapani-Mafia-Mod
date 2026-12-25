package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The land register on the phone, the price of the land year by year, the varieties, the appeal against a list, what each town grows (phase 25 [IT-9, IT-15, IT-55]). */
class CatastoTest {
	@Test
	void everyTownHasItsLand() {
		Set<Varieta> seen = new HashSet<>();
		for (Comuni.Profilo c : Comuni.all()) {
			List<Particella> all = Particella.del(c.id());
			assertTrue(all.size() >= 4, c.id() + ": " + all.size());
			for (Particella p : all) {
				seen.add(p.varieta());
				assertEquals(p.coltura(), p.varieta().coltura, p.id());
				assertTrue(p.varieta() != Varieta.ZIBIBBO || c.id().equals("pantelleria"));
				assertEquals(p.coltura() == Coltura.AGRUMI || c.isola(), p.alCancello(), p.id());
				assertFalse(p.coltura() == Coltura.AGRUMI && p.come() != Particella.Come.AFFITTO);
			}
		}
		assertEquals(Varieta.values().length, seen.size(), "each grows somewhere: " + seen);
	}

	@Test
	void thePriceOfTheLand() {
		double low = 9, high = 0, step = 0;
		int same = 0, n = 0;
		for (Coltura c : Coltura.values()) {
			for (String town : List.of("trapani", "alcamo", "pantelleria", "marsala")) {
				double before = PrezzoTerra.indice(c, town, 28);
				assertEquals(before, PrezzoTerra.indice(c, town, 40), "it does not change in the middle of a year");
				for (long y = 2; y < 80; y++) {
					double now = PrezzoTerra.indice(c, town, y * 28 + 3);
					low = Math.min(low, now);
					high = Math.max(high, now);
					step = Math.max(step, Math.abs(now - before));
					same += Math.abs(now - before) < 0.005 ? 1 : 0;
					n++;
					before = now;
				}
			}
		}
		System.out.printf("  terra: da %.2f a %.2f, il salto piu' grande %.2f, anni fermi %d su %d%n", low, high, step, same, n);
		assertTrue(low >= Tabella.numero("terra.minimo") && low < 0.95 && high <= Tabella.numero("terra.massimo") && high > 1.05);
		assertTrue(step < 0.3 && same < n / 5);
		double[] years = PrezzoTerra.anni(Coltura.VITE, "alcamo", 300, 8);
		assertEquals(PrezzoTerra.indice(Coltura.VITE, "alcamo", 300), years[7]);
		assertEquals(PrezzoTerra.indice(Coltura.VITE, "alcamo", 300 - 28), years[6]);
		for (Particella p : Particella.tutte()) {
			assertEquals(0, p.valore(100) % 5_000);
			assertTrue(p.canone(100) >= 4_000 && p.canone(100) < p.valore(100) / 10, p.id());
		}
	}

	/** Who has lost a call can ask to have it counted again: not always in vain, and only when they had come near. */
	@Test
	void theAppeal() {
		int lost = 0, won = 0, far = 0;
		for (Particella p : Particella.tutte()) {
			for (long day = 28; day < 400; day += 5) {
				Affare a = Affare.bando(p, "x", "comune", day);
				int points = Affare.punti("comune", day % 2 == 0, false), place = a.posto(points);
				if (place == 1) {
					continue;
				}
				a.perso(place, points, day + Affare.GRADUATORIA);
				assertFalse(a.finito(day + Affare.GRADUATORIA + 1));
				assertTrue(a.finito(day + Affare.GRADUATORIA + Affare.RICORSO + 1), "nobody has asked: it is over");
				a.riesame = day + Affare.GRADUATORIA + 1;
				assertFalse(a.finito(a.riesame + 1));
				assertTrue(a.finito(a.riesame + Affare.RICORSO) && a.scade(a.riesame + Affare.RICORSO));
				lost++;
				won += a.sbagliata() ? 1 : 0;
				if (a.rivali()[0] - points > 3) {
					far++;
					assertFalse(a.sbagliata());
				}
			}
		}
		System.out.println("  riesami: " + won + " accolti su " + lost + ", " + far + " senza speranza");
		assertTrue(won > lost * 0.12 && won < lost * 0.45 && far > 0);
	}

	/** Each comune has at least one crop, and a price. */
	@Test
	void whatEachTownGrows() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Set<Integer> colours = new HashSet<>();
		for (Comuni.Profilo c : Comuni.all()) {
			assertFalse(ColturePaese.del(c.id()).isEmpty(), c.id());
			assertTrue(ColturePaese.del(c.id()).stream().allMatch(f -> f.quota(40) > 0), c.id());
			colours.add(ColturePaese.colore(c.id()));
			for (long day : new long[] {30, 41, 47}) {
				out.put(c.id(), Campagna.paese(c.id(), day));
				prova(out.get(c.id()));
			}
		}
		assertTrue(colours.size() >= 5, "the map has more than a colour: " + colours.size());
		out.put("provincia", Campagna.provincia());
		out.put("prima", Campagna.prima(List.of(), "trapani", 40));
		out.put("mia", Campagna.prima(List.of(new Campagna.Voce(PaginaTerre.nome(Particella.di("alcamo/0")), "podere:alcamo/0")), "alcamo", 40));
		out.values().forEach(CatastoTest::prova);
		PagineScritte.scrive("campagna", out);
	}

	@Test
	void theRegister() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Map<String, Podere> taken = new HashMap<>();
		taken.put("alcamo/1", Podere.nuovo("x", "Pina", Particella.di("alcamo/1"), Podere.PROPRIETA, 30));
		taken.put("alcamo/2", Podere.nuovo("y", "Vito", Particella.di("alcamo/2"), Podere.AFFITTO, 30));
		int longest = 0;
		for (Particella p : Particella.tutte()) {
			CityRepository.Loaded data = CityRepository.at(p.x(), p.z());
			assertNotNull(p.bordi(data), p.id() + ": the field is still on the map");
			Disegno d = Mappale.estratto(data, p, false);
			longest = Math.max(longest, d.testo().length());
			assertFalse(Disegno.legge(d.testo()).isEmpty());
			if (List.of("alcamo/0", "pantelleria/1", "marsala/4", "favignana/2").contains(p.id())) {
				out.put(p.id().replace('/', '_'), PaginaTerre.scheda(p, null, null, false, false, false, null, 40, 10, null, d));
			}
		}
		for (Comuni.Profilo c : Comuni.all()) {
			Disegno d = Mappale.paese(c, Particella.del(c.id()), taken, "x", "terre:apri:");
			longest = Math.max(longest, d.testo().length());
			System.out.println("  mappa di " + c.id() + ": " + d.testo().length() + " " + Disegno.legge(d.testo()).stream().collect(java.util.stream.Collectors.groupingBy(Disegno.Forma::tipo, java.util.stream.Collectors.counting())));
			assertEquals(Particella.del(c.id()).size(), Disegno.legge(d.testo()).stream().filter(f -> f.tipo() == 'Z').count(), c.id());
		}
		System.out.println("  il disegno piu' lungo: " + longest + " caratteri");
		assertTrue(longest < 24_000);
		out.put("terre", PaginaTerre.lista("alcamo", taken, "x", null, 40));
		Affare lost = Affare.bando(Particella.di("alcamo/3"), "x", "comune", 30);
		lost.perso(2, 5, 34);
		out.put("perso", PaginaTerre.scheda(Particella.di("alcamo/3"), null, lost, false, false, false, null, 35, 10, null, null));
		lost.riesame = 35;
		out.put("riesame", PaginaTerre.scheda(Particella.di("alcamo/3"), null, lost, false, false, false, null, 36, 10, null, null));
		out.values().forEach(CatastoTest::prova);
		PagineScritte.scrive("catasto", out);
	}

	/** The drawings themselves: what is written is what is read, and a shape is cut into rows as it should. */
	@Test
	void theDrawing() {
		Disegno d = new Disegno(40).pieno(1, 2, 3, 4, 0x123456).poligono(0xFF0000, 0, 0, 10, 0, 10, 10, 0, 10).scritta(5, 6, "a;b,c!d", 0).tocca(1, 2, 3, 4, "x:y:1");
		List<Disegno.Forma> all = Disegno.legge(d.testo());
		assertEquals(4, all.size());
		assertEquals(40, Disegno.alto(d.testo()));
		assertEquals(0x123456, all.get(0).colore());
		assertArrayEquals(new int[] {1, 2, 3, 4}, all.get(0).punti());
		assertEquals("a b c d", all.get(2).parola());
		assertEquals("x:y:1", all.get(3).parola());
		List<int[]> rows = Disegno.righe(all.get(1).punti(), 1);
		assertEquals(10, rows.size());
		assertTrue(rows.stream().allMatch(r -> r[1] == 0 && r[2] == 10));
		assertEquals(20, Disegno.righe(all.get(1).punti(), 2).size());
		assertEquals(11, Disegno.tratti(new int[] {0, 0, 10, 10}, 1).size(), "a pixel a step");
		assertEquals(1, Disegno.tratti(new int[] {3, 5, 9, 5}, 1).size());
	}

	private static void prova(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64, v.azione());
		});
		assertTrue(p.voci().size() < Pagina.MASSIMO, p.id());
	}
}
