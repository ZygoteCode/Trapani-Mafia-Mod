package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The railing of a balcony (AR-13): its front, and its side back to the wall at each end where no other railing goes on. Drawn
 * facing north, {@code est} is the end to the right of whoever looks out of the balcony, {@code ovest} the one to the left;
 * they turn with the piece. The generator sets the ends itself (Facades); put down by hand, railings join as fences do.
 */
public class RinghieraBlock extends ArredoBlock {
	public static final BooleanProperty EST = BooleanProperty.create("est"), OVEST = BooleanProperty.create("ovest");

	/** The shapes by which ends are there: 0 none, 1 {@code est}, 2 {@code ovest}, 3 both. */
	private final Map<Direction, VoxelShape>[] shapes;

	/** @param side the end towards the west of the railing facing north; the other is its mirror */
	@SuppressWarnings("unchecked")
	public RinghieraBlock(Properties properties, VoxelShape front, VoxelShape side) {
		super(properties, front);
		VoxelShape mirrored = Shapes.box(1 - side.max(Direction.Axis.X), side.min(Direction.Axis.Y), side.min(Direction.Axis.Z),
				1 - side.min(Direction.Axis.X), side.max(Direction.Axis.Y), side.max(Direction.Axis.Z));
		shapes = new Map[] {Shapes.rotateHorizontal(front), Shapes.rotateHorizontal(Shapes.or(front, mirrored)), Shapes.rotateHorizontal(Shapes.or(front, side)),
				Shapes.rotateHorizontal(Shapes.or(front, side, mirrored))};
		registerDefaultState(defaultBlockState().setValue(EST, true).setValue(OVEST, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(EST, OVEST);
	}

	/** Whether the balcony goes on in a cell beside this one: any railing turned the same way. */
	private static boolean goesOn(BlockState state, BlockState neighbour) {
		return neighbour.getBlock() instanceof RinghieraBlock && neighbour.getValue(FACING) == state.getValue(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Direction right = state.getValue(FACING).getClockWise();
		BlockPos pos = context.getClickedPos();
		return state.setValue(EST, !goesOn(state, context.getLevel().getBlockState(pos.relative(right))))
				.setValue(OVEST, !goesOn(state, context.getLevel().getBlockState(pos.relative(right.getOpposite()))));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		Direction right = state.getValue(FACING).getClockWise();
		if (direction == right) {
			return state.setValue(EST, !goesOn(state, neighborState));
		}
		if (direction == right.getOpposite()) {
			return state.setValue(OVEST, !goesOn(state, neighborState));
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes[(state.getValue(EST) ? 1 : 0) + (state.getValue(OVEST) ? 2 : 0)].get(state.getValue(FACING));
	}
}
