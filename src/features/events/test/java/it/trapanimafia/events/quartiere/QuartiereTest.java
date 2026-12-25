package it.trapanimafia.events.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.gen.Ruoli;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.OpenGround;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the organisations cost a quarter: the shutters that come down early and the walk that lifts them, the van of the things without a receipt; and Mimma. */
class QuartiereTest {
	@BeforeAll
	static void game() {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
	}

	@Test
	void aQuarterHoldsItsBreathAndThenGoesOut() {
		Map<String, Integer> rel = new HashMap<>();
		String two = FactionWorld.key(Faction.COMPARI, Faction.BUSTA);
		Tensione.Dati d = Tensione.Dati.CALMA;
		for (long day = 28; day < 40; day++) {
			assertFalse(Tensione.passa(d, rel, day).tesa(), "nobody is at odds");
		}
		rel.put(two, -60);
		rel.put(FactionWorld.key(Faction.COPPOLA_STORTA, Faction.COMPARI), -50);
		long day = 40;
		d = Tensione.passa(d, rel, day);
		assertTrue(d.tesa() && d.coppia().equals(two), "the worst of all");
		assertTrue(Set.of(Faction.COMPARI.id(), Faction.BUSTA.id()).contains(d.quartiere()));
		long began = day;
		while (d.passeggiata() < 0) {
			d = Tensione.passa(d, rel, ++day);
			assertTrue(day - began < 12);
		}
		assertTrue(day - began >= Tensione.GIORNI && d.passeggiata() == day + 1 && !CityCalendar.quiet(d.passeggiata()));
		d = Tensione.passa(d, rel, ++day);
		assertTrue(d.tesa(), "still, on the evening of the walk");
		d = Tensione.passa(d, rel, ++day);
		assertFalse(d.tesa(), "and the day after the shutters are up");
		assertFalse(Tensione.passa(d, rel, day + 2).tesa(), "it does not begin again at once");
		assertTrue(Tensione.passa(d, rel, day + Tensione.RIPOSO).tesa());
	}

	@Test
	void theWalkGoesUpAndDown() {
		List<double[]> way = List.of(new double[] {0, 0}, new double[] {100, 0}, new double[] {200, 0});
		assertEquals(0, Tensione.punto(way, Tensione.DALLE, 0)[0], 1e-6);
		assertEquals(200, Tensione.punto(way, (Tensione.DALLE + Tensione.ALLE) / 2, 0)[0], 1e-6);
		assertEquals(0, Tensione.punto(way, Tensione.ALLE, 0)[0], 1e-6);
		for (Faction f : Faction.values()) {
			assertNotNull(Tensione.dove(f.id(), 20), f.id() + " has a street to walk along");
			double[] at = Tensione.dove(f.id(), 20);
			System.out.println("passeggiata " + f.id() + " alle 20: " + java.util.Arrays.toString(at) + " " + Tensione.strada(f.id()));
			assertTrue(Math.hypot(at[0] - 1_400, at[1] - 100) < 3_300, "in the town, not in a hamlet of the same name");
		}
	}

	@Test
	void theVanFindsASideStreet() {
		CityRepository.Loaded city = CityRepository.get();
		int evenings = 0, found = 0;
		Set<String> places = new HashSet<>();
		for (long day = 0; day < 84; day++) {
			if (!Bagagliaio.sera(day, Long.MIN_VALUE / 2)) {
				continue;
			}
			evenings++;
			assertFalse(CityCalendar.quiet(day) || CityCalendar.solemn(day));
			Bagagliaio.Posto p = Bagagliaio.posto(city, day);
			if (p != null) {
				found++;
				places.add(p.tx() / 50 + "," + p.tz() / 50);
				for (int[] t : p.tavoli()) {
					assertTrue(OpenGround.free(city.data(), city.index(), t[0], t[1], OpenGround.Where.PEOPLE), "the table is on the pavement");
					assertTrue(Math.hypot(t[0] - p.x(), t[1] - p.z()) < 14, "and near the van");
				}
			}
			assertEquals(3, new HashSet<>(Bagagliaio.merce(day)).size());
		}
		System.out.println("sere col furgone in tre cicli: " + evenings + ", posti trovati " + found + ", zone diverse " + places.size());
		assertTrue(evenings > 20 && evenings < 50 && found > evenings * 0.9 && places.size() > found / 2);
		assertFalse(Bagagliaio.sera(10, 40), "not while it stays away");
	}

	@Test
	void theTownHasItsMimma() {
		Census c = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3600);
		Resident m = c.role(Ruoli.MIMMA);
		assertNotNull(m);
		assertTrue(m.identity().firstName().equals("Mimma") && m.identity().female() && m.family().spouse() == null && m.faction.isEmpty());
		Resident k = Ruoli.figlio(c, m);
		assertNotNull(k, "with a child at home");
		assertTrue(k.family().parents().contains(m.id()));
		assertSame(c, Ruoli.settle(c, CityRepository.get().data()), "nothing to put right the second time");
		assertNotNull(c.role(Ruoli.MARESCIALLO));
		System.out.println("Mimma: " + m.fullName() + ", " + m.identity().age() + " anni, " + m.home().street() + " " + m.home().number() + ", " + m.profession() + "; " + k.identity().firstName() + ", " + k.identity().age());
	}

	@Test
	void everythingIsWritten() throws java.io.IOException {
		for (String code : List.of("it_it", "en_us", "scn_it")) {
			for (String key : Mimma.chiavi()) {
				scritto(code, key);
			}
			for (Bagagliaio.Robba r : Bagagliaio.Robba.values()) {
				scritto(code, "trapani_mafia.robba.dice." + r.key());
				scritto(code, "trapani_mafia.robba.rotto." + r.key());
			}
			for (int k = 0; k < 5; k++) {
				scritto(code, "trapani_mafia.robba.grida." + k);
			}
			for (Faction f : Faction.values()) {
				scritto(code, "trapani_mafia.tensione.quartiere." + f.id());
				scritto(code, "trapani_mafia.news.special.tensione." + f.id());
			}
		}
		PagineScritte.scrive("robba", new java.util.LinkedHashMap<>(Map.of("banco", Bagagliaio.pagina(10))));
	}

	private static void scritto(String code, String key) {
		String text = ModLang.text(code, key);
		assertFalse(text.isEmpty() || text.equals(key), code + ": " + key);
	}
}
