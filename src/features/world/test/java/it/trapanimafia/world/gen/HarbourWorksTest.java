package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pontoons of the harbour (TF-21) on the real piers: one walks from the quay to their end, and the boats lie free of them. */
class HarbourWorksTest {
	private static CityData data;
	private static HarbourWorks works;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = HarbourWorksTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		works = HarbourWorks.of(data);
	}

	private static List<Road> pontoons() {
		return data.roads().stream().filter(HarbourWorks::floating).toList();
	}

	@Test
	void thePontoonsAreTheOnesOfTheMarinas() {
		long moles = data.roads().stream().filter(r -> r.kind() == RoadKind.PIER && !HarbourWorks.floating(r)).count();
		assertTrue(pontoons().size() >= 20 && pontoons().size() <= 30, "pontoons: " + pontoons().size());
		assertTrue(moles >= 5, "moles and piers of masonry: " + moles);
	}

	/** No step higher than half a block between two boards side by side, nor from the last one to the quay. */
	@Test
	void oneWalksFromTheQuayToTheEnd() {
		int boards = 0, landings = 0;
		List<String> wrong = new ArrayList<>();
		for (int z = 290; z < 530; z++) {
			for (int x = -1240; x < 800; x++) {
				int floor = works.floor(x, z);
				if (floor == 0) {
					continue;
				}
				boards++;
				assertTrue(!data.landMask().isLand(x, z), "boards on the quay at " + x + "," + z);
				for (int[] d : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
					int nx = x + d[0], nz = z + d[1], next = works.floor(nx, nz);
					if (next > 0 && Math.abs(next - floor) > 1) {
						wrong.add("a step of " + (next - floor) + " at " + x + "," + z);
					}
					if (data.landMask().isLand(nx, nz)) {
						landings++;
						int paving = 2 * (TerrainModel.groundBlock(nx + 0.5, nz + 0.5) - TrapaniGrid.SEA_SURFACE_Y);
						if (paving - floor > 1 + 1) {
							wrong.add("the quay " + (paving - floor) + " half blocks over the boards at " + x + "," + z);
						}
					}
				}
			}
		}
		System.out.println("pontili: " + pontoons().size() + ", " + boards + " columns of boards, " + landings + " on the quay");
		assertTrue(boards > 2000 && landings > 10, "boards " + boards + ", landings " + landings);
		assertTrue(wrong.size() <= landings / 10, wrong.size() + ": " + wrong.stream().limit(6).toList());
	}

	@Test
	void theBoatsLieFreeOfBoardsAndPiles() {
		CityIndex index = new CityIndex(data);
		int boats = 0;
		for (int cx = -80; cx <= 50; cx++) {
			for (int cz = 18; cz <= 33; cz++) {
				for (double[] s : HarbourBoats.spots(data, index, cx * 16, cz * 16)) {
					int x = (int) Math.floor(s[0]), z = (int) Math.floor(s[1]);
					if (pontoons().stream().noneMatch(r -> r.line().distance(s[0] * 10, s[1] * 10) < 40)) {
						continue;
					}
					boats++;
					assertTrue(works.floor(x, z) == 0 && !works.pile(x, z), "a boat on a pontoon at " + x + "," + z);
				}
			}
		}
		assertTrue(boats > 60, "gozzi along the pontoons: " + boats);
	}
}
