package it.trapanimafia.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The wall of a house (IN-04): its sides wear the stuff of the front, but for those that look into a room, which wear what rooms
 * wear. Put down by hand it is the same on every side.
 */
public class MuroBlock extends Block {
	/** The sides that look into a room. */
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH, EAST = BlockStateProperties.EAST, SOUTH = BlockStateProperties.SOUTH, WEST = BlockStateProperties.WEST;
	public static final EnumProperty<Finitura> INTERNO = EnumProperty.create("interno", Finitura.class);
	private static final Map<Block, BlockState[]> LINED = new ConcurrentHashMap<>();

	public MuroBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false).setValue(INTERNO, Finitura.CALCE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, INTERNO);
	}

	/**
	 * A wall with its inner sides lined.
	 *
	 * @param lining the sides, bit 0 north, 1 east, 2 south, 3 west, and the finish from bit 4 on; 0 for none
	 * @return the same block where it is no wall of this kind
	 */
	public static BlockState lined(BlockState wall, int lining) {
		if (lining == 0 || !(wall.getBlock() instanceof MuroBlock)) {
			return wall;
		}
		return LINED.computeIfAbsent(wall.getBlock(), b -> {
			Finitura[] all = Finitura.values();
			BlockState[] out = new BlockState[all.length << 4];
			for (int k = 0; k < out.length; k++) {
				out[k] = b.defaultBlockState().setValue(NORTH, (k & 1) != 0).setValue(EAST, (k & 2) != 0).setValue(SOUTH, (k & 4) != 0).setValue(WEST, (k & 8) != 0)
						.setValue(INTERNO, all[k >> 4]);
			}
			return out;
		})[lining];
	}

	/** The side of a wall that a direction names. */
	public static BooleanProperty side(Direction d) {
		return switch (d) {
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			default -> NORTH;
		};
	}
}
