package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The crown of a palm (VE-04 to VE-06): fronds that rise, arch and hang, longer than a block, so that the crown is cut into as many blocks
 * as its models need, each with its {@code parte} ({@code gen.Chiome} says where they go); four ways round, so that two palms of a row do
 * not look the same. One walks through it, the light too. The dwarf palm is a crown of one block, on the ground.
 */
public final class ChiomaBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	private static final VoxelShape MIDDLE = Block.box(4, 4, 4, 12, 12, 12), TUFT = Block.box(2, 0, 2, 14, 12, 14);
	/** How many parts the block being made has: its states are asked for before any of its fields is there. */
	private static int making;

	private final IntegerProperty parte;

	private ChiomaBlock(Properties properties) {
		super(properties);
		parte = making > 1 ? (IntegerProperty) getStateDefinition().getProperty("parte") : null;
		BlockState first = stateDefinition.any().setValue(FACING, Direction.NORTH);
		registerDefaultState(parte == null ? first : first.setValue(parte, 0));
	}

	static synchronized ChiomaBlock of(int parts, Properties properties) {
		making = parts;
		return new ChiomaBlock(properties);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
		if (making > 1) {
			builder.add(IntegerProperty.create("parte", 0, making - 1));
		}
	}

	/** Part {@code k} of a crown turned that way. */
	public BlockState part(int k, Direction facing) {
		BlockState state = defaultBlockState().setValue(FACING, facing);
		return parte == null ? state : state.setValue(parte, k);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return parte == null ? TUFT : MIDDLE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return true;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
