package it.trapanimafia.world;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/** A floor (IN-05, IN-06): tiles for who walks on it, the ceiling of the room below for who looks up. */
public class PavimentoBlock extends Block {
	public enum Soffitto implements StringRepresentable {
		INTONACO, TRAVI, CEMENTO;

		private final String id = name().toLowerCase(Locale.ROOT);

		@Override
		public String getSerializedName() {
			return id;
		}
	}

	public static final EnumProperty<Soffitto> SOFFITTO = EnumProperty.create("soffitto", Soffitto.class);

	public PavimentoBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(SOFFITTO, Soffitto.INTONACO));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SOFFITTO);
	}

	/** The floor between two low storeys, half as thick: two metres and a half are left under it. The lamp may be set into its plaster. */
	public static class Lastra extends SlabBlock {
		public static final BooleanProperty LUCE = BooleanProperty.create("luce");

		public Lastra(Properties properties) {
			super(properties.lightLevel(state -> state.getValue(LUCE) ? 14 : 0));
			registerDefaultState(defaultBlockState().setValue(LUCE, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(LUCE);
		}
	}
}
