package it.trapanimafia.sanita;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.sanita.QualitaCibo.Stato;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The people a province looks after every day (phase 27 [OS-17, OS-29…OS-33]): how many, when, of what; the food that spoils; the odds of the sea. */
class CasiTest {
	private static final int DAYS = 28 * 60;

	/** Who runs a server chooses how many fall ill: nobody, the usual, twice as many. */
	@Test
	void howManyIsForTheOwnerToSay() {
		it.trapanimafia.core.TrapaniConfig.Health health = it.trapanimafia.core.TrapaniConfig.get().health;
		int usual = health.casesPercent;
		try {
			int[] many = new int[3];
			for (int k = 0; k < 3; k++) {
				health.casesPercent = k * 100;
				for (long day = 1; day < 60; day++) {
					many[k] += GeneratoreCasi.comune(it.trapanimafia.core.provincia.Comuni.of("trapani"), day).size();
				}
			}
			assertEquals(0, many[0]);
			assertTrue(many[2] > many[1] * 1.6 && many[2] < many[1] * 2.4, many[1] + " " + many[2]);
			health.casesPercent = 0;
			assertTrue(InPiazza.casi(7).isEmpty());
		} finally {
			health.casesPercent = usual;
		}
	}

	@Test
	void aDayOfTheProvince() {
		Map<String, Integer> kinds = new TreeMap<>();
		Map<String, int[]> months = new TreeMap<>();
		int city = 0, calls = 0, all = 0, sirens = 0;
		Set<String> about = Set.of("trapani", "erice", "paceco", "valderice", "misiliscemi");
		for (long day = 0; day < DAYS; day++) {
			double last = 0;
			for (Caso c : GeneratoreCasi.giorno(day)) {
				assertNotNull(c.cosa(), c.condizione());
				assertTrue(c.ora() >= last && c.ora() < 24, c.id());
				last = c.ora();
				all++;
				kinds.merge(c.tipo(), 1, Integer::sum);
				months.computeIfAbsent(c.tipo(), k -> new int[13])[Tempo.mese(day)]++;
				calls += about.contains(c.comune()) && c.ambulanza() ? 1 : 0;
				city += about.contains(c.comune()) ? 1 : 0;
				sirens += c.cosa().livello() <= 3 ? 1 : 0;
				if (c.eta1() <= 12) {
					assertFalse(c.ambulanza() && c.cosa().livello() > 3, "a child with a fever goes in the car of the family");
				}
			}
		}
		System.out.println("casi al giorno: provincia " + all / (double) DAYS + ", Trapani e dintorni " + city / (double) DAYS + " (118: " + calls / (double) DAYS + "), con la sirena " + sirens * 100 / all + "%; " + kinds);
		assertTrue(calls / (double) DAYS >= 4 && calls / (double) DAYS <= 7, "calls about the city " + calls / (double) DAYS);
		// nobody has a stroke of the sun in January, nor a jellyfish at Christmas; in August they do
		for (String summer : List.of("caldo", "mare")) {
			int[] m = months.get(summer);
			assertEquals(0, m[1] + m[2] + m[12], summer);
			assertTrue(m[7] + m[8] > 100, summer + " in the summer " + (m[7] + m[8]));
		}
		assertTrue(months.get("febbre")[1] > 0 && kinds.get("sostanze") * 40 < all && kinds.get("ictus") * 25 < all && kinds.get("cuore") * 15 < all, "the grave things are few: " + kinds);
		// the night of the fireworks: only light things
		for (long year = 0; year < 40; year++) {
			for (Caso c : GeneratoreCasi.giorno(year * 28)) {
				if (c.tipo().equals("capodanno")) {
					assertTrue(c.cosa().livello() >= 4 && c.ora() < 4, c.id() + " " + c.condizione());
				}
			}
			assertEquals(0, CityCalendar.cycleDay(year * 28));
		}
		assertTrue(kinds.get("capodanno") > 60 * 10);
	}

	@Test
	void theSameDayIsTheSameForEverybody() {
		List<Caso> one = new ArrayList<>(), two = new ArrayList<>();
		Comuni.Profilo t = Comuni.of("trapani");
		for (long day = 100; day < 130; day++) {
			one.addAll(GeneratoreCasi.comune(t, day));
		}
		for (long day = 100; day < 130; day++) {
			two.addAll(GeneratoreCasi.comune(t, day));
		}
		assertEquals(one, two);
	}

