package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What lies on the bottom of the sea (leftovers of the phases 9 and 26 [VF-29]): an amphora, an anchor, a tyre. The water goes on round it. */
public final class FondaleBlock extends ArredoBlock implements SimpleWaterloggedBlock {
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	FondaleBlock(Properties properties, VoxelShape north) {
		super(properties, north);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState placed = super.getStateForPlacement(context);
		return placed == null ? null : placed.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState nextState, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, level, ticks, pos, side, next, nextState, random);
	}

	/** The same, larger than a block: the ribs of a wreck. */
	public static final class Grande extends MultiArredoBlock implements SimpleWaterloggedBlock {
		private Grande(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
			super(properties, offsets, north, open, openSound, closeSound);
			registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
		}

		static MultiArredoBlock relitto(Properties properties, int[][] offsets, VoxelShape... north) {
			return build(Grande::new, properties, offsets, north, null, null, null);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(WATERLOGGED);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			BlockState placed = super.getStateForPlacement(context);
			return placed == null ? null : placed.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
		}

		@Override
		protected FluidState getFluidState(BlockState state) {
			return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
		}

		@Override
		protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState nextState, RandomSource random) {
			if (state.getValue(WATERLOGGED)) {
				ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
			}
			return super.updateShape(state, level, ticks, pos, side, next, nextState, random);
		}
	}
}
