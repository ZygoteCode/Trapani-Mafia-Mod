package it.trapanimafia.events;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The first steps: six, the walls where they are, the Corso on the map. */
class PrimiPassiTest {
	@Test
	void sixStepsInTheRealPlaces() {
		assertEquals(6, PrimiPassi.Passo.values().length);
		assertTrue(PrimiPassi.onTheWalls(-900, 7), "on the walls between the two bastions");
		assertTrue(PrimiPassi.onTheWalls(-1010, 20));
		assertFalse(PrimiPassi.onTheWalls(-900, 120), "in the old town, not on the walls");
		assertNotNull(CityRepository.get().streetMidpoint("Corso Vittorio Emanuele"), "the Corso on the map");
	}
}
