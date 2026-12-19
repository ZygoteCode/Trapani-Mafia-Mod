package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The parapet of the Lungomare Dante Alighieri: pillars of light stone and two pipes between them, going on to any of its four sides.
 * The generator puts a pillar every three blocks (Lungomare); put down by hand, one stands where the parapet ends, where it turns, and
 * beside a block without one. One leans on it, one does not jump over it.
 */
public final class BalaustraBlock extends ContinuoBlock {
	public static final BooleanProperty PILASTRO = BooleanProperty.create("pilastro");

	private final VoxelShape pillar;
	private final Map<Direction, VoxelShape> pipes = Shapes.rotateHorizontal(Block.box(5, 0, 0, 11, 13, 11));
	private final Map<Direction, VoxelShape> walls = Shapes.rotateHorizontal(Block.box(5, 0, 0, 11, 24, 11));

	public BalaustraBlock(Properties properties, VoxelShape pillar) {
		super(properties, pillar);
		this.pillar = pillar;
		registerDefaultState(defaultBlockState().setValue(PILASTRO, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(PILASTRO);
	}

	/** Whether it goes straight on between two sides and no more. */
	private static boolean straight(BlockState state) {
		boolean x = state.getValue(PipeBlock.EAST) && state.getValue(PipeBlock.WEST), z = state.getValue(PipeBlock.NORTH) && state.getValue(PipeBlock.SOUTH);
		return x && !state.getValue(PipeBlock.NORTH) && !state.getValue(PipeBlock.SOUTH) || z && !state.getValue(PipeBlock.EAST) && !state.getValue(PipeBlock.WEST);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		boolean beside = false;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(d));
			beside |= goesOn(next) && next.getValue(PILASTRO);
		}
		return state.setValue(PILASTRO, !straight(state) || !beside);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		BlockState now = super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
		return now == state || !now.is(this) || straight(now) ? now : now.setValue(PILASTRO, true);
	}

	private VoxelShape shape(BlockState state, Map<Direction, VoxelShape> arms) {
		VoxelShape out = state.getValue(PILASTRO) ? pillar : Shapes.empty();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (state.getValue(SIDES.get(d))) {
				out = Shapes.or(out, arms.get(d));
			}
		}
		return out.isEmpty() ? pillar : out;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape(state, pipes);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape(state, walls);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
