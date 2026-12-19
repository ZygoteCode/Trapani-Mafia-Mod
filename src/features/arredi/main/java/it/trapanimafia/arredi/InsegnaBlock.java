package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The board over a shop, a metre of it (E-39, E-40): boards side by side that look the same way are one, with a head at each end.
 * The one at the western end ({@link #OVEST}, for a board that faces north) keeps the words of the whole; it is lit from dusk until
 * the shop closes (TownLife).
 */
public final class InsegnaBlock extends ArredoBlock implements Scritto {
	public static final BooleanProperty LIT = BlockStateProperties.LIT, EST = RinghieraBlock.EST, OVEST = RinghieraBlock.OVEST;
	/** The longest board there is, in blocks. */
	public static final int LONGEST = 9;

	private final Strip strip;

	public InsegnaBlock(Properties properties, VoxelShape north, int light, Strip strip) {
		super(properties.lightLevel(state -> state.getValue(LIT) ? light : 0), north);
		this.strip = strip;
		registerDefaultState(defaultBlockState().setValue(LIT, true).setValue(EST, true).setValue(OVEST, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT, EST, OVEST);
	}

	@Override
	public Strip strip() {
		return strip;
	}

	@Override
	public boolean written(BlockState state) {
		return state.getValue(OVEST);
	}

	private static boolean goesOn(BlockState state, BlockState neighbour) {
		return neighbour.is(state.getBlock()) && neighbour.getValue(FACING) == state.getValue(FACING);
	}

	/** How many blocks the board is long, counted from its western end. */
	public static int length(BlockGetter level, BlockPos first, BlockState state) {
		Direction right = state.getValue(FACING).getClockWise();
		int n = 1;
		BlockState here = state;
		while (n < LONGEST && !here.getValue(EST)) {
			BlockState next = level.getBlockState(first.relative(right, n));
			if (!goesOn(state, next)) {
				break;
			}
			here = next;
			n++;
		}
		return n;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Direction right = state.getValue(FACING).getClockWise();
		BlockPos pos = context.getClickedPos();
		return state.setValue(EST, !goesOn(state, context.getLevel().getBlockState(pos.relative(right))))
				.setValue(OVEST, !goesOn(state, context.getLevel().getBlockState(pos.relative(right.getOpposite()))));
	}

	/** A board added before the first one takes its words along. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && state.getValue(OVEST) && !state.getValue(EST)
				&& level.getBlockEntity(pos.relative(state.getValue(FACING).getClockWise())) instanceof ScrittaEntity old && level.getBlockEntity(pos) instanceof ScrittaEntity words) {
			words.write(old.lines(), old.ink(), old.font());
		}
		ScrittaEntity.named(level, pos, stack);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
			BlockState neighborState, RandomSource random) {
		Direction right = state.getValue(FACING).getClockWise();
		if (direction == right) {
			return state.setValue(EST, !goesOn(state, neighborState));
		}
		if (direction == right.getOpposite()) {
			return state.setValue(OVEST, !goesOn(state, neighborState));
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}
}
