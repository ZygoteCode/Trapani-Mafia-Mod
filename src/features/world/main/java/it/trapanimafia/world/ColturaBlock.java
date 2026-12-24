package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plant of the fields of the province (phase 20 [PV-2], tools/gen_colture.py) in one of the four phases of its year: the vine bare, green, with its grapes, red; the
 * wheat just born, green, golden, cut. The month says which ({@link Colture#fase}): a field changes a plant at a time, as fields do, when the season goes on. One walks
 * through it.
 */
public class ColturaBlock extends Block {
	public static final IntegerProperty FASE = IntegerProperty.create("fase", 0, 3);

	/** The months of a plant: from when each phase is, in months of the year; what comes before the first is still the last. */
	public enum Pianta {
		VITE(1, 3.6, 7.8, 9.9), ALBERELLO(1, 3.8, 7.6, 9.8), GRANO(11, 2, 5, 6.9), SULLA(10, 12.5, 4, 5.9), MELONE(4, 5.6, 7, 9.8), POMODORO(3.8, 5, 6.8, 9.6), FICODINDIA(11.5, 5, 7.9, 11.4), TIMO(8, 5.2, 7.2, 7.6), EUFORBIA(10, 1.9, 5.2, 7);

		private final double[] from;

		Pianta(double... from) {
			this.from = from;
		}

		/** The phase in a month, from 1 to 13. */
		public int fase(double month) {
			int best = 3;
			double least = 99;
			for (int k = 0; k < from.length; k++) {
				double since = ((month - from[k]) % 12 + 12) % 12;
				if (since < least) {
					least = since;
					best = k;
				}
			}
			return best;
		}
	}

	private final Pianta plant;

	/** Whether it is as low as grass: what stands there for some hours presses it down, and it comes up again. */
	public boolean bassa() {
		return plant == Pianta.GRANO || plant == Pianta.SULLA || plant == Pianta.TIMO || plant == Pianta.EUFORBIA;
	}

	private final VoxelShape shape;

	public ColturaBlock(Properties properties, Pianta plant, double wide, double high) {
		super(properties);
		this.plant = plant;
		this.shape = Block.box(8 - wide / 2, 0, 8 - wide / 2, 8 + wide / 2, Math.min(16, high), 8 + wide / 2);
		registerDefaultState(stateDefinition.any().setValue(FASE, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FASE);
	}

	/** As it is in the month the world is in. */
	public BlockState now() {
		return defaultBlockState().setValue(FASE, plant.fase(Colture.month()));
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int phase = plant.fase(Colture.month());
		if (state.getValue(FASE) != phase) {
			level.setBlock(pos, state.setValue(FASE, phase), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return !level.getBlockState(pos.below()).isAir();
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return true;
	}

	/** A row of vines on their wires: which way it goes, whether there is a post, whether its grapes are black. */
	public static final class Vite extends ColturaBlock {
		public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
		public static final BooleanProperty PALO = BooleanProperty.create("palo"), NERA = BooleanProperty.create("nera");

		public Vite(Properties properties) {
			super(properties, Pianta.VITE, 10, 16);
			registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(PALO, false).setValue(NERA, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(AXIS, PALO, NERA);
		}

		@Override
		public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
			return now().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
		}
	}
}
