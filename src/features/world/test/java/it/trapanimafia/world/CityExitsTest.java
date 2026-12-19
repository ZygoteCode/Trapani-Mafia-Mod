package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The gates of the comune on the bundled dataset: roads towards the south and the east leave it, outside it. */
class CityExitsTest {
	private static CityData data;
	private static List<CityExits.Exit> exits;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = CityExitsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		exits = CityExits.of(data);
		for (CityExits.Exit e : exits) {
			System.out.println("gate: " + e);
		}
	}

	@Test
	void mainRoadsLeaveTheComune() {
		assertTrue(exits.size() >= 3, "gates: " + exits.size());
		for (CityExits.Exit e : exits) {
			// the points are road vertices: the block they fall in may lie a step across the boundary
			assertTrue(!data.comune().containsBlock(e.x(), e.z()) || near(e.x(), e.z()), "gate outside the comune: " + e);
			assertTrue(data.comune().containsBlock(e.inX(), e.inZ()) || near(e.inX(), e.inZ()), "the road's last point inside the comune: " + e);
			assertTrue(e.x() >= data.regionMinX() && e.x() <= data.regionMaxX() && e.z() >= data.regionMinZ() && e.z() <= data.regionMaxZ(),
					"gate inside the generated region: " + e);
		}
	}

	private static boolean near(int x, int z) {
		return data.comune().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) < 20;
	}

	@Test
	void theSouthAndTheEastHaveDifferentGates() {
		CityExits.Exit south = CityExits.toward(exits, -500, 300, 0, 1);
		CityExits.Exit east = CityExits.toward(exits, -500, 300, 1, 0);
		assertNotNull(south);
		assertNotNull(east);
		System.out.println("south: " + south + "\neast: " + east + "\nnorth-east: " + CityExits.toward(exits, -500, 300, 1, -1));
		assertNotEquals(south, east);
		assertTrue(south.z() > 300, "the southern gate lies south of the centre: " + south);
		assertTrue(east.x() > -500, "the eastern gate lies east of the centre: " + east);
	}
}
