package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HarbourBoatsTest {
	@Test
	void boatsAreMooredAlongThePiersOncePerChunk() throws Exception {
		CityData data;
		try (InputStream in = HarbourBoatsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		CityIndex index = new CityIndex(data);
		Set<String> seen = new HashSet<>();
		int total = 0;
		for (int cx = Math.floorDiv(data.regionMinX(), 16); cx <= Math.floorDiv(data.regionMaxX(), 16); cx++) {
			for (int cz = Math.floorDiv(data.regionMinZ(), 16); cz <= Math.floorDiv(data.regionMaxZ(), 16); cz++) {
				List<double[]> spots = HarbourBoats.spots(data, index, cx * 16, cz * 16);
				for (double[] s : spots) {
					assertTrue(s[0] >= cx * 16 && s[0] < cx * 16 + 16 && s[1] >= cz * 16 && s[1] < cz * 16 + 16, "spot inside its chunk");
					assertTrue(seen.add(Math.floor(s[0]) + "," + Math.floor(s[1]) + "," + Math.round(s[2])), "no spot computed by two chunks");
				}
				total += spots.size();
			}
		}
		assertTrue(total >= 40, "mooring spots along the piers and in the marinas: " + total);
		assertEquals(total, seen.size());
	}
}
