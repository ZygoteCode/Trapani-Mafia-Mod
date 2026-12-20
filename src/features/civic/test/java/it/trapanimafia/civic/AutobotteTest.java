package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The water tanker and its queue (phase 19 [UL-7]): only on the days of the turns, in a dry quarter; the queue in its order; nobody over the cap. */
class AutobotteTest {
	private static final long TURNS = CityCalendar.CYCLE + TurniIdrici.START + TurniIdrici.ALERT;

	@Test
	void theHoursAndTheSquare() {
		assertEquals(0, Autobotte.session(TURNS, 10));
		assertEquals(1, Autobotte.session(TURNS, 17));
		assertEquals(-1, Autobotte.session(TURNS, 13), "not at lunch");
		assertEquals(-1, Autobotte.session(TURNS - 1, 10), "not on the days of the alert");
		assertEquals(-1, Autobotte.session(5, 10), "not outside the crisis");
		PlaceBook.Place s = Autobotte.square(PlaceBook.get().strollSpots, TURNS, 0, 0);
		assertNotNull(s, "a square of a dry quarter");
		assertFalse(TurniIdrici.dayWithWater(Rifiuti.quarter(s.x(), s.z()), TURNS), "the tanker goes where the water is not");
	}

	@Test
	void theQueueInItsOrder() {
		for (int k = 0; k < 40; k++) {
			assertTrue(Autobotte.litres(k) <= Autobotte.LITRES, "nobody takes more than the cap");
		}
		assertEquals(0, Autobotte.slot(0, 0), "the first at the valve");
		assertEquals(-1, Autobotte.slot(0, Autobotte.MINUTES), "served after six minutes");
		assertEquals(0, Autobotte.slot(1, Autobotte.MINUTES), "and the second takes the place");
		assertEquals(-2, Autobotte.slot(Autobotte.QUEUE + 3, 0), "who comes later is not in line yet");
		for (double m = 0; m < 180; m += 1.5) {
			Set<Integer> places = new HashSet<>();
			int before = Integer.MIN_VALUE;
			for (int k = 0; k < 30; k++) {
				int at = Autobotte.slot(k, m);
				if (at >= 0) {
					assertTrue(places.add(at), "one place each");
					assertTrue(at > before, "in the order they came");
					before = at;
				}
			}
			assertTrue(places.size() <= Autobotte.QUEUE);
		}
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2500);
		List<Resident> q = Autobotte.queue(census, "VILLA_ROSINA", TURNS, 0);
		assertFalse(q.isEmpty());
		assertEquals(q, Autobotte.queue(census, "VILLA_ROSINA", TURNS, 0), "always the same people");
		for (Resident r : q) {
			assertEquals("VILLA_ROSINA", Rifiuti.quarter(r.home().doorX(), r.home().doorZ()));
			assertTrue(r.identity().age() >= 16);
		}
		assertTrue(q.size() <= Math.ceil((Autobotte.HOURS[0][1] - Autobotte.HOURS[0][0]) * 60 / Autobotte.MINUTES));
	}
}
