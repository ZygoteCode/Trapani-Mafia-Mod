package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Where somebody who comes from far away can stand [NC3-318]: something dry and hard under the feet, nothing in the way of the body. Looks only at the blocks. */
public final class Approdo {
	private Approdo() {
	}

	/** Whether one can stand with the feet in a block: on the ground, with room for a body, out of the water. */
	public static boolean libero(BlockGetter world, BlockPos feet) {
		BlockPos under = feet.below();
		BlockState ground = world.getBlockState(under), here = world.getBlockState(feet), head = world.getBlockState(feet.above());
		// what is lower than a step, a carpet or a slab of road, may be in the block of the feet itself
		boolean low = !here.getCollisionShape(world, feet).isEmpty() && here.getCollisionShape(world, feet).max(net.minecraft.core.Direction.Axis.Y) <= 0.5625;
		boolean hard = low || !ground.getCollisionShape(world, under).isEmpty();
		return hard && here.getFluidState().isEmpty() && head.getFluidState().isEmpty() && (low || here.getCollisionShape(world, feet).isEmpty()) && head.getCollisionShape(world, feet.above()).isEmpty();
	}

	/** The nearest place where one can stand: there, a little above or below, a few steps around; null when there is none. */
	public static BlockPos vicino(BlockGetter world, BlockPos to, int steps) {
		for (int r = 0; r <= steps; r++) {
			for (int k = 0; k <= 10; k++) {
				int dy = k % 2 == 0 ? k / 2 : -(k + 1) / 2;
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) == r && libero(world, to.offset(dx, dy, dz))) {
							return to.offset(dx, dy, dz);
						}
					}
				}
			}
		}
		return null;
	}
}
