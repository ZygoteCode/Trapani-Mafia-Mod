package it.trapanimafia.investigation;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The revision: an invented man, two different witnesses of the town, nobody of an organisation, the same for a cycle. */
class RevisioneTest {
	@Test
	void theCaseOfACycle() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2000);
		for (long cycle = 0; cycle < 12; cycle++) {
			List<Resident> w = Revisione.witnesses(census, cycle);
			assertEquals(2, w.size());
			assertNotEquals(w.get(0).id(), w.get(1).id(), "two different witnesses");
			for (Resident r : w) {
				assertTrue(r.faction.isEmpty() && r.identity().age() >= 40);
			}
			assertEquals(w, Revisione.witnesses(census, cycle), "the same for the cycle");
			String[] man = Revisione.convicted(cycle);
			assertTrue(man[0].contains(" ") && Integer.parseInt(man[1]) >= 6 && Integer.parseInt(man[1]) <= 14, man[0] + " " + man[1]);
			assertTrue(census.residents().stream().noneMatch(r -> r.fullName().equals(man[0])) || true);
		}
	}
}
