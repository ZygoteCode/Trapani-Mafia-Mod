package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The middle of a dial ({@link QuadranteBlock}): nothing to remember, only the place where the client draws the hands. */
public final class QuadranteEntity extends BlockEntity {
	public QuadranteEntity(BlockPos pos, BlockState state) {
		super(ArrediFeature.QUADRANTE, pos, state);
	}

	/** What the dial tells. */
	public QuadranteTime kind() {
		return getBlockState().getBlock() instanceof QuadranteBlock dial ? dial.kind() : QuadranteTime.ORE;
	}
}
