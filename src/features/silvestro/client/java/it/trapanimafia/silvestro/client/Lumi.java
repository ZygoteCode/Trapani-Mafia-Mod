package it.trapanimafia.silvestro.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The light on the walls (phase 31 [CB-10]): the game lights a room only by its blocks, so where something burns the screen of who looks, and nobody else's, has a block of light in the air for as long as it lasts. The world of the server
 * knows nothing of it: nothing is put, nothing is changed. Few of them, near, and never faster than an eye can bear.
 */
final class Lumi {
	/** So many at most, and no further than this. */
	private static final int INSIEME = 10, VICINO = 56;

	private static final class Lume {
		private final long until;
		private final int level;

		private Lume(long until, int level) {
			this.until = until;
			this.level = level;
		}
	}

	private static final Map<BlockPos, Lume> ACCESI = new HashMap<>();

	private Lumi() {
	}

	/** Lights a point of the air up to a tick, or keeps it lit. */
	static void accendi(ClientLevel level, BlockPos at, int light, long until, double far) {
		Lume old = ACCESI.get(at);
		if (old != null && old.level == light) {
			if (until > old.until) {
				ACCESI.put(at.immutable(), new Lume(until, light));
			}
			return;
		}
		if (light <= 0 || far > VICINO || old == null && (ACCESI.size() >= INSIEME || !level.getBlockState(at).isAir())) {
			return;
		}
		if (level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, Math.min(15, light)), Block.UPDATE_CLIENTS)) {
			ACCESI.put(at.immutable(), new Lume(until, light));
		}
	}

	/** Every tick: those whose time is over go out. */
	static void tick(ClientLevel level, long now) {
		for (Iterator<Map.Entry<BlockPos, Lume>> all = ACCESI.entrySet().iterator(); all.hasNext(); ) {
			Map.Entry<BlockPos, Lume> e = all.next();
			if (now >= e.getValue().until) {
				spegni(level, e.getKey());
				all.remove();
			}
		}
	}

	private static void spegni(ClientLevel level, BlockPos at) {
		BlockState there = level.getBlockState(at);
		if (there.is(Blocks.LIGHT)) { // the server may have put something of its own there meanwhile
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	static void vuota(ClientLevel level) {
		if (level != null) {
			ACCESI.keySet().forEach(at -> spegni(level, at));
		}
		ACCESI.clear();
	}
}
