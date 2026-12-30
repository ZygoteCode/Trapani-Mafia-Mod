package it.trapanimafia.sanita;

import it.trapanimafia.world.live.Pieces;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The moped on its side after a fall (phase 27 [OS-31]), as long as whoever fell is there: two blocks put on free ground and taken away with the scene. Server thread. */
final class Motorino {
	private static final Map<String, List<BlockPos>> MESSI = new HashMap<>();

	private Motorino() {
	}

	static void mette(ServerLevel city, int x, int y, int z, String key) {
		Map<BlockPos, BlockState> piece = new Pieces().add("motorino_a_terra", x, y, z, Math.floorMod(x * 31 + z, 4)).blocks();
		if (piece.isEmpty() || !piece.keySet().stream().allMatch(p -> it.trapanimafia.world.Arrivo.ce(city, p) && city.getBlockState(p).isAir() && city.getBlockState(p.below()).isFaceSturdy(city, p.below(), net.minecraft.core.Direction.UP))) {
			return;
		}
		piece.forEach((p, s) -> city.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		MESSI.put(key, new ArrayList<>(piece.keySet()));
	}

	static void leva(ServerLevel city, String key) {
		List<BlockPos> had = MESSI.remove(key);
		if (had != null) {
			had.forEach(p -> {
				if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(p).getBlock()).getPath().equals("motorino_a_terra")) {
					city.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			});
		}
	}

	/** When the world stops nothing is left on the pavements. */
	static void tutti(ServerLevel city) {
		List.copyOf(MESSI.keySet()).forEach(k -> leva(city, k));
	}
}
