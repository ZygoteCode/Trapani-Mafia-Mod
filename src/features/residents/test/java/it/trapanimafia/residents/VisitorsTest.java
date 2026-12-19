package it.trapanimafia.residents;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Journey;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Those who are in town and do not live there (NC-23), and the walks nobody sees (NC-22). */
class VisitorsTest {
	/** The people of the town from the census of the config, as the game makes them: the children far away come from there. */
	@org.junit.jupiter.api.BeforeAll
	static void people() {
		it.trapanimafia.residents.model.Census census = it.trapanimafia.residents.gen.CensusGenerator.generate(CityRepository.get().data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L,
				new it.trapanimafia.core.TrapaniConfig().population.virtualResidents);
		Programme.census(() -> census);
	}

	@AfterEach
	void back() {
		DailyEvents.force(-1, DailyEvents.Event.NONE);
	}

	private static long clock(long day, double hour) {
		return Math.round((day * 24 + hour - 6) * 1000);
	}

	private static Map<Activity, Integer> doing(long day, double hour, Visitors.Kind kind) {
		Map<Activity, Integer> out = new TreeMap<>();
		for (Resident r : Visitors.of(day)) {
			if (Visitors.kind(r.id()) == kind) {
				out.merge(Visitors.plan(r.id(), clock(day, hour)).activity(), 1, Integer::sum);
			}
		}
		return out;
	}

	@Test
	void theDayOfTheShip() {
		long day = 15;
		DailyEvents.force(day, DailyEvents.Event.CROCIERA);
		List<Resident> all = Visitors.of(day);
		assertTrue(all == Visitors.of(day), "made once a day");
		Set<UUID> ids = new HashSet<>();
		for (Resident r : all) {
			assertTrue(ids.add(r.id()), "nobody twice");
			assertEquals(r, Visitors.get(r.id()));
		}
		Map<Activity, Integer> eleven = doing(day, 11, Visitors.Kind.CRUISE), lunch = doing(day, 13.2, Visitors.Kind.CRUISE), evening = doing(day, 19, Visitors.Kind.CRUISE);
		System.out.println(all.size() + " visitors; the ship at eleven " + eleven + ", at lunch " + lunch + ", in the evening " + evening + "; staying at eleven " + doing(day, 11, Visitors.Kind.STAYING)
				+ ", at night " + doing(day, 3, Visitors.Kind.STAYING) + "; commuters at ten " + doing(day, 10, Visitors.Kind.COMMUTER));
		assertTrue(eleven.getOrDefault(Activity.PASSEGGIATA, 0) >= 80, "they walk about the old town");
		assertTrue(lunch.getOrDefault(Activity.RESTAURANT, 0) >= 80, "they eat");
		assertEquals(Map.of(Activity.SLEEP, eleven.values().stream().mapToInt(i -> i).sum()), evening, "in the evening they are gone");
		DailyEvents.force(day, DailyEvents.Event.NONE);
		assertTrue(doing(day, 11, Visitors.Kind.CRUISE).isEmpty(), "no ship, no passengers");
	}

	@Test
	void whoStaysComesBack() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city);
		Set<UUID> before = new HashSet<>();
		int again = 0, bags = 0, outside = 0, stops = 0;
		for (long day = 15; day < 21; day++) {
			Set<UUID> here = new HashSet<>();
			for (Resident r : Visitors.of(day)) {
				if (Visitors.kind(r.id()) != Visitors.Kind.STAYING) {
					continue;
				}
				here.add(r.id());
				assertEquals(Profession.TURISTA, r.profession());
				for (double h = 0; h < 24; h += 0.5) {
					bags += Visitors.carrying(r.id(), h) ? 1 : 0;
					Programme.Duty d = Visitors.plan(r.id(), clock(day, h));
					if (d.activity() == Activity.PASSEGGIATA) {
						stops++;
						outside += CityTerrain.built(city.data(), city.index(), d.x(), d.z()) ? 0 : 1;
					}
				}
			}
			for (UUID id : here) {
				again += before.contains(id) ? 1 : 0;
			}
			before = here;
		}
		System.out.println(again + " who were there the day before, suitcases seen " + bags + " half hours, " + outside + " of " + stops + " walks in the open");
		assertTrue(again > 20, "some stay more than a day");
		assertTrue(bags > 10, "one sees the suitcases");
		assertTrue(outside >= stops * 0.97, "they walk in the streets");
	}

	@Test
	void theCommuters() {
		Map<Activity, Integer> ten = doing(1, 10, Visitors.Kind.COMMUTER), night = doing(1, 22, Visitors.Kind.COMMUTER);
		assertEquals(1, CityCalendar.weekday(1));
		assertTrue(ten.getOrDefault(Activity.SCHOOL, 0) > 15 && ten.getOrDefault(Activity.WORK, 0) > 10, "at school and at work: " + ten);
		assertEquals(Set.of(Activity.SLEEP), night.keySet(), "at night they are at home, elsewhere");
		assertTrue(doing(6, 10, Visitors.Kind.COMMUTER).isEmpty(), "not on a Sunday");
		assertNull(Visitors.get(UUID.randomUUID()));
	}

	@Test
	void aWalkNobodySees() throws Exception {
		assertNull(Journey.of(0, 0, 5, 5, 1000), "a matter of some steps");
		Journey j = Journey.of(-180, 92, 347, -90, 1000);
		assertNotNull(j);
		assertTrue(j.going(1000) && !j.going(j.end) && j.end - j.start >= 60 && j.end - j.start <= 900, "minutes of the city's clock: " + (j.end - j.start));
		double[] half = j.at((j.start + j.end) / 2);
		assertEquals(83.5, half[0], 2);
		assertFalse(j.known());
		j.lookUp(Runnable::run);
		assertTrue(j.known(), "the streets are known");
		double[] before = j.at(j.start);
		double longest = 0;
		for (long t = j.start; t <= j.end; t += 10) {
			double[] now = j.at(t);
			longest = Math.max(longest, Math.hypot(now[0] - before[0], now[1] - before[1]));
			before = now;
		}
		assertTrue(longest < 40, "no jumps along the way: " + longest);
		double[] end = j.at(j.end);
		assertEquals(347, end[0], 1);
		assertTrue(j.passes(83, 1, 30) && !j.passes(83, 400, 30));
	}
}
