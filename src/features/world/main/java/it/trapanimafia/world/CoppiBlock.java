package it.trapanimafia.world;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The round tiles of the roofs (AR-16, docs/studi/TRAPANI_FEDELTA_VISIVA.md): a block whose channels run along one axis,
 * the way the rain goes down. A gentle slope is made of whole blocks and half slabs in turn ({@link Lastra}), half a
 * block at a time, as {@code gen/Coppi} lays them; a steep one of the stairs.
 */
public class CoppiBlock extends Block {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	public CoppiBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AXIS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return turned(state, rotation);
	}

	private static BlockState turned(BlockState state, Rotation rotation) {
		return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
				? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
	}

	/** Half a block of the same tiles. */
	public static class Lastra extends SlabBlock {
		public Lastra(Properties properties) {
			super(properties);
			registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(AXIS);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			BlockState state = super.getStateForPlacement(context);
			boolean second = context.getLevel().getBlockState(context.getClickedPos()).is(this); // on the half that is there: its channels go on
			return state == null || second ? state : state.setValue(AXIS, context.getHorizontalDirection().getAxis());
		}

		@Override
		protected BlockState rotate(BlockState state, Rotation rotation) {
			return turned(state, rotation);
		}
	}
}
