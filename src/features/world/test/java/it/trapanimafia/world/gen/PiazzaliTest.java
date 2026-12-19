package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Piazzali.Ground;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The open ground the map says nothing of (Piazzali), on the real data: no lawns on the quays nor in the old town, gardens and country as they are. */
class PiazzaliTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = PiazzaliTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	private static Ground at(int x, int z) {
		return Piazzali.of(data, index, x, z);
	}

	@Test
	void thePlacesOfThePhotographs() {
		assertEquals(Ground.QUAY, at(-391, 449), "the edge of the quay before Viale Regina Elena");
		assertEquals(Ground.PAVERS, at(-427, 377), "between the beds of Viale Regina Elena");
		assertEquals(Ground.ASPHALT, at(1030, 391), "Piazzale Ilio");
		assertEquals(Ground.EARTH, at(318, 392), "the lawn under the Bastione dell'Impossibile");
		assertEquals(Ground.PAVING, at(-433, 346), "behind the houses of Via Torrearsa");
	}

	/** Every bare column of the harbour and of the old town is paved; what the map calls a lawn stays one, for it is not asked. */
	@Test
	void noLawnOnTheQuaysNorInTheOldTown() {
		Map<Ground, Integer> found = new EnumMap<>(Ground.class);
		int lawns = 0;
		for (int z = -60; z < 520; z += 3) {
			for (int x = -880; x < 260; x += 3) {
				if (!data.landMask().isLand(x, z) || mapped(x, z) || built(x, z) || x > 100 && z < 230 || x > 205 && z < 440) {
					continue;
				}
				Ground g = at(x, z);
				found.merge(g, 1, Integer::sum);
				lawns += g == Ground.EARTH ? 1 : 0;
			}
		}
		System.out.println("ground of the old town and of the quays: " + found);
		assertTrue(found.getOrDefault(Ground.QUAY, 0) > 600 && found.getOrDefault(Ground.PAVING, 0) > 2000, "slabs and paving: " + found);
		assertEquals(0, lawns, "no grass where there was never any");
	}

	@Test
	void aLowHouseOutOfTownKeepsItsGardenAndABlockOfFlatsHasAYard() {
		int yards = 0, gardens = 0;
		for (int b = 0; b < data.buildings().size(); b += 7) {
			Building bd = data.buildings().get(b);
			int x = Math.floorDiv(bd.shape().minX, 10) - 4, z = Math.floorDiv(bd.shape().minZ + bd.shape().maxZ, 20);
			if (x < 1200 || x > 4200 || !data.landMask().isLand(x, z) || mapped(x, z) || built(x, z)) {
				continue;
			}
			double near = Piazzali.house(data, index.buildings(x - 8, z - 8, x + 8, z + 8), x, z, Piazzali.YARD);
			Ground g = at(x, z);
			assertEquals(near <= Piazzali.YARD ? Ground.YARD : Ground.EARTH, g, "at " + x + "," + z);
			yards += g == Ground.YARD ? 1 : 0;
			gardens += g == Ground.EARTH ? 1 : 0;
		}
		System.out.println("beside the houses of the new town: " + yards + " yards, " + gardens + " gardens");
		assertTrue(yards > 100 && gardens > 100, yards + " yards, " + gardens + " gardens");
	}

	private static boolean mapped(int x, int z) {
		for (int a : index.areas(x, z, x, z)) {
			var area = data.areas().get(a);
			if (area.kind() != AreaKind.RESIDENTIAL && area.shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	private static boolean built(int x, int z) {
		for (int b : index.buildings(x, z, x, z)) {
			if (data.buildings().get(b).shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}
}
