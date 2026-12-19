package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ships and the machines of the port (TF-21) where the real coast leaves room for them. */
class PortoTest {
	private static CityData data;
	private static List<Monument> monuments;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = PortoTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		monuments = Monument.all(data);
	}

	private interface Cell {
		void at(int x, int z, Column c);
	}

	private static void each(Monument m, Cell cell) {
		Column c = new Column();
		for (int z = m.minZ(); z <= m.maxZ(); z++) {
			for (int x = m.minX(); x <= m.maxX(); x++) {
				if (!m.plan(x, z, c).empty()) {
					cell.at(x, z, c);
				}
			}
		}
	}

	/** No hull on the quay, on a pontoon or into another one: the sea under each of her columns. */
	@Test
	void everyShipFloatsInFreeWater() {
		Map<Long, String> taken = new HashMap<>();
		List<String> wrong = new ArrayList<>();
		int ships = 0;
		for (Monument m : monuments) {
			if (!(m instanceof Nave) || m.level(data, null) != it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y) {
				continue;
			}
			ships++;
			Set<String> bad = new HashSet<>();
			each(m, (x, z, c) -> {
				if (!c.solid(0)) {
					return; // what hangs out of her, and the gangway
				}
				if (data.landMask().isLand(x, z)) {
					bad.add("on the land at " + x + "," + z);
				}
				for (Road r : data.roads()) {
					if (r.kind() == RoadKind.PIER && r.line().distance(x * 10.0 + 5, z * 10.0 + 5) < 20) {
						bad.add("on the pier " + r.osmRef() + " at " + x + "," + z);
					}
				}
				String other = taken.put((long) x << 32 | z & 0xFFFFFFFFL, m.name());
				if (other != null) {
					bad.add("into " + other);
				}
			});
			if (!bad.isEmpty()) {
				wrong.add(m.name() + ": " + bad.stream().sorted().limit(4).toList() + " (" + bad.size() + ")");
			}
		}
		assertEquals(1 + 3 + 10 + 1, ships, "ferry, hydrofoils, trawlers, schifazzo");
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
	}

	/** The ships under repair stand on the floor of the floating dock, between its walls. */
	@Test
	void theDockHoldsItsShips() {
		Column d = new Column();
		int up = 0;
		for (Monument m : monuments) {
			if (m instanceof Nave && m.level(data, null) > it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y) {
				up++;
				int raise = m.level(data, null) - it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y;
				Monument dock = monuments.stream().filter(b -> b instanceof BacinoGalleggiante && b.plan((m.minX() + m.maxX()) / 2, (m.minZ() + m.maxZ()) / 2, d).solid(0)).findFirst()
						.orElseThrow(() -> new AssertionError(m.name() + " is in no dock"));
				each(m, (x, z, c) -> {
					dock.plan(x, z, d);
					assertTrue(d.solid(0) && !d.solid(raise) && !d.solid(6), m.name() + " is into the dock at " + x + "," + z);
				});
			}
		}
		assertEquals(3, up, "ships up on the blocks");
	}

	/** From the quay one walks aboard the ferry: the gangway ends on the land, her door is open, her stairs go up to the bridge. */
	@Test
	void oneCanGoAboardTheFerry() {
		Monument ferry = monuments.stream().filter(m -> m instanceof Traghetto).findFirst().orElseThrow();
		Column c = new Column();
		int z = 398 + 8, ashore = 0, gangway = 0; // her bow looks south, the quay is on her left, to the east
		for (int x = -597 + 9; x <= -597 + 14; x++) {
			ferry.plan(x, z, c);
			gangway += c.solid(1) ? 1 : 0;
			ashore += data.landMask().isLand(x, z) ? 1 : 0;
		}
		assertEquals(6, gangway, "the gangway");
		assertTrue(ashore > 0, "the gangway reaches the quay");
		ferry.plan(-597 + 8, z, c);
		assertTrue(!c.solid(2) && !c.solid(3), "the door in her side");
		// three flights, a step to a block, with room for the head
		int steps = 0;
		for (int u = 0; u < 97; u++) {
			for (int v = -8; v <= 8; v++) {
				ferry.plan(-597 - v, 398 + u, c);
				for (int y = 2; y <= 15; y++) {
					if (c.solid(y) && c.get(y).startsWith("trapani_mafia:acciaio_bianco_scala") && c.get(y).contains("half=bottom")) {
						steps++;
						assertTrue(!c.solid(y + 1) && !c.solid(y + 2), "room over the step at " + u + "," + y + "," + v + ": " + c.get(y + 1) + ", " + c.get(y + 2));
					}
				}
			}
		}
		assertEquals(6 + 4 + 4, steps, "steps from the hold to the top");
	}

	/** The slipways go down from the quay into the sea, half a block at a time at most, and the pillars with the names stand on the quays. */
	@Test
	void theSlipwaysReachTheWater() {
		int ramps = 0, names = 0;
		for (Monument m : monuments) {
			if (m instanceof Cippo) {
				names++;
				int[] e = m.entrance();
				assertTrue(data.landMask().isLand(m.minX(), m.minZ()) && data.landMask().isLand(e[0], e[1]), m.name() + " is in the water");
			}
			if (!(m instanceof Scivolo)) {
				continue;
			}
			ramps++;
			int[] e = m.entrance();
			Column c = new Column();
			double before = Double.NaN;
			boolean sea = false;
			for (int k = 1; k < 30; k++) {
				int x = e[0], z = e[1] + k;
				if (m.plan(x, z, c).empty()) {
					continue;
				}
				double top = c.top() + (c.get(c.top()).contains("_slab") ? 0.5 : 1);
				assertTrue(Double.isNaN(before) || before - top <= 0.5 && before >= top, m.name() + ": a step of " + (before - top) + " at " + x + "," + z);
				if (!data.landMask().isLand(x, z)) {
					sea = true;
					assertTrue(top <= 1.01, m.name() + " is out of the water at " + x + "," + z);
				}
				before = top;
			}
			assertTrue(sea && before < 0, m.name() + " ends under the water: " + before);
		}
		assertEquals(3, ramps, "slipways");
		assertEquals(7, names, "names of quays");
	}

	/** What the port has on its quays stands on dry land, and the buoy in the water. */
	@Test
	void theMachinesStandOnTheQuays() {
		int boxes = 0, lights = 0, cranes = 0;
		List<String> wrong = new ArrayList<>();
		for (Monument m : monuments) {
			if (m instanceof Container) {
				boxes++;
			} else if (m instanceof Impianto i) {
				lights += i.name().contains("light") ? 1 : 0;
				cranes += i.name().startsWith("crane") ? 1 : 0;
			} else {
				continue;
			}
			each(m, (x, z, c) -> {
				if (c.solid(1) && data.landMask().isLand(x, z) == m.afloat() && !wrong.contains(m.name())) {
					wrong.add(m.name());
				}
			});
		}
		assertTrue(boxes >= 12, "stacks of containers: " + boxes);
		assertEquals(5, lights, "lights at the ends of the moles");
		assertEquals(2, cranes, "cranes");
		assertTrue(wrong.isEmpty(), "in the wrong element: " + wrong);
	}
}
