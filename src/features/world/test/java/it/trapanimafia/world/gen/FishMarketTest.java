package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.gen.FishMarket.Part;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The exedra of the old Mercato del Pesce (TF-19) on its real outline: its arches, the porch behind them, the stalls. */
class FishMarketTest {
	private static final int[][] SIDES = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
	private static FishMarket market;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = FishMarketTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			CityData data = CityDataIO.read(in);
			market = FishMarket.of(data);
		}
		assertNotNull(market, "the Mercato del Pesce and its fountain are in the data");
		draw();
	}

	/** The plan of the market on the block grid, in the test log. */
	private static void draw() {
		int[] fountain = market.fountain();
		double[] vendor = market.vendor();
		for (int z = market.minZ() - 1; z <= market.maxZ() + 1; z++) {
			StringBuilder row = new StringBuilder();
			for (int x = market.minX() - 1; x <= market.maxX() + 1; x++) {
				char c = switch (market.part(x, z)) {
					case NONE -> ' ';
					case PILLAR -> 'O';
					case ARCH -> market.archRise(x, z) == 2 ? 'n' : 'r';
					case PORCH -> market.stall(x, z) == null ? market.lantern(x, z) ? '*' : '.' : market.stall(x, z) == FishMarket.Stall.COUNTER ? 'B' : 'c';
					case BACK_WALL -> market.door(x, z) ? 'D' : market.window(x, z) ? 'w' : '#';
					case OUTER_WALL -> '%';
					case ROOM -> '-';
				};
				row.append(x == fountain[0] && z == fountain[1] ? 'F' : x == Math.floor(vendor[0]) && z == Math.floor(vendor[1]) ? 'P' : c);
			}
			System.out.println("mercato " + row);
		}
	}

	private static Map<Part, Integer> count() {
		Map<Part, Integer> out = new EnumMap<>(Part.class);
		for (int z = market.minZ(); z <= market.maxZ(); z++) {
			for (int x = market.minX(); x <= market.maxX(); x++) {
				out.merge(market.part(x, z), 1, Integer::sum);
			}
		}
		return out;
	}

	@Test
	void theExedraHasTenArchesAndTheWesternWingFive() {
		// counted on the photograph of the square by night (Wikimedia Commons, A. Albini, 2016): ten on the curve
		assertEquals(Set.of(5, 10), new HashSet<>(market.bays()), "arches of each run: " + market.bays());
		assertEquals(10, market.exedra()[1], "the exedra is the longest run");
	}

	@Test
	void everyPartOfTheMarketIsThere() {
		Map<Part, Integer> n = count();
		assertTrue(n.get(Part.PILLAR) >= 16, "pillars, one more than the arches: " + n);
		assertTrue(n.get(Part.ARCH) >= 35, "columns under the arches: " + n);
		assertTrue(n.get(Part.PORCH) >= 180, "the porch: " + n);
		assertTrue(n.get(Part.ROOM) >= 60, "the rooms behind: " + n);
	}

	/** On foot from the square one enters under every arch and walks the whole porch; the walls stop one everywhere else. */
	@Test
	void everyArchLeadsFromTheSquareIntoOnePorch() {
		int[] f = market.fountain();
		Set<Long> seen = new HashSet<>();
		ArrayDeque<int[]> next = new ArrayDeque<>();
		next.add(f);
		while (!next.isEmpty()) {
			int[] c = next.poll();
			Part part = market.part(c[0], c[1]);
			boolean walkable = part == Part.NONE && Math.hypot(c[0] - f[0], c[1] - f[1]) < 34 && c[1] > 38 || part == Part.ARCH || part == Part.PORCH;
			if (!walkable || !seen.add((long) c[0] << 32 | c[1] & 0xFFFFFFFFL)) {
				continue;
			}
			for (int[] d : SIDES) {
				next.add(new int[] {c[0] + d[0], c[1] + d[1]});
			}
		}
		int bay = 0;
		for (int[] c : market.bayCentres()) {
			assertNotNull(c, "the porch behind arch " + bay);
			assertTrue(seen.contains((long) c[0] << 32 | c[1] & 0xFFFFFFFFL), "the porch behind arch " + bay + " is reached from the square");
			bay++;
		}
		assertEquals(15, bay, "one bay to an arch");
		for (int z = market.minZ(); z <= market.maxZ(); z++) {
			for (int x = market.minX(); x <= market.maxX(); x++) {
				if (market.part(x, z) == Part.PORCH || market.part(x, z) == Part.ARCH) {
					assertTrue(seen.contains((long) x << 32 | z & 0xFFFFFFFFL), "open column cut off at " + x + "," + z);
				}
			}
		}
	}

	@Test
	void theDoorsOfTheBackWallOpenOnThePorch() {
		int doors = 0, windows = 0;
		for (int z = market.minZ(); z <= market.maxZ(); z++) {
			for (int x = market.minX(); x <= market.maxX(); x++) {
				if (market.door(x, z) || market.window(x, z)) {
					assertEquals(Part.BACK_WALL, market.part(x, z));
					doors += market.door(x, z) ? 1 : 0;
					windows += market.window(x, z) ? 1 : 0;
					int[] out = market.towardsSquare(x, z);
					if (market.door(x, z)) {
						assertEquals(Part.PORCH, market.part(x + out[0], z + out[1]), "in front of the door at " + x + "," + z);
					}
				}
			}
		}
		assertTrue(doors >= 6 && windows >= 5, doors + " doors, " + windows + " windows");
	}

	@Test
	void theFishIsUnderThePorchAndWhoCriesItInFrontOfTheMiddleArch() {
		assertTrue(market.stalls() >= 9, "counters and crates: " + market.stalls());
		double[] v = market.vendor();
		int x = (int) Math.floor(v[0]), z = (int) Math.floor(v[1]);
		assertEquals(Part.NONE, market.part(x, z), "the place is in the square, in front of the arches");
		int[] f = market.fountain();
		assertTrue(v[2] * (f[0] + 0.5 - v[0]) + v[3] * (f[1] + 0.5 - v[1]) > 0, "looking towards the fountain");
		assertEquals(Part.NONE, market.part(f[0], f[1]), "the fountain is in the square");
	}

	@Test
	void theArchesAreRoundedTowardsTheirPillars() {
		List<int[]> sides = new java.util.ArrayList<>();
		for (int z = market.minZ(); z <= market.maxZ(); z++) {
			for (int x = market.minX(); x <= market.maxX(); x++) {
				if (market.part(x, z) == Part.ARCH) {
					assertTrue(market.archRise(x, z) == 1 || market.archRise(x, z) == 2);
					int[] d = market.towardsPillar(x, z);
					assertEquals(1, Math.abs(d[0]) + Math.abs(d[1]), "one side of the column");
					if (market.archRise(x, z) == 1) {
						sides.add(d);
					}
				}
			}
		}
		assertFalse(sides.isEmpty(), "the sides of the arches come down");
	}
}
