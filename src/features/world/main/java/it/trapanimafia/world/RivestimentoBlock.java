package it.trapanimafia.world;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The lining of a wall: a sheet of plaster or of stone as thick as a hand, against the block behind it. Where a wall climbs the
 * grid in steps, a window on the edge of one shows its flank to the street: the generator closes it with the plaster of the house
 * (TF-6). Put down by hand it takes the stuff of the wall it leans on.
 */
public class RivestimentoBlock extends HorizontalDirectionalBlock {
	/** The walls that have a lining, by the name of their block. */
	public enum Muro implements StringRepresentable {
		INTONACO_CREMA, INTONACO_OCRA, INTONACO_PAGLIERINO, INTONACO_ROSA, INTONACO_BIANCO, INTONACO_GRIGIO, INTONACO_SIENA, INTONACO_SCROSTATO,
		GRAFFIATO_AVANA, GRAFFIATO_SABBIA, GRAFFIATO_SALVIA, KLINKER, PIASTRELLE_FACCIATA, CEMENTO_FACCIATA, TUFO, PIETRA_ERICE, CONCI_ERICE,
		PIETRA_DA_TAGLIO, PIETRA_GRIGIA, BUGNATO_LISCIO;

		private final String id = name().toLowerCase(java.util.Locale.ROOT);

		@Override
		public String getSerializedName() {
			return id;
		}

		/** The lining of a wall, or null where it has none. */
		public static Muro of(Block wall) {
			var id = BuiltInRegistries.BLOCK.getKey(wall);
			if (id.getNamespace().equals(TrapaniIds.id("x").getNamespace())) {
				for (Muro m : values()) {
					if (m.id.equals(id.getPath())) {
						return m;
					}
				}
			}
			return null;
		}
	}

	public static final EnumProperty<Muro> MURO = EnumProperty.create("muro", Muro.class);
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 13.2, 16, 16, 16));

	public RivestimentoBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MURO, Muro.INTONACO_CREMA));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MURO);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction side = context.getClickedFace();
		Direction facing = side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite();
		Muro wall = Muro.of(context.getLevel().getBlockState(context.getClickedPos().relative(facing.getOpposite())).getBlock());
		BlockState state = defaultBlockState().setValue(FACING, facing);
		return wall == null ? state : state.setValue(MURO, wall);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return it.trapanimafia.world.gen.Pieghe.urto(level, pos, state, getShape(state, level, pos, context));
	}
}
