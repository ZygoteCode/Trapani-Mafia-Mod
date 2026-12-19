package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DriveRouteTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = DriveRouteTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	@Test
	void aTaxiRideAcrossTownFollowsTheCarriageways() {
		int[] from = city.streetMidpoint("Via Giovanbattista Fardella");
		int[] to = city.streetMidpoint("Corso Vittorio Emanuele");
		assertNotNull(from);
		assertNotNull(to);
		List<double[]> path = RouteFinder.drive(city.data(), city.index(), from[0], from[1], to[0], to[1]);
		assertTrue(path.size() > 5, "route vertices: " + path.size());
		double straight = Math.hypot(to[0] - from[0], to[1] - from[1]);
		double length = RouteFinder.length(path);
		assertTrue(length >= straight * 0.9 && length < straight * 3 + 300, "length " + length + " for a straight line of " + straight);
		assertTrue(Math.hypot(path.getFirst()[0] - from[0], path.getFirst()[1] - from[1]) < 30, "starts near the pickup");
		assertTrue(Math.hypot(path.getLast()[0] - to[0], path.getLast()[1] - to[1]) < 30, "ends near the destination");
	}

	@Test
	void oneWayStreetsAreNotDrivenBackwards() {
		int checked = 0;
		for (Road r : city.data().roads()) {
			if (!r.hasFlag(CityEnums.FLAG_ONEWAY) || !RouteFinder.drivable(r) || r.line().size() != 2) {
				continue;
			}
			double len = r.line().lengthMetres();
			if (len < 40 || len > 120) {
				continue;
			}
			int ax = r.line().x(0) / 10, az = r.line().z(0) / 10, bx = r.line().x(1) / 10, bz = r.line().z(1) / 10;
			List<double[]> forward = RouteFinder.drive(city.data(), city.index(), ax, az, bx, bz);
			List<double[]> backward = RouteFinder.drive(city.data(), city.index(), bx, bz, ax, az);
			if (forward.isEmpty()) {
				continue;
			}
			// with the traffic: straight down the street; against it: round the block (or no way at all)
			assertTrue(RouteFinder.length(forward) <= len + 2, "forward along a one-way street: " + RouteFinder.length(forward) + " vs " + len);
			assertTrue(backward.isEmpty() || RouteFinder.length(backward) > len + 5,
					"against a one-way street the route goes round: " + RouteFinder.length(backward) + " vs " + len);
			if (++checked >= 25) {
				break;
			}
		}
		assertTrue(checked >= 5, "one-way streets checked: " + checked);
	}

	@Test
	void footwaysAreNotForCars() {
		for (Road r : city.data().roads()) {
			if (r.kind() == CityEnums.RoadKind.FOOTWAY || r.kind() == CityEnums.RoadKind.STEPS || r.kind() == CityEnums.RoadKind.PEDESTRIAN) {
				assertTrue(!RouteFinder.drivable(r), "no taxis on " + r.kind());
			}
		}
	}
}
