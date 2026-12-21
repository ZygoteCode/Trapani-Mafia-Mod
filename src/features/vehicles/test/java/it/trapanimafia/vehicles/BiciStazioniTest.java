package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cycle path of the Lungomare Dante Alighieri on the real data (phase 19 [UL-25]): its pieces, its length, the four stations by the street. */
class BiciStazioniTest {
	@Test
	void theSeafrontHasItsPathAndStations() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "bundled city data missing");
		Ciclabile.paths(city);
		List<List<double[]>> pieces = Ciclabile.pieces();
		assertFalse(pieces.isEmpty(), "the walls of the seafront make a path");
		double total = 0;
		for (List<double[]> p : pieces) {
			total += BiciNoleggio.length(p);
		}
		System.out.println("path: " + pieces.size() + " pieces, " + Math.round(total) + " blocks");
		assertTrue(total > 800 && total < 3500, "about the two kilometres of the seafront: " + total);
		List<double[]> stations = Ciclabile.stations();
		assertEquals(BiciNoleggio.STATIONS.length, stations.size());
		for (double[] s : stations) {
			System.out.printf(java.util.Locale.ROOT, "station %.1f %.1f heading %.2f %.2f street %.2f %.2f%n", s[0], s[1], s[2], s[3], s[4], s[5]);
			// towards the street a few blocks is the street of the seafront
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, s[0] + s[4] * 4, s[1] + s[5] * 4, 12);
			assertNotNull(hit, "a street by the station");
			assertEquals(Ciclabile.STREET, hit.name(), "the station is on the seafront");
			assertEquals(1, Math.hypot(s[2], s[3]), 1e-6);
			assertEquals(1, Math.hypot(s[4], s[5]), 1e-6);
		}
		for (int k = 1; k < stations.size(); k++) {
			assertTrue(Math.hypot(stations.get(k)[0] - stations.get(k - 1)[0], stations.get(k)[1] - stations.get(k - 1)[1]) > 100, "the stations spread along the seafront");
		}
		assertEquals(Ciclabile.CYCLISTS, Ciclabile.wanted(7.5), "most in the early morning");
		assertEquals(1, Ciclabile.wanted(12));
		assertEquals(0, Ciclabile.wanted(23), "nobody at night");
		assertEquals(0, Ciclabile.wanted(23, true), "nor on the lane of the avenue");
		assertEquals(Ciclabile.wanted(12) + Ciclabile.LANE_CYCLISTS, Ciclabile.wanted(12, true), "more with the lane of the avenue");
	}
}
