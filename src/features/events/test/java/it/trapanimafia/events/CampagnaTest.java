package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The garlic of Nubia and the melons of Paceco by the doors, each in its season, along the streets of the country. */
class CampagnaTest {
	@Test
	void eachInItsSeason() {
		long c = CityCalendar.CYCLE;
		assertEquals("treccia_aglio", Campagna.season(c + 13));
		assertEquals("melone_appeso", Campagna.season(c + 25));
		assertNull(Campagna.season(c + 5), "spring: nothing hangs yet");
	}

	@Test
	void theStreetsOfTheCountry() {
		assertNotNull(CityRepository.get(), "city data");
		int n = Campagna.spots().size();
		System.out.println("punti lungo le strade di Paceco, Nubia e Dattilo: " + n);
		assertTrue(n >= 30, "the streets of the garlic country: " + n);
	}
}
