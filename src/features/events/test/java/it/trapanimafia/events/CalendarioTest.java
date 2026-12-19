package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rest of the year in the cycle: the days, the pilgrims of dawn and their way, the cemetery of the Dead, a group for each Friday of Lent. */
class CalendarioTest {
	@Test
	void eachFeastHasItsDay() {
		assertEquals("carnevale", CityCalendar.festa(CityCalendar.CYCLE + 1));
		assertEquals("scinnuta", CityCalendar.festa(CityCalendar.CYCLE + 2));
		assertEquals("san_giuseppe", CityCalendar.festa(CityCalendar.CYCLE + 3));
		assertEquals("morti", CityCalendar.festa(CityCalendar.CYCLE + 23));
		assertEquals("natale", CityCalendar.festa(CityCalendar.CYCLE + 27));
		assertEquals("", CityCalendar.festa(CityCalendar.CYCLE + 21));
		for (int d : new int[] {CityCalendar.CARNEVALE_DAY, CityCalendar.SCINNUTA_DAY, CityCalendar.SAN_GIUSEPPE_DAY, CityCalendar.MORTI_DAY}) {
			assertTrue(!CityCalendar.solemn(CityCalendar.CYCLE + d), "no feast of the calendar on a day of the whole town: " + d);
		}
		assertTrue(Calendario.noSchool(CityCalendar.CYCLE + CityCalendar.MORTI_DAY), "on the Dead the children stay home");
	}

	@Test
	void everyFridayOfLentAnotherGroup() {
		Set<String> seen = new HashSet<>();
		for (int c = 0; c < 20; c++) {
			seen.add(Calendario.group((long) c * CityCalendar.CYCLE + CityCalendar.SCINNUTA_DAY).key());
		}
		assertEquals(20, seen.size(), "in twenty cycles each of the twenty groups goes down once");
	}

	@Test
	void thePilgrimsOfDawnAndTheirWay() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		Percorso way = Percorso.of(city, Rito.ALBERTO.itinerary());
		assertNotNull(way, "the way of the carro of Sant'Alberto");
		double hours = way.length() / Calendario.PILGRIM_PACE;
		assertTrue(hours > 0.5 && hours < 2.2, "on foot from the Cathedral to the Annunziata in about an hour: " + hours);
		Census census = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		int pilgrims = 0;
		for (Resident r : census.residents()) {
			pilgrims += Calendario.pilgrim(r) ? 1 : 0;
		}
		System.out.println("pellegrini all'alba: " + pilgrims + ", " + Math.round(way.length()) + " blocchi, " + Math.round(hours * 60) + " minuti");
		assertTrue(pilgrims >= 30 && pilgrims <= 200, "a stream of people, not the whole town: " + pilgrims);
	}

	@Test
	void theCemeteryOfTheTown() {
		assertNotNull(CityRepository.get(), "city data");
		var c = Calendario.cemetery();
		assertNotNull(c, "a cemetery on the map");
		assertTrue(c.areaSquareMetres() > 20_000, "the cemetery of the town, not a chapel: " + Math.round(c.areaSquareMetres()));
	}
}
