package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lessons from Monday to Friday; one parent fetches each child, always the same. */
class ScuolaTest {
	@Test
	void oneParentPerChild() {
		assertFalse(Scuola.lessons(5), "Saturday");
		assertFalse(Scuola.lessons(6), "Sunday");
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		int children = 0, fetched = 0;
		for (Resident r : census.residents()) {
			if (r.profession() == Profession.BAMBINO && r.identity().age() >= 6 && r.identity().age() <= 11) {
				children++;
				if (Scuola.fetcher(r) != null) {
					fetched++;
					assertEquals(Scuola.fetcher(r), Scuola.fetcher(r));
					assertTrue(r.family().parents().contains(Scuola.fetcher(r)));
				}
			}
		}
		assertTrue(children > 0 && fetched > children * 0.8, "most children have a parent at the gate: " + fetched + " of " + children);
		assertFalse(PlaceBook.get().schools.isEmpty(), "schools on the map");
	}
}
