package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.residents.sim.PlaceBook;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every player has a mother in town, always the same, and not everybody the same one. */
class MammaTest {
	@Test
	void eachPlayerHasHerOwnMother() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		long mothers = census.residents().stream().filter(Mamma::mayBe).count();
		assertTrue(mothers > 50, "enough women who may be a mother: " + mothers);
		UUID player = UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e");
		Resident m = Mamma.choose(census, player);
		assertNotNull(m);
		assertEquals(m, Mamma.choose(census, player), "always the same");
		assertTrue(m.identity().female() && m.identity().age() >= 50 && m.identity().age() <= 75 && m.faction.isEmpty());
		Set<UUID> seen = new HashSet<>();
		for (int i = 0; i < 20; i++) {
			seen.add(Mamma.choose(census, new UUID(i * 7919L + 1, i)).id());
		}
		assertTrue(seen.size() > 10, "different players, different mothers: " + seen.size());
	}
}
