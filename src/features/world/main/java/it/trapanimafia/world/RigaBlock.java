package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The paint of the streets, a layer on the asphalt (ST-06): a piece of a line that crosses the block at one of twenty-four angles and
 * through one of eight places, so that a street turned six degrees from the blocks has straight lines (Righe says which). The models come
 * from tools/gen_segnaletica.py. One walks and drives over it, and whatever is put there takes its place.
 */
public final class RigaBlock extends Block {
	/** Along z, or along x: the same line turned by a right angle. */
	public static final EnumProperty<Direction.Axis> ASSE = EnumProperty.create("asse", Direction.Axis.class, Direction.Axis.X, Direction.Axis.Z);
	public static final IntegerProperty ANGOLO = IntegerProperty.create("angolo", 0, 11), POSTO = IntegerProperty.create("posto", 0, 7);
	private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 0.5, 16);

	public RigaBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ASSE, Direction.Axis.Z).setValue(ANGOLO, 0).setValue(POSTO, 3));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ASSE, ANGOLO, POSTO);
	}

	public BlockState line(boolean alongX, int angle, int place) {
		return defaultBlockState().setValue(ASSE, alongX ? Direction.Axis.X : Direction.Axis.Z).setValue(ANGOLO, angle).setValue(POSTO, place);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FLAT;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return true;
	}
}
