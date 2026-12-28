package it.trapanimafia.world;

import it.trapanimafia.world.RivestimentoBlock.Muro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * What closes the notch between two steps of a wall that runs askew (TF-6): the wall climbs the grid a block at a time, and this fills the corner up to the line the house really has, in the stuff of the
 * wall behind it, so that the front is one plane at whatever angle. {@link #FORMA} says how long the step is, from one block to five, and which of its blocks this one is, from the inner end.
 */
public final class CuneoBlock extends HorizontalDirectionalBlock {
	/** The longest step that is filled: beyond five blocks the wall is within eleven degrees of the grid. */
	public static final int LUNGO = 5;
	public static final IntegerProperty FORMA = IntegerProperty.create("forma", 0, LUNGO * (LUNGO + 1) / 2 - 1);
	/** False when it grows deeper towards the right hand of who stands in the wall and looks out. */
	public static final BooleanProperty SPECCHIO = BooleanProperty.create("specchio");
	public static final EnumProperty<Muro> MURO = RivestimentoBlock.MURO;
	@SuppressWarnings("unchecked")
	private static final Map<Direction, VoxelShape>[] SHAPES = new Map[(LUNGO * (LUNGO + 1) / 2) * 2];

	static {
		for (int n = 1; n <= LUNGO; n++) {
			for (int i = 0; i < n; i++) {
				for (int m = 0; m < 2; m++) {
					VoxelShape s = Shapes.empty();
					for (int k = 0; k < 4; k++) {
						double deep = 16.0 * (i + (m == 0 ? k + 0.5 : 3.5 - k) / 4) / n;
						s = Shapes.or(s, Block.box(4 * k, 0, 16 - deep, 4 * k + 4, 16, 16));
					}
					SHAPES[forma(n, i) * 2 + m] = Shapes.rotateHorizontal(s);
				}
			}
		}
	}

	public CuneoBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MURO, Muro.INTONACO_CREMA).setValue(FORMA, 0).setValue(SPECCHIO, false));
	}

	/** The number of a shape: block {@code i} from the inner end of a step {@code n} blocks long. */
	public static int forma(int n, int i) {
		return n * (n - 1) / 2 + i;
	}

	/** The length of the step a shape belongs to. */
	static int lungo(int forma) {
		int n = 1;
		while (n * (n + 1) / 2 <= forma) {
			n++;
		}
		return n;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MURO, FORMA, SPECCHIO);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Muro m = Muro.of(context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite())).getBlock());
		Direction out = context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, out).setValue(MURO, m == null ? Muro.INTONACO_CREMA : m);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(FORMA) * 2 + (state.getValue(SPECCHIO) ? 1 : 0)].get(state.getValue(FACING));
	}

	/** Where the wall is drawn on its true line (phase 32-bis), one bumps into that and not into the steps of the model. */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return it.trapanimafia.world.gen.Pieghe.urto(level, pos, state, getShape(state, level, pos, context));
	}

	/** One on top of the other, or one after the other along the same step, they are one piece: nothing is drawn between them. */
	@Override
	protected boolean skipRendering(BlockState state, BlockState other, Direction direction) {
		if (!other.is(this) || other.getValue(FACING) != state.getValue(FACING) || !other.getValue(SPECCHIO).equals(state.getValue(SPECCHIO))) {
			return false;
		}
		int a = state.getValue(FORMA), b = other.getValue(FORMA);
		return direction.getAxis().isVertical() ? a == b : direction.getAxis() != state.getValue(FACING).getAxis() && Math.abs(a - b) == 1 && lungo(a) == lungo(b);
	}
}
