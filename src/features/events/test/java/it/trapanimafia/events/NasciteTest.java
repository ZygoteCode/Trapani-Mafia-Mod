package it.trapanimafia.events;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The births: two a cycle, each child in the census with its parents, its home and its father's surname, the parents with one child more. */
class NasciteTest {
	@Test
	void childrenAreBornIntoTheirFamilies() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2000);
		int before = census.size();
		Map<String, Integer> born = Nascite.born(census, 0, it.trapanimafia.core.CityCalendar.CYCLE * 3L);
		int children = born.values().stream().mapToInt(Integer::intValue).sum();
		System.out.println("nati in tre cicli: " + born);
		assertEquals(6, children, "two a cycle");
		assertEquals(before + children, census.size());
		for (Resident r : census.residents().subList(before, census.size())) {
			assertEquals(0, r.identity().age());
			assertEquals(2, r.family().parents().size());
			Resident mother = census.get(r.family().parents().get(0)), father = census.get(r.family().parents().get(1));
			assertNotNull(mother);
			assertNotNull(father);
			assertTrue(mother.family().children().contains(r.id()) && father.family().children().contains(r.id()), "the parents know their child");
			assertEquals(father.identity().lastName(), r.identity().lastName(), "the surname of the father");
			assertEquals(mother.home(), r.home(), "at home with the mother");
			assertTrue(mother.faction.isEmpty());
		}
	}
}
