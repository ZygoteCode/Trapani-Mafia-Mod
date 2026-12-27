package it.trapanimafia.world.live;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One thing after another in the same place: the second waits for the first to come down, and is not given up for the day. */
class SetUpsTest {
	@BeforeAll
	static void game() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void theSecondWaitsForTheFirst() {
		BlockPos here = new BlockPos(10, 70, 10), there = new BlockPos(40, 70, 40);
		SetUps.Up evening = new SetUps.Up(4, 23.25, 24, List.of(new SetUps.Placed(here.asLong(), Blocks.STONE.defaultBlockState())));
		assertTrue(SetUps.cede(Map.of("sera", evening), Set.of("sera"), Set.of(here), 5, 0.01), "midnight: that of yesterday is about to go");
		assertFalse(SetUps.cede(Map.of("sera", evening), Set.of("sera"), Set.of(there), 5, 0.01), "it is not in the way of who is elsewhere");
		assertFalse(SetUps.cede(Map.of("sera", evening), Set.of("sera"), Set.of(here), 4, 23.5), "while it is its hour, whoever comes finds the place taken");
		assertTrue(SetUps.cede(Map.of("mattina", new SetUps.Up(4, 6, 12, evening.blocks())), Set.of("mattina"), Set.of(here), 4, 12), "one leaves at noon, the other comes at noon");
		assertFalse(SetUps.cede(Map.of(), Set.of(), Set.of(here), 4, 12));
		assertTrue(SetUps.cede(Map.of("in piedi", evening), Set.of("a terra"), Set.of(here), 4, 23.5), "one has been taken away to put the other in its place: that one waits a moment, and is not refused for the day");
	}
}
