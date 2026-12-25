package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A statue (phase 15 [NC3-204, NC3-221]): its body is made of free faces (tools/gen_statue.py) and is drawn by the client from its first part ({@link StatuaEntity}), so the blocks themselves show nothing; one
 * walks round it as round any piece. In the hand it is still the little one of boxes.
 */
public final class StatuaBlock extends MultiArredoBlock implements EntityBlock {
	private StatuaBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
	}

	static MultiArredoBlock statua(Properties properties, int[][] offsets, VoxelShape... north) {
		return build(StatuaBlock::new, properties, offsets, north, null, null, null);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(partProperty()) == 0 ? new StatuaEntity(pos, state) : null;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}
}
