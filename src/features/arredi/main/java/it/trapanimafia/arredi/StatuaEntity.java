package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Where something made of free faces has to be drawn: a statue, a fountain with one, or a portal ({@link PortaleBlock}), which stands on the wall of its palace at the angle the wall has, and so says
 * where its foot is and how it is turned. Nothing to tick.
 */
public final class StatuaEntity extends BlockEntity {
	/** The names of the fields, which the generator of the city writes by itself. */
	public static final String GRADI = "gradi", DX = "dx", DY = "dy", DZ = "dz";

	private float gradi = Float.NaN, dx = 0.5f, dy, dz = 0.5f;

	public StatuaEntity(BlockPos pos, BlockState state) {
		super(ArrediFeature.STATUA, pos, state);
	}

	/** How many degrees it is turned round its foot, from the north towards the west; not a number for what is turned as its block is. */
	public float gradi() {
		return gradi;
	}

	/** Its foot, from the lower corner of its block. */
	public float dx() {
		return dx;
	}

	public float dy() {
		return dy;
	}

	public float dz() {
		return dz;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		gradi = input.getFloatOr(GRADI, Float.NaN);
		dx = input.getFloatOr(DX, 0.5f);
		dy = input.getFloatOr(DY, 0);
		dz = input.getFloatOr(DZ, 0.5f);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!Float.isNaN(gradi)) {
			output.putFloat(GRADI, gradi);
			output.putFloat(DX, dx);
			output.putFloat(DY, dy);
			output.putFloat(DZ, dz);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
