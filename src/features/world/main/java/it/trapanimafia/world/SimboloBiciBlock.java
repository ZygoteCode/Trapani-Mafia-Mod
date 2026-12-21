package it.trapanimafia.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** The bicycle painted on the red of the cycle lane (phase 19 [UL-46]), upright for those who ride: {@code verso} says which of the two ways that is. */
public final class SimboloBiciBlock extends RigaBlock {
	public static final BooleanProperty VERSO = BooleanProperty.create("verso");

	public SimboloBiciBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(VERSO, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(VERSO);
	}
}
