package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The shaft of a mill of the salt pans (E-69), out of the tower behind it, with its wheel of six lattice sails fifteen blocks
 * across in front. The wheel is drawn by the client and turns with the wind of the hour ({@link Vento}): it has no body, so
 * that nobody is hit by it.
 */
public final class PaleMulinoBlock extends ArredoBlock implements EntityBlock {
	/** Blocks from the shaft to the tip of a sail. */
	public static final double RADIUS = 7.25;

	PaleMulinoBlock(Properties properties, VoxelShape north) {
		super(properties, north);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PaleMulinoEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return !level.isClientSide() ? null : (l, pos, s, entity) -> {
			if (entity instanceof PaleMulinoEntity wheel) {
				wheel.turn(l);
			}
		};
	}
}
