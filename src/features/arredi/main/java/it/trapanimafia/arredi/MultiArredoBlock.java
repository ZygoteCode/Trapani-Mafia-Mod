package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A piece of furniture bigger than one block: the historic street lamp five blocks tall, the bench of the Villa two
 * blocks wide, the palace door. Its parts are numbered from the one the player places (part 0, which also holds the
 * drop). In the model drawn facing north, part {@code k} lies {@code dx} blocks east and {@code dy} blocks up of
 * part 0; when the piece turns, "east" turns with it ({@link Direction#getClockWise()} of the facing), exactly like the
 * model rotated by its blockstate. The piece is placed only if all its cells are free, and breaking any part takes the
 * whole piece down, dropping it once. Some pieces open and close, all their parts together ({@link #openable}).
 */
public class MultiArredoBlock extends ArredoBlock {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	/** Whether a lamp post is lit: the street lights that fail (phase 19 [UL-33]); only the lamp posts have it. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** The part offsets of the block being built: read by createBlockStateDefinition, which runs inside super(). */
	private static int[][] building;
	/** Whether the block being built opens and closes (it then has the OPEN property). */
	private static boolean buildingOpenable;
	/** Whether the block being built is a lamp post that can go out (it then has the LIT property). */
	private static boolean buildingLamp;

	private final int[][] offsets;
	private final IntegerProperty part;
	private final List<Map<Direction, VoxelShape>> shapes = new ArrayList<>();
	private final List<Map<Direction, VoxelShape>> openShapes = new ArrayList<>();
	private final SoundEvent openSound, closeSound;

	/**
	 * @param offsets {dx, dy} of every part, part 0 first and at {0, 0}; a third number counts the blocks towards whoever uses the
	 *                piece, as the foot of a bed whose head is at the wall
	 * @param north   the shape of every part, in the cell of that part, for the piece facing north
	 */
	public static MultiArredoBlock create(Properties properties, int[][] offsets, VoxelShape... north) {
		return build(MultiArredoBlock::new, properties, offsets, north, null, null, null);
	}

	/** A lamp post: a piece like the others that can go out and be lit again (the LIT property, lit at first); its light is nothing while out. */
	public static MultiArredoBlock lamp(Properties properties, int[][] offsets, VoxelShape... north) {
		buildingLamp = true;
		try {
			return build(MultiArredoBlock::new, properties, offsets, north, null, null, null);
		} finally {
			buildingLamp = false;
		}
	}

	/** The constructor of a kind of piece, called while the offsets of its parts are known to createBlockStateDefinition. */
	@FunctionalInterface
	protected interface Maker {
		MultiArredoBlock make(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound);
	}

	/**
	 * A piece that opens and closes with a right click, all its parts together (the shutters of the windows, the
	 * rolling shutter of a shop): it starts closed.
	 *
	 * @param closed the shape of every part when closed, facing north
	 * @param open   the shape of every part when open, facing north
	 */
	public static MultiArredoBlock openable(Properties properties, int[][] offsets, SoundEvent openSound, SoundEvent closeSound,
			VoxelShape[] closed, VoxelShape[] open) {
		if (open.length != offsets.length) {
			throw new IllegalArgumentException("one open shape per part");
		}
		return build(MultiArredoBlock::new, properties, offsets, closed, open, openSound, closeSound);
	}

	protected static MultiArredoBlock build(Maker maker, Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open,
			SoundEvent openSound, SoundEvent closeSound) {
		if (offsets.length < 2 || offsets[0][0] != 0 || offsets[0][1] != 0 || north.length != offsets.length) {
			throw new IllegalArgumentException("a multi-block piece needs part 0 at {0, 0} and one shape per part");
		}
		building = offsets;
		buildingOpenable = open != null;
		try {
			return maker.make(properties, offsets, north, open, openSound, closeSound);
		} finally {
			building = null;
			buildingOpenable = false;
		}
	}

	protected MultiArredoBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open,
			SoundEvent openSound, SoundEvent closeSound) {
		super(properties, north[0]);
		this.offsets = offsets;
		this.part = (IntegerProperty) getStateDefinition().getProperty("part");
		this.openSound = openSound;
		this.closeSound = closeSound;
		for (VoxelShape shape : north) {
			shapes.add(Shapes.rotateHorizontal(shape));
		}
		BlockState first = defaultBlockState().setValue(part, 0);
		if (first.hasProperty(LIT)) {
			first = first.setValue(LIT, true);
		}
		if (open != null) {
			for (VoxelShape shape : open) {
				openShapes.add(Shapes.rotateHorizontal(shape));
			}
			first = first.setValue(OPEN, false);
		}
		registerDefaultState(first);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(IntegerProperty.create("part", 0, building.length - 1));
		if (buildingOpenable) {
			builder.add(OPEN);
		}
		if (buildingLamp) {
			builder.add(LIT);
		}
	}

	/** Whether the piece opens and closes. */
	public boolean openable() {
		return !openShapes.isEmpty();
	}

	/** Whether the piece is a lamp post that can go out. */
	public boolean lamp() {
		return defaultBlockState().hasProperty(LIT);
	}

	/** Puts out or lights again a whole lamp post, part 0 at {@code origin} (the street lights that fail, the blackouts). */
	public void setLit(LevelAccessor level, BlockPos origin, Direction facing, boolean lit) {
		for (int k = 0; k < offsets.length; k++) {
			BlockPos at = partPos(origin, facing, k);
			BlockState state = level.getBlockState(at);
			if (state.is(this) && state.hasProperty(LIT) && state.getValue(LIT) != lit) {
				level.setBlock(at, state.setValue(LIT, lit), UPDATE_ALL);
			}
		}
	}

	/** Opens or closes the whole piece, part 0 at {@code origin} (a click, the shop's hours, the autotest). */
	public void setOpen(LevelAccessor level, BlockPos origin, Direction facing, boolean open) {
		for (int k = 0; k < offsets.length; k++) {
			BlockPos at = partPos(origin, facing, k);
			BlockState state = level.getBlockState(at);
			if (state.is(this) && state.hasProperty(OPEN) && state.getValue(OPEN) != open) {
				level.setBlock(at, state.setValue(OPEN, open), UPDATE_ALL);
			}
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!openable()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		boolean open = !state.getValue(OPEN);
		setOpen(level, origin(pos, state), state.getValue(FACING), open);
		level.playSound(player, pos, open ? openSound : closeSound, SoundSource.BLOCKS, 1.0f, level.getRandom().nextFloat() * 0.1f + 0.9f);
		touched(level, origin(pos, state));
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		return InteractionResult.SUCCESS;
	}

	public IntegerProperty partProperty() {
		return part;
	}

	public int parts() {
		return offsets.length;
	}

	/** Where part {@code k} stands when part 0 is at {@code origin} and the piece faces {@code facing}. */
	public BlockPos partPos(BlockPos origin, Direction facing, int k) {
		return origin.relative(facing.getClockWise(), offsets[k][0]).above(offsets[k][1]).relative(facing, deep(k));
	}

	private int deep(int k) {
		return offsets[k].length > 2 ? offsets[k][2] : 0;
	}

	/** Where part 0 stands, seen from part {@code k} at {@code pos}. */
	public BlockPos origin(BlockPos pos, BlockState state) {
		int k = state.getValue(part);
		return pos.relative(state.getValue(FACING).getClockWise(), -offsets[k][0]).below(offsets[k][1]).relative(state.getValue(FACING), -deep(k));
	}

	/** Whether every cell the piece needs, with part 0 at {@code origin}, can take it. */
	public boolean fits(LevelReader level, BlockPos origin, Direction facing) {
		for (int k = 0; k < offsets.length; k++) {
			BlockPos at = partPos(origin, facing, k);
			if (level.isOutsideBuildHeight(at) || !level.getBlockState(at).canBeReplaced()) {
				return false;
			}
		}
		return true;
	}

	/** The state of part {@code k} of the piece facing {@code facing}, for who builds without a level (the previews). */
	public BlockState stateOf(Direction facing, int k) {
		return defaultBlockState().setValue(FACING, facing).setValue(part, k);
	}

	/** Puts the whole piece in the world (the autotest and the city generator use this). */
	public void placeWhole(LevelAccessor level, BlockPos origin, Direction facing, int flags) {
		BlockState state = defaultBlockState().setValue(FACING, facing);
		for (int k = 0; k < offsets.length; k++) {
			level.setBlock(partPos(origin, facing, k), state.setValue(part, k), flags);
		}
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Direction facing = state.getValue(FACING);
		Level level = context.getLevel();
		for (int k = 1; k < offsets.length; k++) {
			BlockPos at = partPos(context.getClickedPos(), facing, k);
			if (level.isOutsideBuildHeight(at) || !level.getBlockState(at).canBeReplaced(context)) {
				return null;
			}
		}
		return state.setValue(part, 0);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide()) {
			for (int k = 1; k < offsets.length; k++) {
				level.setBlock(partPos(pos, state.getValue(FACING), k), state.setValue(part, k), UPDATE_ALL);
			}
		}
	}

	/**
	 * A part only listens to the cells of its own piece, and only when the change comes from one of them: while the
	 * piece is being placed part by part, a part never sees a sibling that is not there yet.
	 */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		BlockPos origin = origin(pos, state);
		Direction facing = state.getValue(FACING);
		for (int k = 0; k < offsets.length; k++) {
			if (partPos(origin, facing, k).equals(neighborPos)) {
				boolean sibling = neighborState.is(this) && neighborState.getValue(FACING) == facing && neighborState.getValue(part) == k;
				return sibling ? state : Blocks.AIR.defaultBlockState();
			}
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	/** In creative, part 0 (the one that drops the piece) goes first and silently, as with the upper half of a door. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(part) != 0) {
			BlockPos origin = origin(pos, state);
			BlockState first = level.getBlockState(origin);
			if (first.is(this) && first.getValue(part) == 0) {
				level.setBlock(origin, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, origin, Block.getId(first));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		List<Map<Direction, VoxelShape>> table = openable() && state.getValue(OPEN) ? openShapes : shapes;
		return table.get(state.getValue(part)).get(state.getValue(FACING));
	}
}
