package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * A piece that goes on to any of its four sides where there is another like it: the parapet of the seafront, a flower bed. The
 * properties north, east, south and west say where it does, as for the fences of the game.
 */
public abstract class ContinuoBlock extends ArredoBlock {
	protected static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;

	protected ContinuoBlock(Properties properties, VoxelShape shape) {
		super(properties, shape);
		BlockState state = defaultBlockState();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			state = state.setValue(SIDES.get(d), false);
		}
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			builder.add(SIDES.get(d));
		}
	}

	/** Whether it goes on into a neighbour. */
	protected boolean goesOn(BlockState neighbour) {
		return neighbour.getBlock() == this;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			state = state.setValue(SIDES.get(d), goesOn(context.getLevel().getBlockState(context.getClickedPos().relative(d))));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		return direction.getAxis().isVertical() ? super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random)
				: state.setValue(SIDES.get(direction), goesOn(neighborState));
	}
}
