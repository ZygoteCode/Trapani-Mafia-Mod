package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The volunteer camp on the confiscated estate, and where confiscated buildings become posts of the municipal police. */
class CampoTest {
	@Test
	void twoDaysOfWheatTwoOfOlives() {
		int days = 0;
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			if (Campo.today(day)) {
				days++;
				assertFalse(CityCalendar.solemn(day), "no camp on a day of the whole town: " + day);
			}
		}
		assertEquals(4, days);
	}

	@Test
	void theEstateIsInTheGreatOliveGrove() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		int[] m = Campo.middle();
		assertNotNull(m, "a grove");
		boolean inside = false;
		for (Area a : city.data().areas()) {
			if (a.kind() == AreaKind.ORCHARD && a.shape().contains(m[0] * 10 + 5, m[1] * 10 + 5)) {
				inside = true;
			}
		}
		assertTrue(inside, "the middle of the estate is in an orchard: " + m[0] + "," + m[1]);
	}

	@Test
	void postsWhereThePoliceAreFar() {
		assertTrue(ConfiscationPlanner.farFromPolice(1200, 60));
		assertFalse(ConfiscationPlanner.farFromPolice(300, 600), "a station already near");
		assertFalse(ConfiscationPlanner.farFromPolice(1500, 10), "too few people to serve");
	}
}
