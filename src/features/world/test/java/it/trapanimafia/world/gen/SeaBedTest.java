package it.trapanimafia.world.gen;

import it.trapanimafia.world.gen.SeaBed.Floor;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bottom of the sea (MA-04): meadows and clearings off the coast, mud in the harbour, no grass in the shallows nor in the deep. */
class SeaBedTest {
	private static Map<Floor, Integer> count(int x0, int z0, int depth) {
		Map<Floor, Integer> found = new EnumMap<>(Floor.class);
		for (int z = z0; z < z0 + 300; z += 2) {
			for (int x = x0; x < x0 + 300; x += 2) {
				found.merge(SeaBed.at(x, z, depth), 1, Integer::sum);
			}
		}
		return found;
	}

	@Test
	void thePosidoniaGrowsWhereThereIsLight() {
		Map<Floor, Integer> middle = count(-1500, -1500, 12);
		double meadow = middle.getOrDefault(Floor.MEADOW, 0) / 22500.0, rock = middle.getOrDefault(Floor.ROCK, 0) / 22500.0;
		assertTrue(meadow > 0.25 && meadow < 0.7, "meadows at twelve metres: " + meadow);
		assertTrue(rock > 0.02 && rock < 0.3, "ledges: " + rock);
		assertTrue(middle.getOrDefault(Floor.SAND, 0) > 2000, "clearings of sand: " + middle);
		assertEquals(0, count(-1500, -1500, 2).getOrDefault(Floor.MEADOW, 0), "no meadow where one wades");
		assertEquals(0, count(-1500, -1500, 50).getOrDefault(Floor.MEADOW, 0), "nor in the dark");
	}

	@Test
	void theHarbourIsMuddy() {
		Map<Floor, Integer> port = count(-300, 520, 9);
		assertTrue(port.getOrDefault(Floor.MUD, 0) > 11000 && !port.containsKey(Floor.MEADOW), "the bottom of the harbour: " + port);
	}
}
