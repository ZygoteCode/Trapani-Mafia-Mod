package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The window of a shop where one really buys: its lowest part knows which shop it is ({@link VetrinaEntity}), and the client puts behind the pane what is for sale there. */
public final class VetrinaBlock extends FinestraBlock implements EntityBlock {
	private VetrinaBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
	}

	static MultiArredoBlock shop(Properties properties, int[][] offsets, VoxelShape[] north) {
		return build(VetrinaBlock::new, properties, offsets, north, null, null, null);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(partProperty()) == 0 ? new VetrinaEntity(pos, state) : null;
	}
}
