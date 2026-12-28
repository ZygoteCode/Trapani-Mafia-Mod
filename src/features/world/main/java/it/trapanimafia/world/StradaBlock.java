package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the streets are paved with (TF-11, ST-05), as high as wanted. Where cars go it lies twelve centimetres lower than the pavements
 * beside it ({@link #LOW}), so that the pavement has its step and its kerb; where a street climbs, three pieces of growing height make a
 * slope of the step between two levels; everywhere else it is a whole block. Whatever asks for firm ground finds it on the low one too:
 * the citizens, the poles, the stalls of a fair ({@code live.SetUps} raises it under them, and lowers it when they go).
 */
public final class StradaBlock extends Block {
	/** A quarter of a block, a half, three quarters, two pixels less than a block, a whole one. */
	private static final int[] PIXELS = {4, 8, 12, 14, 16};
	public static final int LOW = 3, WHOLE = 4;
	public static final IntegerProperty ALTEZZA = IntegerProperty.create("altezza", 0, PIXELS.length - 1);
	private static final VoxelShape[] SHAPES = new VoxelShape[PIXELS.length];

	static {
		for (int k = 0; k < PIXELS.length; k++) {
			SHAPES[k] = Block.box(0, 0, 0, 16, PIXELS[k], 16);
		}
	}

	public StradaBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ALTEZZA, WHOLE));
	}

	/** Whether a state is the carriageway of a street, lower than its pavements. */
	public static boolean low(BlockState state) {
		return state.hasProperty(ALTEZZA) && state.getValue(ALTEZZA) == LOW;
	}

	/** Whether a state is a piece of a slope, lying on the ground of a street that climbs. */
	public static boolean slope(BlockState state) {
		return state.hasProperty(ALTEZZA) && state.getValue(ALTEZZA) < LOW;
	}

	/** How high it is, in blocks. */
	public static double high(BlockState state) {
		return state.hasProperty(ALTEZZA) ? PIXELS[state.getValue(ALTEZZA)] / 16.0 : 1;
	}

	/** The same paving of another height; what is no paving of a street stays as it is. */
	public static BlockState at(BlockState state, int height) {
		return state.hasProperty(ALTEZZA) ? state.setValue(ALTEZZA, height) : state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ALTEZZA);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(ALTEZZA)];
	}

	/** Where the street climbs one walks up a slope (phase 32-bis). */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Pendio.urto(level, pos, state, getShape(state, level, pos, context));
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return state.getValue(ALTEZZA) >= LOW ? Shapes.block() : SHAPES[state.getValue(ALTEZZA)];
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return state.getValue(ALTEZZA) < WHOLE;
	}

	/** One walks on it, not through it. */
	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
