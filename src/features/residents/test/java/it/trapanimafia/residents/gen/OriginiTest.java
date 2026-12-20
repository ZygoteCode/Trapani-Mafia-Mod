package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Aspetto;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Origine;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The origins of the generated town: about one in twenty born abroad, with the names of their country, none of them old, the rest drawn as before. */
class OriginiTest {
	@Test
	void theTownOfToday() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3000);
		Map<Origine, Integer> people = new EnumMap<>(Origine.class);
		Map<Integer, Origine> households = new HashMap<>();
		for (Resident r : census.residents()) {
			Origine o = Origine.of(r.identity());
			people.merge(o, 1, Integer::sum);
			Origine before = households.put(r.home().household(), o);
			assertTrue(before == null || before == o, "one origin for a household");
			if (o.foreign()) {
				assertTrue(r.identity().age() <= 64, "nobody old born abroad: " + r.fullName());
				assertTrue(o.surnames().contains(r.identity().lastName()), r.fullName());
				assertEquals("", r.identity().nickname(), "no nickname of the town yet");
			}
			if (o == Origine.ITALIA) {
				assertTrue(o.men().contains(r.identity().firstName()) || o.women().contains(r.identity().firstName()), r.fullName());
			}
		}
		long foreign = households.values().stream().filter(Origine::foreign).count(), all = households.size();
		double share = (double) foreign / all;
		System.out.printf("households %d, born abroad %d (%.1f%%), people by origin %s%n", all, foreign, share * 100, people);
		assertTrue(share > 0.025 && share < 0.08, "about one household in twenty: " + share);
		assertTrue(people.getOrDefault(Origine.TRAPANI, 0) > census.size() * 0.7, "most are of Trapani");
		// the same world, the same people
		Census again = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3000);
		for (int k = 0; k < census.size(); k += 97) {
			assertEquals(census.residents().get(k).fullName(), again.residents().get(k).fullName());
		}
	}

	@Test
	void theShadesOfTheSkinChangeNobodyElse() {
		long n = Aspetto.number(true, 30, 12345, it.trapanimafia.residents.model.Abito.CIVILE, 100, 1);
		assertEquals(n, Aspetto.withSkin(n, 0), "of Trapani: the same number as before");
		Aspetto here = Aspetto.of(n), dark = Aspetto.of(Aspetto.withSkin(n, 2)), fair = Aspetto.of(Aspetto.withSkin(n, 3));
		assertEquals(here.layers(), dark.layers(), "the same clothes and face");
		assertTrue(luma(dark.skin()) < luma(here.skin()) && luma(fair.skin()) >= luma(here.skin()) - 40, "darker and fairer");
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3000);
		for (Resident r : census.residents()) {
			long look = Vestire.look(r, it.trapanimafia.residents.model.Abito.CIVILE, 3);
			assertEquals(Origine.of(r.identity()).skin(), (int) (look >>> 14 & 3), r.fullName());
		}
	}

	private static int luma(int rgb) {
		return (rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255);
	}

	@Test
	void arrivalsComeFromEverywhereButTrapani() {
		Map<Origine, Integer> seen = new EnumMap<>(Origine.class);
		for (long h = 0; h < 4000; h++) {
			seen.merge(Origini.ofArrival(h), 1, Integer::sum);
		}
		assertEquals(0, seen.getOrDefault(Origine.TRAPANI, 0));
		for (Origine o : List.of(Origine.SICILIA, Origine.RIENTRO, Origine.ITALIA, Origine.ROMANIA, Origine.TUNISIA, Origine.EUROPA)) {
			assertTrue(seen.getOrDefault(o, 0) > 0, o.name());
		}
	}
}
