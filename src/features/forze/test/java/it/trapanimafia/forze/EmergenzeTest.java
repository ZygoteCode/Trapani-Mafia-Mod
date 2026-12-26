package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.justice.PatrolDirector;
import it.trapanimafia.provincia.Allagamenti;
import it.trapanimafia.provincia.Allagamenti.Pozza;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who helps the town when it is needed (phase 28 [FA-32, FA-33, FA-35]): the evening patrols, the heavy rain, the Sunday of the relic. */
class EmergenzeTest {
	/** In the evening and until two, in the four towns, always somebody of the police with two of the regiment; each has a street to walk. */
	@Test
	void theEveningPatrols() {
		assertFalse(StradeSicure.verificato());
		assertEquals(Set.of("trapani", "erice", "marsala", "petrosino"), new HashSet<>(StradeSicure.luoghi().stream().map(StradeSicure.Luogo::comune).toList()));
		assertEquals(5, StradeSicure.sera(5, 20));
		assertEquals(4, StradeSicure.sera(5, 1));
		assertEquals(-1, StradeSicure.sera(5, 12));
		assertEquals(-1, StradeSicure.sera(5, 3));
		var census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 20_281L, 3600);
		var regiment = Organico.di(census, "giannettino");
		Set<Object> all = new HashSet<>();
		for (StradeSicure.Luogo l : StradeSicure.luoghi()) {
			int[] at = l.centro();
			List<double[]> way = PatrolDirector.giro(CityRepository.at(at[0], at[1]), at[0], at[1]);
			assertNotNull(way, l.id() + ": a street to walk up and down");
			boolean some = false;
			for (long day = 28; day < 35; day++) {
				some |= StradeSicure.fuori(l, day, 21);
				assertFalse(StradeSicure.fuori(l, day, 11));
				var two = StradeSicure.militari(regiment, l, day);
				assertTrue(two.size() >= 2);
				assertTrue(two.stream().allMatch(r -> r.identity().age() < 45 && !r.equals(regiment.getFirst())), "never who commands");
				all.addAll(two);
			}
			assertTrue(some, l.id());
		}
		assertTrue(all.size() > 10, "in turns: " + all.size());
		for (int kind = 0; kind < StradeSicure.SCENE.length; kind++) {
			for (int k = 0; k < StradeSicure.SCENE[kind]; k++) {
				for (int n = 0; n < 3; n++) {
					assertFalse(PagineScritte.testo(Component.translatable("trapani_mafia.forze.strade.scena." + kind + "." + k + "." + n)).isBlank());
				}
			}
		}
	}

	/** Where the water comes there is room for the pump and for who passes the bags, and the mud lies in the street; the candles are in the city only. */
	@Test
	void theRain() {
		Allagamenti.attesa = true;
		try {
			long red = -1, orange = -1;
			int days = 0, bad = 0;
			for (long d = 0; d < 2_800; d++) {
				Allerte.Allerta a = Allerte.di(d);
				if (Pioggia.esercito(d)) {
					bad++;
					assertTrue(a.almeno(Allerte.Livello.ARANCIONE));
					red = red < 0 && Volontariato.emergenza(d) ? d : red;
					orange = orange < 0 && !Volontariato.emergenza(d) ? d : orange;
				}
				days++;
			}
			System.out.printf("the regiment is called %.1f days a year%n", bad * 28.0 / days);
			assertTrue(red > 0 && orange > 0);
			assertEquals("pioggia", Volontariato.accoglienza(red));
			assertEquals("pioggia", Volontariato.accoglienza(red + 1));
			int pools = 0, in = 0, pumps = 0, mud = 0, after = 0, lamps = 0, elsewhere = 0;
			for (int x = -1_280; x < 4_000; x += 128) {
				for (int z = -2_560; z < 1_280; z += 128) {
					List<SetUps.SetUp> now = Pioggia.cose(red, x, z, 128), next = Pioggia.cose(red + 1, x, z, 128), memory = Pioggia.cose(28 * 3 + Pioggia.RICORDO, x, z, 128);
					pumps += (int) now.stream().filter(s -> s.id().contains("pompa")).count();
					mud += (int) now.stream().filter(s -> s.id().contains("fango")).count();
					after += (int) next.stream().filter(s -> s.id().contains("fango") && s.from() == 0).count();
					for (SetUps.SetUp s : memory) {
						if (s.id().contains("lumino")) {
							lamps++;
							Comuni.Profilo c = Comuni.at(s.x(), s.z());
							elsewhere += c == null || !c.id().equals("trapani") && !c.id().equals("erice") ? 1 : 0;
						}
					}
					Pozza p = Allagamenti.oggi(x + 64, z + 64, red);
					if (p == null) {
						continue;
					}
					pools++;
					if (System.getenv("TRAPANI_POZZE") != null && p.x() > -900 && p.x() < 1_500) {
						System.out.printf("pool day %d at %d %d half %.1f%n", red, p.x(), p.z(), p.half());
					}
					List<int[]> spots = new ArrayList<>(List.of(Pioggia.pompa(p, red)));
					for (int k = 0; k < 4; k++) {
						spots.add(Pioggia.catena(CityRepository.at(p.x(), p.z()), p, red, k));
					}
					for (int[] at : spots) {
						in += CityLocator.buildingAt(CityRepository.at(at[0], at[1]), at[0], at[1]) >= 0 ? 1 : 0;
					}
					for (int k = 0; k < Pioggia.FANGO; k++) {
						int[] at = Pioggia.fango(CityRepository.at(p.x(), p.z()), p, red, k);
						if (at == null) {
							continue;
						}
						assertTrue(CityLocator.buildingAt(CityRepository.at(at[0], at[1]), at[0], at[1]) < 0, "mud in the street and not in a house");
						assertTrue(Math.hypot(at[0] - p.x(), at[1] - p.z()) < Allagamenti.fin(red) + p.half() + 2);
					}
				}
			}
			System.out.printf("a red day: %d streets, %d pumps, %d of %d places in a house, %d heaps of mud and %d the day after; %d candles%n", pools, pumps, in, pools * 5, mud, after, lamps);
			assertTrue(pools > 20);
			assertEquals(pools, pumps);
			assertTrue(in < pools * 5 * 0.12, "hardly any in a house, and those find room beside it");
			assertTrue(after > 60, "the mud is still there the next morning");
			assertTrue(lamps > 40);
			assertEquals(0, elsewhere);
			assertTrue(Pioggia.cose(28 * 3 + 12, 0, 0, 128).stream().noneMatch(s -> s.id().contains("lumino")));
		} finally {
			Allagamenti.attesa = false;
		}
	}

	/** Once in eighty days, on a Sunday that is not a feast; people know from the Thursday; the streets are shut all round and one waits outside. */
	@Test
	void theRelic() {
		Residuato.Regole r = Residuato.regole();
		assertFalse(r.verificato());
		assertTrue(r.raggio() >= 300 && r.raggio() <= 1_500);
		assertEquals(15, r.riapre());
		int found = 0;
		Set<String> sites = new HashSet<>();
		for (long day = 0; day < 80 * 60; day++) {
			Residuato.Sgombero s = Residuato.di(day);
			if (s != null) {
				found++;
				sites.add(s.x() + "," + s.z());
				assertEquals(6, CityCalendar.weekday(day));
				assertFalse(CityCalendar.holiday(day));
				assertEquals(s, Residuato.annunciato(day - 3));
				assertNull(Residuato.annunciato(day - 4));
			}
		}
		assertEquals(60, found, "one in each stretch of eighty days");
		assertEquals(r.cantieri().size(), sites.size(), "sooner or later each of the sites");
		assertTrue(Residuato.chiuso(10) && !Residuato.chiuso(15) && !Residuato.chiuso(8));
		var city = CityRepository.get();
		var census = CensusGenerator.generate(city.data(), PlaceBook.get(), 20_281L, 3600);
		Set<String> wrong = new TreeSet<>();
		for (int[] at : r.cantieri()) {
			Residuato.Sgombero s = new Residuato.Sgombero(83, at[0], at[1]);
			List<Residuato.Varco> ways = Residuato.varchi(city, s);
			List<Residuato.Attesa> waits = Residuato.attese(city, s);
			int people = Sgombero.chiEsce(census, s, Math.max(1, waits.size())).size();
			System.out.printf("site %d %d: %d barriers, %d places to wait, %d people out%n", at[0], at[1], ways.size(), waits.size(), people);
			if (ways.size() < 4 || ways.size() > 60) {
				wrong.add("barriers " + ways.size());
			}
			for (Residuato.Varco v : ways) {
				double far = Math.hypot(v.x() - s.x(), v.z() - s.z());
				assertEquals(r.raggio(), far, 0.5);
				assertTrue((v.x() + v.ux() * 4 - s.x()) * v.ux() + (v.z() + v.uz() * 4 - s.z()) * v.uz() > 0 || Math.hypot(v.x() + v.ux() * 4 - s.x(), v.z() + v.uz() * 4 - s.z()) >= far - 0.6, "the way out goes out");
			}
			if (waits.isEmpty()) {
				wrong.add("nowhere to wait at " + at[0] + " " + at[1]);
			}
			for (Residuato.Attesa a : waits) {
				assertFalse(s.dentro(a.x(), a.z()));
				Set<String> chairs = new HashSet<>();
				for (int k = 0; k < Residuato.SEDIE; k++) {
					int[] c = a.sedia(k);
					assertTrue(chairs.add(c[0] + "," + c[1]));
				}
			}
			if (people < 20) {
				wrong.add("only " + people + " people live round " + at[0] + " " + at[1]);
			}
			assertTrue(Residuato.cose(city, s).size() > ways.size() * 2);
		}
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
	}

	@Test
	void theWords() {
		for (var e : java.util.Map.of("strade.agente", 5, "strade.militare", 5, "strade.segnala.agente", 3, "pioggia.ricordo", 5, "pioggia.volontario", 4, "pioggia.militare", 4, "residuato.attesa", 7, "residuato.bimbo", 3, "residuato.varco", 4, "residuato.grazie", 6).entrySet()) {
			for (int k = 0; k < e.getValue(); k++) {
				assertFalse(PagineScritte.testo(Component.translatable("trapani_mafia.forze." + e.getKey() + "." + k)).isBlank());
			}
		}
		for (int k = 0; k < 5; k++) {
			assertFalse(PagineScritte.testo(PaginaVolontari.t("parla.scuola." + k)).isBlank());
		}
	}
}
