package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.signals.Crossings.Crossing;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrossingsTest {
	@Test
	void zebraCrossingsComeFromTheRealData() throws Exception {
		CityData data;
		try (InputStream in = CrossingsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		CityIndex index = new CityIndex(data);
		List<Crossing> plan = Crossings.plan(data, index);
		assertTrue(plan.size() >= 20, "zebra crossings on carriageways: " + plan.size());
		for (Crossing c : plan) {
			assertEquals(1.0, Math.hypot(c.axisX(), c.axisZ()), 1e-6);
			assertTrue(c.halfWidth() >= 1.5);
		}
	}

	@Test
	void stripesRunAlongTheStreetAndAlternateAcrossIt() {
		// an east-west street 8 blocks wide, crossing at (100.5, 0.5)
		Crossing c = new Crossing(100.5, 0.5, 1, 0, 4);
		int white = 0;
		for (int z = -3; z <= 3; z++) {
			boolean stripe = Crossings.stripe(c, 100, z);
			assertEquals(stripe, Crossings.stripe(c, 101, z), "a stripe is long along the street");
			assertEquals(stripe, Crossings.stripe(c, 99, z));
			assertTrue(stripe != Crossings.stripe(c, 100, z + 1) || z == 3, "stripes alternate across the street at " + z);
			white += stripe ? 1 : 0;
		}
		assertTrue(white >= 3, "white stripes across the width: " + white);
		assertFalse(Crossings.stripe(c, 104, 0), "nothing beyond the crossing along the street");
		assertFalse(Crossings.stripe(c, 100, 5), "nothing on the sidewalk");
		assertTrue(Crossings.touches(c, 96, -16, 111, -1));
		assertFalse(Crossings.touches(c, 0, 0, 15, 15));
	}
}
