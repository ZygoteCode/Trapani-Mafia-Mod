package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.Stagioni;
import it.trapanimafia.world.Verde;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The green of Trapani by the month (Stagioni): the grass of February and the straw of August, the trees in the months without flowers. */
class StagioniTest {
	@BeforeAll
	static void game() throws Exception {
		GameBlocks.containers();
	}

	private static int red(int colour) {
		return colour >> 16 & 255;
	}

	private static int green(int colour) {
		return colour >> 8 & 255;
	}

	@Test
	void theGrassOfTheYear() {
		double[] by = new double[13];
		Set<Double> steps = new HashSet<>();
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			double v = Stagioni.verde(day);
			assertTrue(v >= 0 && v <= 1);
			steps.add(v);
			by[Tempo.mese(day)] = v;
		}
		assertTrue(by[2] > 0.9 && by[8] < 0.1 && by[11] > by[9], "February is green, August is straw, November comes up again");
		assertTrue(steps.size() <= 9, "few steps, for at each the land is drawn anew: " + steps);
		int base = 0xFFA2A55C, winter = Stagioni.erba(base, 1), summer = Stagioni.erba(base, 0);
		assertTrue(red(winter) < green(winter) - 25, "green");
		assertTrue(red(summer) > green(summer), "straw");
		assertEquals(0xFF000000, winter & 0xFF000000, "as opaque as it was");
	}

	@Test
	void theTreesOfTheYear() {
		BlockState coral = Verde.FOGLIE_ERITRINA.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 3);
		Set<Block> seen = new HashSet<>();
		for (int month = 1; month <= 12; month++) {
			Map<Block, Block> now = Stagioni.foglie(month);
			BlockState shown = Stagioni.mostra(coral, now);
			seen.add(shown.getBlock());
			assertEquals(coral.getValue(LeavesBlock.DISTANCE), shown.getValue(LeavesBlock.DISTANCE), "the same place on its branch");
			assertTrue(now.keySet().stream().allMatch(b -> b instanceof LeavesBlock) && now.values().stream().noneMatch(now::containsKey), "a leaf for a leaf, and never twice");
			assertSame(Verde.FOGLIE_OLIVO, Stagioni.mostra(Verde.FOGLIE_OLIVO.defaultBlockState(), now).getBlock(), "the olive is always the same");
		}
		assertEquals(3, seen.size(), "pruned, in flower, without flowers: " + seen);
		assertSame(Verde.FOGLIE_ERITRINA_POTATA, Stagioni.foglie(1).get(Verde.FOGLIE_ERITRINA));
		assertSame(Verde.FOGLIE_AGRUMI_ZAGARA, Stagioni.foglie(4).get(Verde.FOGLIE_AGRUMI));
		assertEquals(null, Stagioni.foglie(1).get(Verde.FOGLIE_AGRUMI), "the oranges are on the trees in the winter");
	}

	@Test
	void theSkyOfTheSeasons() {
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			for (float f : Stagioni.cielo(day)) {
				assertTrue(f > 0.7f && f < 1.3f, "a tinge, not another sky");
			}
		}
		assertNotEquals(Stagioni.cielo(0)[0], Stagioni.cielo(8)[0]);
	}
}
