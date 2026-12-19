package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The storyteller of the walls is somebody old who lives near them. */
class LeggendeTest {
	@Test
	void anOldStoryteller() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		long candidates = census.residents().stream().filter(r -> r.alive && r.identity().age() >= 70 && r.identity().age() <= 85
				&& r.profession() == it.trapanimafia.residents.model.Profession.PENSIONATO && r.faction.isEmpty() && r.home() != null
				&& Math.hypot(r.home().doorX() - Leggende.X, r.home().doorZ() - Leggende.Z) < 900).count();
		assertTrue(candidates > 0, "an old storyteller in the old town");
	}
}
