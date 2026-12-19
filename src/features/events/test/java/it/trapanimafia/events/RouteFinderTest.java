package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteFinderTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = RouteFinderTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	@Test
	void theProcessionRouteFollowsTheStreetsOfTheHistoricCentre() {
		int[] purgatorio = it.trapanimafia.world.CityLocator.landmarkArrival(city, it.trapanimafia.world.city.CityEnums.Landmark.CHIESA_PURGATORIO);
		assertNotNull(purgatorio);
		List<int[]> waypoints = new java.util.ArrayList<>(List.of(purgatorio));
		for (String street : List.of("Corso Vittorio Emanuele", "Via Torrearsa", "Via Giuseppe Garibaldi")) {
			waypoints.add(city.streetMidpointNear(street, purgatorio[0], purgatorio[1], 700));
		}
		waypoints.add(purgatorio);
		// every stop is in the historic centre, not in another town with a street of the same name
		for (int[] w : waypoints) {
			assertTrue(Math.hypot(w[0] - waypoints.getFirst()[0], w[1] - waypoints.getFirst()[1]) < 800, "waypoint far from the Purgatorio: " + w[0] + "," + w[1]);
		}
		List<double[]> route = RouteFinder.route(city.data(), city.index(), waypoints);
		assertTrue(route.size() > 20, "route vertices: " + route.size());
		double length = RouteFinder.length(route);
		double straight = 0;
		for (int i = 1; i < waypoints.size(); i++) {
			straight += Math.hypot(waypoints.get(i)[0] - waypoints.get(i - 1)[0], waypoints.get(i)[1] - waypoints.get(i - 1)[1]);
		}
		assertTrue(length >= straight * 0.95, "the route cannot be shorter than the straight lines: " + length + " vs " + straight);
		assertTrue(length < straight * 3 + 400, "no absurd detours: " + length);
		assertTrue(length > 600 && length < 4000, "a walk through the centre: " + length);
		// consecutive points are vertices of the same street or of streets that meet: straight streets may have long segments
		for (int i = 1; i < route.size(); i++) {
			double step = Math.hypot(route.get(i)[0] - route.get(i - 1)[0], route.get(i)[1] - route.get(i - 1)[1]);
			assertTrue(step < 400, "step " + i + " too long: " + step);
		}
		// it starts and ends at the Purgatorio
		assertTrue(Math.hypot(route.getFirst()[0] - waypoints.getFirst()[0], route.getFirst()[1] - waypoints.getFirst()[1]) < 40);
		assertTrue(Math.hypot(route.getLast()[0] - waypoints.getLast()[0], route.getLast()[1] - waypoints.getLast()[1]) < 40);
	}

	@Test
	void tooFewWaypointsGiveNoRoute() {
		assertEquals(0, RouteFinder.route(city.data(), city.index(), List.of(new int[]{0, 0})).size());
	}

	@Test
	void calendarCycle() {
		assertEquals(CityCalendar.MISTERI_DAY, CityCalendar.cycleDay(CityCalendar.CYCLE * 5L + CityCalendar.MISTERI_DAY));
		assertEquals(CityCalendar.CYCLE - 1, CityCalendar.cycleDay(-1));
	}
}
