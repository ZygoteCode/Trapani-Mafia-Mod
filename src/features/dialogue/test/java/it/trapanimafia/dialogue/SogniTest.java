package it.trapanimafia.dialogue;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every dream told by somebody, the young and the old dreaming their own. */
class SogniTest {
	@Test
	void everyDreamIsSomebodys() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		Set<Integer> dreamt = new HashSet<>();
		for (Resident r : census.residents()) {
			int d = Sogni.dream(r);
			assertTrue(d >= 0 && d < Sogni.DREAMS);
			if (r.identity().age() < 30) {
				assertTrue(d < 4, "the young dream of the first four");
			}
			dreamt.add(d);
		}
		assertEquals(Sogni.DREAMS, dreamt.size(), "every dream has its dreamers");
	}
}
