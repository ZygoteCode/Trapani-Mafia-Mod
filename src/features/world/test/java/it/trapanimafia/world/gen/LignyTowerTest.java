package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shape of the Torre di Ligny (TF-19) on its real outline: walls that draw in, the terrace, the way in and up. */
class LignyTowerTest {
	private static LignyTower tower;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = LignyTowerTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			CityData data = CityDataIO.read(in);
			tower = LignyTower.of(data, new CityIndex(data));
		}
		assertNotNull(tower, "the Torre di Ligny is in the data");
		draw();
	}

	/** The plan of the tower on the block grid, in the test log. */
	private static void draw() {
		for (int z = tower.minZ() - 1; z <= tower.maxZ() + 1; z++) {
			StringBuilder row = new StringBuilder();
			for (int x = tower.minX() - 1; x <= tower.maxX() + 1; x++) {
				int[] ladder = tower.ladder();
				int ring = tower.ring(x, z);
				row.append(tower.door(x, z) ? 'D' : tower.onPassage(x, z) ? ':' : x == ladder[0] && z == ladder[1] ? 'H' : tower.garitta(x, z) ? 'G'
						: tower.window(x, z) ? 'W' : tower.embrasure(x, z) ? 'w' : tower.rail(x, z) ? '#' : ring < 0 ? ' ' : ring == LignyTower.INSIDE ? '.' : (char) ('0' + ring));
			}
			System.out.println("ligny " + row);
		}
	}

	private static List<int[]> columns() {
		List<int[]> out = new ArrayList<>();
		for (int z = tower.minZ() - 2; z <= tower.maxZ() + 2; z++) {
			for (int x = tower.minX() - 2; x <= tower.maxX() + 2; x++) {
				out.add(new int[] {x, z});
			}
		}
		return out;
	}

	@Test
	void theWallIsThreeRingsThickAtTheFootAndLeavesRoomInside() {
		int[] count = new int[4];
		for (int[] c : columns()) {
			int ring = tower.ring(c[0], c[1]);
			if (ring >= 0) {
				count[ring]++;
			}
		}
		// about 13 x 13 metres
		int all = count[0] + count[1] + count[2] + count[3];
		assertTrue(all >= 150 && all <= 190, "columns of the tower: " + all);
		for (int ring = 0; ring < 3; ring++) {
			assertTrue(count[ring] >= 25, "ring " + ring + ": " + count[ring]);
		}
		assertTrue(count[LignyTower.INSIDE] >= 25, "room inside: " + count[LignyTower.INSIDE]);
	}

	/** Steps in all eight directions do not get from the rooms past the inner wall, nor past the balustrade. */
	@Test
	void theBalustradeClosesTheTerraceAllRound() {
		Set<Long> seen = new HashSet<>();
		ArrayDeque<int[]> next = new ArrayDeque<>();
		next.add(tower.middle());
		while (!next.isEmpty()) {
			int[] c = next.poll();
			if (!seen.add((long) c[0] << 32 | c[1] & 0xFFFFFFFFL)) {
				continue;
			}
			assertTrue(tower.ring(c[0], c[1]) >= 2, "off the terrace at " + c[0] + "," + c[1]);
			for (int dz = -1; dz <= 1; dz++) {
				for (int dx = -1; dx <= 1; dx++) {
					if (!tower.rail(c[0] + dx, c[1] + dz)) {
						next.add(new int[] {c[0] + dx, c[1] + dz});
					}
				}
			}
		}
	}

	@Test
	void theDoorLeadsThroughTheWallIntoTheRooms() {
		List<int[]> passage = tower.passage();
		assertTrue(passage.size() >= 2 && passage.size() <= 7, "the way in is " + passage.size() + " columns long");
		int[] door = passage.getFirst(), last = passage.getLast();
		assertTrue(tower.door(door[0], door[1]), "it begins at the door");
		assertEquals(0, tower.ring(door[0], door[1]), "the door is on the outer ring");
		boolean reaches = false;
		for (int[] d : new int[][] {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
			reaches |= tower.ring(last[0] + d[0], last[1] + d[1]) == LignyTower.INSIDE;
		}
		assertTrue(reaches, "it ends at the rooms");
	}

	@Test
	void theLadderHangsOnTheInnerWallAndNoWindowTakesItsHold() {
		int[] l = tower.ladder();
		assertEquals(LignyTower.INSIDE, tower.ring(l[0], l[1]), "the ladder is in the rooms");
		assertEquals(2, tower.ring(l[0], l[1] - 1), "against the inner wall, which rises to the terrace");
		assertFalse(tower.window(l[0], l[1] - 1) || tower.embrasure(l[0], l[1] - 1) || tower.onPassage(l[0], l[1] - 1), "solid all the way up");
	}

	@Test
	void fourGaritteStandAtTheCornersAndEverySideHasWindows() {
		assertEquals(4, tower.garitte(), "one garitta at each corner of the terrace");
		List<int[]> at = new ArrayList<>();
		for (int[] c : columns()) {
			if (tower.garitta(c[0], c[1])) {
				assertTrue(tower.rail(c[0], c[1]), "on the edge of the terrace");
				for (int[] other : at) {
					assertTrue(Math.hypot(c[0] - other[0], c[1] - other[1]) >= 6, "a side apart from each other");
				}
				at.add(c);
			}
			if (tower.window(c[0], c[1])) {
				assertEquals(2, tower.ring(c[0], c[1]), "the windows are in the inner wall, above the second step");
			}
		}
		assertTrue(tower.windows() >= 6, "windows of the top storey: " + tower.windows());
	}

	@Test
	void everyStepOfTheBatterSlopesTowardsTheTower() {
		for (int[] c : columns()) {
			int ring = tower.ring(c[0], c[1]);
			if (ring == 0 || ring == 1) {
				int[] in = tower.inward(c[0], c[1]);
				assertTrue(tower.ring(c[0] + in[0], c[1] + in[1]) >= ring, "the step at " + c[0] + "," + c[1] + " turns its high side inwards");
			}
		}
	}
}
