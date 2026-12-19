package it.trapanimafia.events;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The Prefecture where the anti-mafia commission holds its hearings is on the map. */
class DibattitoTest {
	@Test
	void thePrefectureIsOnTheMap() {
		assertNotNull(CityRepository.get(), "city data");
		assertNotNull(Dibattito.prefecture(), "the Prefecture of Trapani among the places of the map");
	}
}
