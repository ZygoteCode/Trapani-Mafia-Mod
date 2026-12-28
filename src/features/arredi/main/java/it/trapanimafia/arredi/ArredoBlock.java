package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * A piece of furniture that faces whoever places it. Its model is drawn in Blockbench facing north
 * (art/blockbench/arredi), and so is its shape: the other three directions are rotations of it.
 */
public class ArredoBlock extends HorizontalDirectionalBlock {
	/** Told when a player opens, shuts, turns on or off a piece with their hands: the town then leaves it as it is (TownLife). */
	public static final java.util.List<java.util.function.BiConsumer<net.minecraft.world.level.Level, BlockPos>> TOUCHED = new java.util.concurrent.CopyOnWriteArrayList<>();

	static void touched(net.minecraft.world.level.Level level, BlockPos pos) {
		if (!level.isClientSide()) {
			TOUCHED.forEach(t -> t.accept(level, pos));
		}
	}

	private final Map<Direction, VoxelShape> shapes;
	/** Whether it is as thin as a railing along a side of its cell: the citizens find their way by it. */
	private boolean thin;

	public ArredoBlock(Properties properties, VoxelShape north) {
		super(properties);
		this.shapes = Shapes.rotateHorizontal(north);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** Nobody walks through a piece of furniture: the citizens go round it. Through a picture, a lamp or a mat they do. */
	@Override
	protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
		return !hasCollision || thin;
	}

	ArredoBlock thin() {
		thin = true;
		return this;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape own = super.getCollisionShape(state, level, pos, context);
		return hasDynamicShape() ? Appesi.urto(level, pos, state, own) : own;
	}
}
