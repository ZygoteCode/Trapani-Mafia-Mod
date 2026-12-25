package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The portal of one of the palaces of Trapani (phase 14 [TF-8], tools/gen_portali.py), made of free faces: it hangs in the air before the wall, over the door, and is drawn on the wall at the angle
 * the wall really has ({@link StatuaEntity}). One walks through it, as one does through a portal.
 */
public final class PortaleBlock extends ArredoBlock implements EntityBlock {
	PortaleBlock(Properties properties, VoxelShape north) {
		super(properties, north);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new StatuaEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}
}
