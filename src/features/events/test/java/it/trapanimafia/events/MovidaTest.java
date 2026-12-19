package it.trapanimafia.events;

import it.trapanimafia.core.Prossimita;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The young at the Marina on Friday and Saturday evenings; a voice heard only near. */
class MovidaTest {
	@Test
	void fridayAndSaturdayAtTheSea() {
		int evenings = 0;
		for (long day = 0; day < 28; day++) {
			evenings += Movida.evening(day) ? 1 : 0;
		}
		assertEquals(8, evenings, "two evenings a week");
		for (String place : Movida.PLACES) {
			assertNotNull(CityRepository.get().streetMidpoint(place), place + " on the map");
		}
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		long young = census.residents().stream().filter(r -> r.identity().age() >= 16 && r.identity().age() <= 30 && r.faction.isEmpty()).count();
		long out = census.residents().stream().filter(r -> Movida.goes(r, 4)).count();
		System.out.println("movida: " + out + " of " + young);
		assertTrue(out > young / 5 && out < young / 2, "about one in three: " + out + " of " + young);
	}

	@Test
	void aVoiceInTheStreet() {
		assertTrue(Prossimita.hears(10, 24));
		assertFalse(Prossimita.hears(30, 24));
	}
}
