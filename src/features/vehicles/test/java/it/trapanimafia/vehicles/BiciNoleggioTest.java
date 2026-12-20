package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bike sharing of phase 19 [UL-25]: the fare, the ceiling, the return, the path inside the wall, the stations. */
class BiciNoleggioTest {
	@Test
	void theFareAndTheCeiling() {
		assertEquals(0, BiciNoleggio.minutes(0));
		assertEquals(1, BiciNoleggio.minutes(1), "a started minute counts whole");
		assertEquals(60, BiciNoleggio.minutes(1000), "a thousand ticks are an hour of the game");
		assertEquals(BiciNoleggio.UNLOCK + 10 * BiciNoleggio.PER_MINUTE, BiciNoleggio.cost(10, false, 0));
		assertEquals(BiciNoleggio.DAY_CAP, BiciNoleggio.cost(100_000, false, 0), "never more than the ceiling of the day");
		assertEquals(BiciNoleggio.DAY_CAP - 700, BiciNoleggio.cost(100, false, 700), "what is left of the ceiling");
		assertEquals(0, BiciNoleggio.cost(100, false, BiciNoleggio.DAY_CAP), "past the ceiling the ride is free");
		assertEquals(BiciNoleggio.OUTSIDE, BiciNoleggio.cost(100, true, BiciNoleggio.DAY_CAP), "the fetching is paid all the same");
		assertTrue(BiciNoleggio.cost(10, true, 0) > BiciNoleggio.cost(10, false, 0));
	}

	@Test
	void theReturn() {
		List<double[]> stations = List.of(new double[] {0, 0}, new double[] {100, 0});
		assertEquals(1, BiciNoleggio.nearest(stations, 80, 3));
		assertTrue(BiciNoleggio.atStation(stations, 2, 2));
		assertFalse(BiciNoleggio.atStation(stations, 10, 0), "away from the stations");
		assertEquals(-1, BiciNoleggio.nearest(List.of(), 0, 0));
	}

	@Test
	void thePathRunsInsideTheWall() {
		// a wall along x with the sea to the north (z smaller): the left normal of (1, 0) is (0, 1), so the sea is on side -1
		double[] xs = {0, 50, 100}, zs = {0, 0, 0};
		List<double[]> path = BiciNoleggio.path(xs, zs, -1);
		assertEquals(3, path.size());
		for (double[] p : path) {
			assertEquals(BiciNoleggio.INSIDE, p[1], 1e-9, "on the side of the street, away from the sea");
		}
		assertEquals(100, BiciNoleggio.length(path), 1e-9);
		double[] mid = BiciNoleggio.at(path, 25);
		assertEquals(25, mid[0], 1e-9);
		assertEquals(1, mid[2], 1e-9, "heading east");
		List<double[]> stations = BiciNoleggio.stations(path);
		assertEquals(4, stations.size());
		for (int k = 1; k < stations.size(); k++) {
			assertTrue(stations.get(k)[0] > stations.get(k - 1)[0], "in order along the path");
		}
		assertEquals(BiciNoleggio.at(path, 1e9)[0], 100, 1e-9, "beyond the end, the end");
	}
}
