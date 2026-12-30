package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.AreaKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the photographs correct in the map (phase 33): the way to the Torre di Ligny, the great ficus of the Villa. */
class RitocchiTest {
	private static CityData data;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = RitocchiTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			data = CityDataIO.read(in);
		}
	}

	@Test
	void theWayToLignyIsPavedBetweenTwoLowParapets() {
		long low = data.barriers().stream().filter(b -> (b.osmRef() == 416459859L || b.osmRef() == 416459860L) && b.height() == 1).count();
		assertEquals(2, low, "the two parapets are as high as a seat");
		for (int[] at : new int[][] {{-1340, -146}, {-1370, -186}, {-1396, -222}}) {
			assertTrue(data.areas().stream().anyMatch(a -> a.kind() == AreaKind.PEDESTRIAN && a.shape().containsBlock(at[0], at[1])), "paved at " + at[0] + ", " + at[1]);
		}
	}

	@Test
	void theGreatFicusStandsWhereItIsInThePhotographAndAlone() {
		var big = data.trees().stream().filter(t -> "Ficus macrophylla".equals(data.string(t.species()))).toList();
		assertEquals(1, big.size());
		CityFeatures.Tree ficus = big.getFirst();
		assertEquals(TreeKind.FICUS_GRANDE, TreeKind.of(data.string(ficus.species())));
		assertEquals(279, ficus.blockX());
		assertEquals(46, ficus.blockZ());
		assertTrue(data.trees().stream().noneMatch(t -> t != ficus && Math.hypot(t.blockX() - 279, t.blockZ() - 46) < 6), "no other tree under it");
	}
}
