package it.trapanimafia.justice;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatrolRouteTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = PatrolRouteTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	@Test
	void officersWalkAStretchOfTheNearestMainStreetOnItsSidewalk() {
		for (String name : List.of("Via Giovanbattista Fardella", "Corso Vittorio Emanuele", "Via Torrearsa")) {
			int[] at = city.streetMidpoint(name);
			assertNotNull(at, name);
			double px = at[0] + 3.5, pz = at[1] + 2.5;
			Road road = PatrolDirector.mainStreetNear(city, px, pz, 60);
			assertNotNull(road, "a main street near " + name);
			double side = road.widthDm() / 20.0 + 1.3;
			List<double[]> route = PatrolDirector.stretch(road.line(), px, pz, PatrolDirector.REACH, side);
			assertTrue(route.size() >= 2, name + ": " + route.size() + " points");
			double length = PatrolDirector.pathLength(route);
			assertTrue(length > 30 && length <= 2 * PatrolDirector.REACH + 2 * side + 1, name + ": stretch of " + length + " blocks");
			for (double[] p : route) {
				// close to the player and off the axis of the street by the sidewalk offset
				assertTrue(Math.hypot(p[0] - px, p[1] - pz) < PatrolDirector.REACH + side + 8, name + ": point too far");
				double off = Math.sqrt(PatrolDirector.nearest(road.line(), p[0], p[1])[0]);
				assertTrue(off > side - 1.0 && off < side + 1.0, name + ": sidewalk offset " + off + " instead of " + side);
			}
		}
	}

	@Test
	void nearestPointOnAPolylineAndItsDistanceAlong() {
		it.trapanimafia.world.city.Polyline2 line = new it.trapanimafia.world.city.Polyline2(new int[]{0, 1000, 1000}, new int[]{0, 0, 500});
		double[] n = PatrolDirector.nearest(line, 40, 3);
		assertEquals(9, n[0], 1e-9);
		assertEquals(40, n[1], 1e-9);
		double[] m = PatrolDirector.nearest(line, 103, 20);
		assertEquals(9, m[0], 1e-9);
		assertEquals(120, m[1], 1e-9);
		List<double[]> s = PatrolDirector.stretch(line, 100, 0, 10, 0);
		assertEquals(20, PatrolDirector.pathLength(s), 1e-9, "the stretch turns the corner");
	}

	@Test
	void noStreetInTheOpenSea() {
		assertNull(PatrolDirector.mainStreetNear(city, -20000, -20000, 60));
	}
}
