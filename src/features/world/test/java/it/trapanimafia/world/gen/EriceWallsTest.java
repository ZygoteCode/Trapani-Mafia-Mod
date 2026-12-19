package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Elymian and Punic walls of Erice (TF-23) on the real dataset and the real terrain. */
class EriceWallsTest {
	private static CityData data;
	private static EriceWalls.Plan plan;
	private static List<Integer> walls;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = EriceWallsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		plan = EriceWalls.plan(data, SeaWalls.plan(data));
		walls = new ArrayList<>();
		for (int w = 0; w < data.barriers().size(); w++) {
			if (plan.wall(w)) {
				walls.add(w);
			}
		}
	}

	@Test
	void theWallsAreTheOnesOfTheMountain() {
		double length = 0;
		for (int w : walls) {
			Barrier b = data.barriers().get(w);
			assertTrue(b.kind() == BarrierKind.CITY_WALL, "only city walls");
			int y = CityTerrain.terrainAt(b.line().x(0) / 10.0, b.line().z(0) / 10.0);
			assertTrue(y > 600, "up on the mountain: " + b.osmRef() + " at " + y);
			length += b.line().lengthMetres();
		}
		assertTrue(length > 500 && length < 900, "about 700 metres are left: " + Math.round(length));
	}

	/** From inside the crest is over a man's head, from outside it is a wall; and it does not jump along the way. */
	@Test
	void theCrestFollowsTheMountain() {
		for (int w : walls) {
			Barrier b = data.barriers().get(w);
			for (int x = b.line().minX / 10 - 1; x <= b.line().maxX / 10 + 1; x++) {
				for (int z = b.line().minZ / 10 - 1; z <= b.line().maxZ / 10 + 1; z++) {
					if (b.line().distance(x * 10.0 + 5, z * 10.0 + 5) > 15) {
						continue;
					}
					int crest = EriceWalls.cell(data, plan, w, x, z).crest(), ground = CityTerrain.terrainY(x, z);
					assertTrue(crest - ground >= 2 && crest - ground <= 11, b.osmRef() + " at " + x + "," + z + ": " + (crest - ground) + " high");
				}
			}
		}
	}

	/** Through every postern one walks in a straight line from one side to the other. */
	@Test
	void thePosternsGoThrough() {
		int found = 0;
		for (int w : walls) {
			Barrier b = data.barriers().get(w);
			for (int x = b.line().minX / 10 - 2; x <= b.line().maxX / 10 + 2; x++) {
				for (int z = b.line().minZ / 10 - 2; z <= b.line().maxZ / 10 + 2; z++) {
					found += b.line().distance(x * 10.0 + 5, z * 10.0 + 5) <= 15 && EriceWalls.cell(data, plan, w, x, z).postern() ? 1 : 0;
				}
			}
		}
		int posterns = walls.stream().mapToInt(w -> plan.posterns()[w].length).sum();
		assertTrue(posterns >= 6 && posterns <= 24, "the six posterns of the books, at least: " + posterns);
		assertTrue(found >= 3 * posterns, "each is as deep as the wall: " + found + " cells for " + posterns);
	}
}
