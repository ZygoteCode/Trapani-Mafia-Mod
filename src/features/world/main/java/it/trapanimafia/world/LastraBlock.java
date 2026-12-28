package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A slab of ours: where it is half of a step of a street that climbs, one walks on it as on a slope ({@link Pendio}). */
public final class LastraBlock extends SlabBlock {
	public LastraBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Pendio.urto(level, pos, state, super.getCollisionShape(state, level, pos, context));
	}
}
