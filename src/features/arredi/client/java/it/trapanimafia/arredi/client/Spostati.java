package it.trapanimafia.arredi.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/** What is drawn beside the model of a block, the words of a sign or a statue, goes where the block is drawn: on a wall that runs askew it is not in its cell (phase 32-bis). The world says where. */
public final class Spostati {
	@FunctionalInterface
	public interface Come {
		/** From the cell of a block to where the block is drawn; null when that is its cell. */
		Matrix4f di(Level level, BlockPos pos, BlockState state);
	}

	private static volatile Come come = (level, pos, state) -> null;

	private Spostati() {
	}

	public static void come(Come how) {
		come = how;
	}

	static Matrix4f di(Level level, BlockPos pos, BlockState state) {
		return level == null ? null : come.di(level, pos, state);
	}
}
