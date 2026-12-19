package it.trapanimafia.world;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The wall between two rooms (IN-04): each side wears what the room on that side wants, tiles in the bathroom and plaster in the corridor. */
public class TramezzoBlock extends Block {
	public static final EnumProperty<Finitura> NORTH = EnumProperty.create("north", Finitura.class), EAST = EnumProperty.create("east", Finitura.class),
			SOUTH = EnumProperty.create("south", Finitura.class), WEST = EnumProperty.create("west", Finitura.class);

	public TramezzoBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(NORTH, Finitura.CALCE).setValue(EAST, Finitura.CALCE).setValue(SOUTH, Finitura.CALCE).setValue(WEST, Finitura.CALCE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST);
	}

	/** Put on a floor it has its skirting; on another one of its kind it goes on with the plaster. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Finitura f = context.getLevel().getBlockState(context.getClickedPos().below()).getBlock() instanceof TramezzoBlock ? Finitura.CALCE : Finitura.ZOCCOLO;
		return defaultBlockState().setValue(NORTH, f).setValue(EAST, f).setValue(SOUTH, f).setValue(WEST, f);
	}
}
