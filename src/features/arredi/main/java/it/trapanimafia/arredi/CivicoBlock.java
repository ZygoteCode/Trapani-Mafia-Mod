package it.trapanimafia.arredi;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The tile with the number of a house (E-29), from 1 to 999. The number is in the state, a digit to a property, so that the
 * thousands of doors of the city need nothing but the block itself: the tens are 10 where there are none, the hundreds 0.
 */
public final class CivicoBlock extends ArredoBlock {
	public static final IntegerProperty CENTINAIA = IntegerProperty.create("centinaia", 0, 9), DECINE = IntegerProperty.create("decine", 0, 10), UNITA = IntegerProperty.create("unita", 0, 9);

	public CivicoBlock(Properties properties, VoxelShape north) {
		super(properties, north);
		registerDefaultState(numbered(defaultBlockState(), 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CENTINAIA, DECINE, UNITA);
	}

	/** The tile {@code state} with a number on it, the nearest of those it can have. */
	public static BlockState numbered(BlockState state, int number) {
		int n = Math.clamp(number, 1, 999);
		return state.setValue(CENTINAIA, n / 100).setValue(DECINE, n < 10 ? 10 : n / 10 % 10).setValue(UNITA, n % 10);
	}

	/** The number on a tile. */
	public static int number(BlockState state) {
		return state.getValue(CENTINAIA) * 100 + state.getValue(DECINE) % 10 * 10 + state.getValue(UNITA);
	}

	/** Named with a number on an anvil, it has that number. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Component name = context.getItemInHand().get(DataComponents.CUSTOM_NAME);
		String digits = name == null ? "" : name.getString().replaceAll("\\D", "");
		return digits.isEmpty() || digits.length() > 3 ? state : numbered(state, Integer.parseInt(digits));
	}
}
