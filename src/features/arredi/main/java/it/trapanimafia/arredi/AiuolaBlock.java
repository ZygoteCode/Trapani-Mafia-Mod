package it.trapanimafia.arredi;

import net.minecraft.world.phys.shapes.VoxelShape;

/** A flower bed within its kerb, as large as one likes (the reservation of Via Fardella): one steps over it, it is a hand high. */
public final class AiuolaBlock extends ContinuoBlock {
	public AiuolaBlock(Properties properties, VoxelShape shape) {
		super(properties, shape);
	}

	@Override
	protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
		return true;
	}
}
