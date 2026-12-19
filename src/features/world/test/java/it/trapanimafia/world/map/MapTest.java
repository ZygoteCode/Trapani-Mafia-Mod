package it.trapanimafia.world.map;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.route.Directions;
import it.trapanimafia.world.route.StreetGraph;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The map of the minimap and of the phone (NC-13), looked at pixel by pixel. */
class MapTest {
	private static CityRepository.Loaded city;
	private static final Map<String, int[]> TILES = new HashMap<>();

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	private static int[] tile(int level, int tx, int tz) {
		return TILES.computeIfAbsent(level + "," + tx + "," + tz, k -> MapTile.draw(city.data(), city.index(), level, tx, tz));
	}

	private static int at(MapView v, double x, double z) {
		double[] p = v.place(x, z);
		return v.px[(int) p[1] * v.w + (int) p[0]];
	}

	private static boolean blue(int c) {
		return (c & 0xFF) > (c >> 16 & 0xFF) + 25;
	}

	@Test
	void theSeaIsBlueAndTheMonumentsAreRed() {
		MapView v = new MapView(300, 300, false);
		v.map(MapTest::tile, -300, 0, 1, 180);
		assertTrue(blue(at(v, -300, -120)), "the sea off the old fish market");
		int[] mid = it.trapanimafia.world.CityLocator.landmarkCentroid(city, it.trapanimafia.world.city.CityEnums.Landmark.MERCATO_PESCE);
		int red = 0;
		for (int dx = -30; dx <= 30; dx++) {
			for (int dz = -15; dz <= 15; dz++) {
				int c = at(v, mid[0] + dx, mid[1] + dz);
				red += (c >> 16 & 0xFF) > 170 && (c >> 8 & 0xFF) < 120 ? 1 : 0;
			}
		}
		assertTrue(red > 300, "the crescent of the market in red: " + red);
	}

	/** Whichever way the map is turned a place is where {@link MapView#place} says, and {@link MapView#under} is its inverse. */
	@Test
	void turningTheMap() {
		MapView v = new MapView(160, 160, true);
		for (double yaw = -180; yaw < 180; yaw += 37) {
			v.map((l, x, z) -> null, 100, 50, 0.8, yaw);
			for (double[] p : new double[][] {{120, 40}, {90, 80}, {100, 50}}) {
				double[] s = v.place(p[0], p[1]), back = v.under(s[0], s[1]);
				assertEquals(p[0], back[0], 1e-6);
				assertEquals(p[1], back[1], 1e-6);
			}
			// what is in front of who looks is up
			double a = Math.toRadians(yaw);
			double[] ahead = v.place(100 - Math.sin(a) * 20, 50 + Math.cos(a) * 20);
			assertEquals(80, ahead[0], 1e-6);
			assertTrue(ahead[1] < 80, "ahead is up");
		}
		// with the north up the east is on the right
		v.map((l, x, z) -> null, 0, 0, 1, 180);
		assertTrue(v.place(10, 0)[0] > 80 && v.place(0, 10)[1] > 80);
	}

	@Test
	void theWayIsDrawnInBlueAndTheGoalStaysInSight() {
		StreetGraph.Path path = StreetGraph.of(city.data(), city.index()).walk(-380, 210, 250, 40);
		MapView v = new MapView(172, 172, true);
		v.map(MapTest::tile, -380, 210, 0.5, 90);
		v.route(path, Directions.along(path), 5, 6);
		v.pins(List.of(new MapView.Pin(250, 40, 0xE53935, true), new MapView.Pin(255, 40, 0x00FF00, false)), 6);
		int way = 0, red = 0, green = 0;
		for (int c : v.px) {
			way += (c & 0xFFFFFF) == 0x2F7BF0 ? 1 : 0;
			red += (c & 0xFFFFFF) == 0xE53935 ? 1 : 0;
			green += (c & 0xFFFFFF) == 0x00FF00 ? 1 : 0;
		}
		assertTrue(way > 100, "the way: " + way);
		assertTrue(red > 20, "the goal on the rim: " + red);
		assertEquals(0, green, "a place that need not stay is not drawn from afar");
	}

	/** The names stand inside the map, the important ones are there, none over another. */
	@Test
	void namesOnTheMap() {
		for (double blocks : new double[] {0.35, 0.6, 1, 1.7, 3, 5.2, 9, 16, 28}) {
			List<MapLabels.Label> labels = MapLabels.of(city, -300, 150, blocks, 172, 262, "it_it", s -> s.length() * 4, 6);
			for (MapLabels.Label l : labels) {
				assertTrue(l.x() >= 0 && l.x() <= 172 && l.y() >= 0 && l.y() <= 262, l.text());
			}
			assertEquals(labels.size(), labels.stream().map(MapLabels.Label::text).distinct().count(), "no name twice at " + blocks);
			if (blocks >= 3 && blocks < 20) {
				assertTrue(labels.stream().anyMatch(l -> l.kind() != MapLabels.Kind.STREET), "something to find one's way by at " + blocks);
			}
		}
		assertTrue(MapLabels.of(city, -300, 150, 1.7, 172, 262, "it_it", s -> s.length() * 4, 6).stream().filter(l -> l.kind() == MapLabels.Kind.STREET).count() >= 3);
		assertTrue(MapLabels.of(city, 2500, 0, 28, 172, 262, "it_it", s -> s.length() * 4, 6).stream().anyMatch(l -> l.text().equals("Trapani")));
	}

	@Test
	void aTileIsDrawnQuickly() {
		MapTile.draw(city.data(), city.index(), 1, -2, 1);
		long worst = 0, all = 0;
		int n = 0;
		for (int level = 0; level < MapTile.LEVELS; level++) {
			for (int k = 0; k < 6; k++) {
				long t = System.nanoTime();
				int[] px = MapTile.draw(city.data(), city.index(), level, k % 3 - 1, k / 3);
				long dt = System.nanoTime() - t;
				assertEquals(MapTile.SIZE * MapTile.SIZE, px.length);
				worst = Math.max(worst, dt);
				all += dt;
				n++;
			}
		}
		System.out.printf("a tile takes %.1f ms, %.1f the slowest%n", all / 1e6 / n, worst / 1e6);
		assertTrue(all / 1e6 / n < 80);
	}
}
