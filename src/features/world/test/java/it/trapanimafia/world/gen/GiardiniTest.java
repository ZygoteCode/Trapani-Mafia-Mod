package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.TreeKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plants the photographs show and the map has not (Giardini): each on open ground, none on another tree; the beds cut for them. */
class GiardiniTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = GiardiniTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void everyPlantHasItsGround() {
		for (Giardini.Pianta p : Giardini.all()) {
			String where = p.kind() + " at " + p.x() + "," + p.z();
			assertTrue(data.landMask().isLand(p.x(), p.z()), where + " is in the sea");
			for (int b : index.buildings(p.x(), p.z(), p.x(), p.z())) {
				assertFalse(data.buildings().get(b).shape().containsBlock(p.x(), p.z()), where + " is in a house");
			}
			for (int r : index.roads(p.x() - 8, p.z() - 8, p.x() + 8, p.z() + 8)) {
				var road = data.roads().get(r);
				assertTrue(!road.kind().carriesCars() || road.line().distance(p.x() * 10 + 5, p.z() * 10 + 5) > road.widthDm() / 2.0, where + " is in a street");
			}
			for (int t : index.trees(p.x(), p.z(), p.x(), p.z())) {
				var tree = data.trees().get(t);
				assertTrue(Math.hypot(tree.blockX() - p.x(), tree.blockZ() - p.z()) >= 2.5, where + " is on a tree of the map at " + tree.blockX() + "," + tree.blockZ());
			}
			for (Giardini.Pianta q : Giardini.all()) {
				assertTrue(q == p || Math.hypot(q.x() - p.x(), q.z() - p.z()) >= 2, where + " is on another at " + q.x() + "," + q.z());
			}
		}
		assertTrue(Giardini.all().stream().filter(p -> p.kind() == TreeKind.WASHINGTONIA).count() >= 6, "the palms of the Casina");
	}

	@Test
	void theBedsAreCutInThePaving() {
		List<Giardini.Pianta> near = Giardini.near(420, 70, 445, 110, 2);
		assertEquals(2, near.size(), "the palm and the young ficus before the station");
		assertTrue(Giardini.bed(near, 432, 84) && Giardini.bed(near, 434, 84) && Giardini.bed(near, 433, 86), "the round bed");
		assertFalse(Giardini.bed(near, 434, 86), "without its corners");
		assertTrue(Giardini.bed(near, 432, 98) && !Giardini.bed(near, 433, 99), "the square one");
		assertFalse(Giardini.bed(Giardini.near(-460, 340, -400, 400, 2), -437, 378), "none in a bed of the map");
	}

	/** A crown turned four ways keeps its blocks round the trunk, never in it. */
	@Test
	void theCrownsGoRoundTheTrunk() {
		for (int[][] crown : new int[][][] {Chiome.DATTERO, Chiome.CANARIE, Chiome.WASHINGTONIA}) {
			for (net.minecraft.core.Direction facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				java.util.Set<String> cells = new java.util.HashSet<>();
				for (int[] o : crown) {
					int[] t = Chiome.turned(o, facing);
					assertEquals(Math.hypot(o[0], o[2]), Math.hypot(t[0], t[2]), 1e-9);
					assertTrue(cells.add(t[0] + "," + t[1] + "," + t[2]), "each in its own cell");
					assertTrue(t[1] >= 0 || t[0] != 0 || t[2] != 0, "not where the trunk is");
				}
			}
		}
	}
}
