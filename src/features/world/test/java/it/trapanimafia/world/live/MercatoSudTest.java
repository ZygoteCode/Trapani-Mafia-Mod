package it.trapanimafia.world.live;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weekly market in its second place: the ground of Fontanelle Sud has room for it. */
class MercatoSudTest {
	@Test
	void thereIsRoom() throws Exception {
		CityData data;
		try (InputStream in = MercatoSudTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		CityIndex index = new CityIndex(data);
		int best = 0;
		if (System.getenv("TRAPANI_MERCATO") != null) {
			for (int z = 480; z <= 1000; z += 6) {
				for (int x = 2560; x <= 3340; x += 6) {
					int n = Fairs.room(data, index, x, z);
					if (n > best || n >= 40) {
						best = Math.max(best, n);
						System.out.println("posto " + x + "," + z + ": " + n);
					}
				}
			}
		}
		int here = Fairs.room(data, index, Fairs.SOUTH_X, Fairs.SOUTH_Z), there = Fairs.room(data, index, Fairs.MARKET_X, Fairs.MARKET_Z);
		System.out.println("banchi a piazzale Ilio " + there + ", a Fontanelle Sud " + here);
		assertTrue(here >= 32, "stalls at Fontanelle Sud: " + here);
	}
}
