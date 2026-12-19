package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The women who made the vow to San Giuseppe: enough in the town that a player can find one, not so many that every house has an altar. */
class CenaSanGiuseppeTest {
	@Test
	void aFewWomenMadeTheVow() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		int vowed = 0, children = 0;
		for (Resident r : census.residents()) {
			vowed += CenaSanGiuseppe.vowed(r) ? 1 : 0;
			children += r.identity().age() >= 6 && r.identity().age() <= 12 ? 1 : 0;
		}
		System.out.println("voti a San Giuseppe: " + vowed + "; bambini per i santi: " + children);
		assertTrue(vowed >= 8 && vowed <= 60, "a few altars in the town: " + vowed);
		assertTrue(children >= vowed * 3, "three saints for every table");
	}
}
