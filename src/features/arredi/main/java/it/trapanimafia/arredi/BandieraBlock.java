package it.trapanimafia.arredi;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The sign that stands out from the wall beside a door: a cup, a loaf, the T of the tobacconists (E-39, E-40). Lit as the boards are. */
public final class BandieraBlock extends ArredoBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public BandieraBlock(Properties properties, VoxelShape north, int light) {
		super(properties.lightLevel(state -> state.getValue(LIT) ? light : 0), north);
		registerDefaultState(defaultBlockState().setValue(LIT, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}
}
