package it.trapanimafia.world.live;

import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;

/** Where a thing is put down in the open: on the ground and not a block over it. */
public final class ATerra {
	private ATerra() {
	}

	/** The cell at the feet of whoever stands at a column, when there is nothing in it nor over it and firm ground under it; else null. */
	public static BlockPos cella(BlockGetter level, int x, int z) {
		if (level instanceof net.minecraft.world.level.Level world && !it.trapanimafia.world.Arrivo.ce(world, x, z)) {
			return null; // that piece of world is not there yet
		}
		BlockPos at = new BlockPos(x, CityTerrain.standY(x, z), z);
		return level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) ? at : null;
	}
}
