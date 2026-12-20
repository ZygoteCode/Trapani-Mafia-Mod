package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The lands of the cooperative: worked in the mornings of the working days, with the work of the season, by members who are nobody's men. */
class TerreTest {
	@Test
	void theLandIsWorkedOnWorkingMornings() {
		long monday = -1, sunday = -1;
		for (long d = 1; d < 400 && (monday < 0 || sunday < 0); d++) {
			if (!CityCalendar.holiday(d) && CityCalendar.weekday(d) == 0 && monday < 0) {
				monday = d;
			}
			if (CityCalendar.weekday(d) == 6 && sunday < 0) {
				sunday = d;
			}
		}
		assertTrue(Terre.open(monday, 8), "a Monday morning");
		assertFalse(Terre.open(monday, 13.5), "not in the afternoon");
		assertFalse(Terre.open(monday, 6), "not before seven");
		assertFalse(Terre.open(sunday, 8), "not on a Sunday");
	}

	@Test
	void everyPartOfTheYearHasItsWork() {
		Set<String> seen = new HashSet<>();
		for (long d = 0; d < CityCalendar.CYCLE; d++) {
			seen.add(Terre.season(d));
		}
		assertEquals(Set.of("potatura", "orto", "grano", "orto_estate", "vendemmia", "olive"), seen);
		// the same works as the volunteer camp: the wheat in June, the olives in November
		for (long d = 0; d < CityCalendar.CYCLE * 2L; d++) {
			int cycle = CityCalendar.cycleDay(d);
			if (cycle == 12 || cycle == 13) {
				assertEquals("grano", Terre.season(d));
			}
			if (cycle == 23 || cycle == 24) {
				assertEquals("olive", Terre.season(d));
			}
		}
	}

	@Test
	void theMembersAreFewAndNobodysMen() throws Exception {
		CityData data;
		try (InputStream in = TerreTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		CityRepository.Loaded city = new CityRepository.Loaded(data, new CityIndex(data));
		Census census = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, 2000);
		List<Resident> members = census.residents().stream().filter(Terre::member).toList();
		long unemployed = census.residents().stream().filter(r -> r.profession() == Profession.DISOCCUPATO).count();
		System.out.printf("soci che lavorano le terre: %d su %d senza lavoro%n", members.size(), unemployed);
		assertTrue(members.size() >= 1, "nobody works the land");
		for (Resident r : members) {
			assertTrue(r.faction.isEmpty(), "a member in an organisation");
			assertEquals(Profession.DISOCCUPATO, r.profession());
		}
		assertEquals(members, census.residents().stream().filter(Terre::member).toList(), "always the same ones");
	}
}
