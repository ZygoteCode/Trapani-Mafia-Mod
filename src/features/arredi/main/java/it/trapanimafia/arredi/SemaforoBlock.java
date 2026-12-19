package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * The traffic light of the real junctions (E-43): three metres of pole, the lantern of the cars looking at those who arrive, the
 * one of the pedestrians on both sides, green when the cars have red. Nobody touches it: the phases are those of the plan
 * (SignalPlan), switched by the vehicles feature; out of it, it is dark.
 */
public final class SemaforoBlock extends MultiArredoBlock {
	/** What is on. */
	public enum Luce implements StringRepresentable {
		SPENTO, ROSSO, GIALLO, VERDE;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Luce> LUCE = EnumProperty.create("luce", Luce.class);

	private SemaforoBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
		registerDefaultState(defaultBlockState().setValue(LUCE, Luce.SPENTO));
	}

	static MultiArredoBlock light(Properties properties, int[][] offsets, VoxelShape... north) {
		return build(SemaforoBlock::new, properties, offsets, north, null, null, null);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LUCE);
	}

	/** Switches the whole light whose foot is at {@code origin}; false where it no longer stands. */
	public static boolean show(LevelAccessor level, BlockPos origin, Luce luce) {
		BlockState foot = level.getBlockState(origin);
		if (!(foot.getBlock() instanceof SemaforoBlock light) || foot.getValue(light.partProperty()) != 0) {
			return false;
		}
		Direction facing = foot.getValue(FACING);
		for (int k = 0; k < light.parts(); k++) {
			BlockPos at = light.partPos(origin, facing, k);
			BlockState state = level.getBlockState(at);
			if (state.is(light) && state.getValue(LUCE) != luce) {
				level.setBlock(at, state.setValue(LUCE, luce), UPDATE_CLIENTS);
			}
		}
		return true;
	}
}
