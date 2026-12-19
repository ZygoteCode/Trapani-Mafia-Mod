package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pilaster against a wall (AR-04): its lowest block is the base, its highest the capital, the shaft runs between them. */
public class LesenaBlock extends ArredoBlock {
	/** Which length of the pilaster a block is. */
	public enum Tratto implements StringRepresentable {
		BASE("base"), FUSTO("fusto"), CAPITELLO("capitello");

		private final String id;

		Tratto(String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return id;
		}
	}

	public static final EnumProperty<Tratto> TRATTO = EnumProperty.create("tratto", Tratto.class);

	public LesenaBlock(Properties properties, VoxelShape north) {
		super(properties, north);
		registerDefaultState(defaultBlockState().setValue(TRATTO, Tratto.BASE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TRATTO);
	}

	private BlockState among(BlockState state, BlockState below, BlockState above) {
		return state.setValue(TRATTO, !goesOn(state, below) ? Tratto.BASE : goesOn(state, above) ? Tratto.FUSTO : Tratto.CAPITELLO);
	}

	private boolean goesOn(BlockState state, BlockState neighbour) {
		return neighbour.is(this) && neighbour.getValue(FACING) == state.getValue(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		return among(super.getStateForPlacement(context), context.getLevel().getBlockState(pos.below()), context.getLevel().getBlockState(pos.above()));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		if (direction == Direction.UP) {
			return among(state, level.getBlockState(pos.below()), neighborState);
		}
		if (direction == Direction.DOWN) {
			return among(state, neighborState, level.getBlockState(pos.above()));
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}
}
