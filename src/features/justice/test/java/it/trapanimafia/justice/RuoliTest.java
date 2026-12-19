package it.trapanimafia.justice;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The roles of justice: each one held by someone, always the same people, the Casa circondariale on the map. */
class RuoliTest {
	@Test
	void everyRoleHasSomeone() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		Map<UUID, String> roles = Ruoli.of(census);
		Collection<String> held = roles.values();
		for (String r : new String[] {"gip", "catturandi", "penitenziaria", "nucleo_investigativo", "cacciatori", "cancelliere", "funzionario_prefettura"}) {
			assertTrue(held.contains(r), "someone is " + r + ": " + held);
		}
		assertEquals(roles, Ruoli.of(census), "always the same people");
		System.out.println("ruoli: " + held.stream().sorted().toList());
		assertNotNull(Ruoli.prison(), "the Casa circondariale on the map");
	}
}
