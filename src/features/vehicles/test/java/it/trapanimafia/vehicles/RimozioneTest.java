package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tow truck takes only what blocks a street, to a pound that is on the map. */
class RimozioneTest {
	@Test
	void onlyWhatBlocksTheStreet() {
		assertTrue(Rimozione.inTheWay(1.0));
		assertFalse(Rimozione.inTheWay(4.0), "in a yard or a lot: left alone");
		assertNotNull(CityRepository.get(), "city data");
		assertNotNull(Rimozione.pound(), "a car park for the pound");
	}
}
