package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The school trip: classes of children from eight to ten behind their teachers, to a monument of the town; the marks of the last test. */
class ScuolaGitaTest {
	@Test
	void aClassOnItsTrip() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 4000);
		Map<CityEnums.Landmark, int[]> monuments = new HashMap<>();
		for (CityEnums.Landmark l : Scuola.TRIPS) {
			int[] at = CityLocator.landmarkArrival(CityRepository.get(), l);
			if (at != null) {
				monuments.put(l, at);
			}
		}
		assertTrue(monuments.size() >= 3, "the monuments of the trips: " + monuments.keySet());
		monuments.forEach((l, at) -> System.out.println("meta " + l + " " + at[0] + " " + at[1]));
		long day = -1;
		for (long d = 0; d < 28 * 40 && day < 0; d++) {
			if (CityCalendar.cycleDay(d) == Scuola.TRIP_DAY && Scuola.lessons(d)) {
				day = d;
			}
		}
		assertTrue(day >= 0, "a school day for the trip");
		List<Scuola.Gita> trips = Scuola.trips(census, PlaceBook.get().schools, monuments, day);
		assertTrue(!trips.isEmpty(), "some class goes");
		Set<UUID> everybody = new HashSet<>();
		for (Scuola.Gita g : trips) {
			assertTrue(g.pupils().size() >= 6 && g.pupils().size() <= Scuola.CLASS, "a class: " + g.pupils().size());
			assertTrue(!g.teachers().isEmpty() && g.teachers().size() <= 2);
			assertTrue(monuments.containsKey(g.where()));
			for (UUID id : g.pupils()) {
				Resident r = census.get(id);
				assertTrue(r.identity().age() >= Scuola.TRIP_MIN && r.identity().age() <= Scuola.TRIP_MAX, "eight to ten");
				assertTrue(everybody.add(id), "one class each");
			}
			for (UUID id : g.teachers()) {
				assertEquals(Profession.INSEGNANTE, census.get(id).profession());
			}
		}
		System.out.println(trips.size() + " classes on their trip, to " + trips.stream().map(g -> g.where().name()).distinct().toList());
		assertTrue(Scuola.trips(census, PlaceBook.get().schools, monuments, day + 1).isEmpty(), "only on the day of the trips");
	}

	@Test
	void theMarks() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 1500);
		int high = 0, low = 0, n = 0;
		for (Resident r : census.residents()) {
			if (!Scuola.pupil(r)) {
				continue;
			}
			int[] m = Scuola.marks(r, 3);
			assertArrayEquals(m, Scuola.marks(r, 3), "the same for the cycle");
			for (int v : m) {
				assertTrue(v >= 4 && v <= 10, "a mark: " + v);
			}
			double mean = (m[0] + m[1]) / 2.0;
			high += mean >= 8 ? 1 : 0;
			low += mean < 6.5 ? 1 : 0;
			n++;
		}
		assertTrue(n > 50 && high > 0 && low > 0 && high < n && low < n, "all sorts of children: " + high + " good, " + low + " to push, of " + n);
	}
}