	@Test
	void whatIsEatenTooLate() {
		assertEquals(Stato.FRESCO, QualitaCibo.stato("trapani_mafia:cuscus_pesce", 0));
		assertEquals(Stato.IERI, QualitaCibo.stato("trapani_mafia:cuscus_pesce", 1));
		assertEquals(Stato.VECCHIO, QualitaCibo.stato("trapani_mafia:cuscus_pesce", 2));
		assertEquals(Stato.FRESCO, QualitaCibo.stato("trapani_mafia:arancina", 1));
		assertEquals(Stato.FRESCO, QualitaCibo.stato("trapani_mafia:pecorino", 400), "a cheese has all the time it wants");
		assertEquals(0, QualitaCibo.rischio("trapani_mafia:ricotta", 1));
		double before = 0;
		for (int days = 1; days < 9; days++) {
			double r = QualitaCibo.rischio("trapani_mafia:cannolo", days);
			assertTrue(r >= before && r <= 0.85);
			before = r;
		}
		for (String item : List.of("trapani_mafia:cannolo", "minecraft:cod")) {
			assertNotNull(Condizione.di(QualitaCibo.malanno(item, 1, 0.1)));
			assertEquals("intossicazione", QualitaCibo.malanno(item, 5, 0.1));
		}
	}

	@Test
	void theSeaInItsSeason() {
		assertEquals(0, Spiaggia.medusa(1, 12));
		assertEquals(0, Spiaggia.medusa(8, 23));
		assertTrue(Spiaggia.medusa(8, 12) > Spiaggia.medusa(6, 12));
		// one swims some four minutes at a time: one time in two at the most
		assertTrue(1 - Math.pow(1 - Spiaggia.medusa(8, 12), 4 * 60 * 20 / Spiaggia.OGNI) < 0.55);
		assertEquals(5.0, Uscite.piede(new double[] {0, 0}, new double[] {10, 0}, 5, 80)[0], 1e-9);
		assertEquals(10.0, Uscite.piede(new double[] {0, 0}, new double[] {10, 0}, 300, 80)[0], 1e-9);
	}

	@Test
	void howLongOneIsAway() {
		for (Condizione c : Condizione.tutte()) {
			double h = Ricoveri.ore(c);
			assertTrue(h > 0 && h <= 24 * 12, c.id() + " " + h);
			assertTrue(c.segno().isEmpty() || Ricoveri.giorniDiSegno(c.segno()) > 0, c.id() + " wears " + c.segno());
		}
	}

	@Test
	void everybodyHasSomethingToSay() throws Exception {
		List<String> want = new ArrayList<>();
		String k = "trapani_mafia.casi.";
		List<String> kinds = new ArrayList<>(GeneratoreCasi.tipi().stream().map(GeneratoreCasi.Tipo::id).toList());
		kinds.addAll(List.of("capodanno", "incidente"));
		kinds.forEach(t -> want.addAll(List.of(k + t + ".0", k + t + ".1")));
		for (Condizione c : Condizione.tutte()) {
			if (!c.segno().isEmpty()) {
				want.addAll(List.of(k + "segno." + c.segno() + ".0", k + "segno." + c.segno() + ".1"));
			}
		}
		Map.of("passante.", 3, "passante.terra.", 3, "meglio.", 3, "passa.", 5, "chiamato.", 2, "acqua.", 2, "bagnino.mare.", 4, "segno.aiuto.", 2, "letto.", 4, "letto.aiuto.", 2).forEach((key, n) -> {
			for (int i = 0; i < n; i++) {
				want.add(k + key + i);
			}
		});
		for (int i = 0; i < 4; i++) {
			want.add(k + "grazie." + i);
		}
		for (long day = 0; day < 400; day++) {
			String line = Cronaca.titolo(day);
			line = line == null ? null : line.split("\\|")[0]; // what follows are its figures
			if (line != null && !want.contains(line)) {
				want.add(line);
			}
		}
		for (Stato s : Stato.values()) {
			want.add(s.key());
		}
		for (String name : List.of("it_it", "en_us", "scn_it")) {
			JsonObject all = JsonParser.parseString(Files.readString(Path.of("src/features/sanita/main/lang", name + ".json"))).getAsJsonObject();
			assertEquals(List.of(), want.stream().filter(w -> !all.has(w)).toList(), name);
		}
	}
}
