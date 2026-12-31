package it.trapanimafia.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;
import java.util.Set;

/**
 * How high the ground is and what stops the rain, in the pieces of world made before our blocks were in the lists of the game (phase 33): there the height of a street was that of the earth under it,
 * and it rained into the houses. A piece that comes back from the disk is looked at, one block a column, and its heights are worked out again if one of them is wrong.
 */
final class Altezze {
	private static final Set<Heightmap.Types> TYPES = EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR);

	private Altezze() {
	}

	static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> {
			if (!fresh && level.dimension() == TrapaniWorld.LEVEL && sbagliate(chunk)) {
				Heightmap.primeHeightmaps(chunk, TYPES);
				chunk.markUnsaved();
			}
		});
	}

	/** Whether over the ground of some column, as it is written down, there is something that would count as ground. */
	static boolean sbagliate(LevelChunk chunk) {
		Heightmap map = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING);
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int c = 0; c < 256; c++) {
			int y = map.getFirstAvailable(c & 15, c >> 4);
			if (y < chunk.getMaxY() && Heightmap.Types.MOTION_BLOCKING.isOpaque().test(chunk.getBlockState(at.set(chunk.getPos().getMinBlockX() + (c & 15), y, chunk.getPos().getMinBlockZ() + (c >> 4))))) {
				return true;
			}
		}
		return false;
	}
}
