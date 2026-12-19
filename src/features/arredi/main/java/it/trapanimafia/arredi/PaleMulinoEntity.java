package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The wheel of a mill of the salt pans ({@link PaleMulinoBlock}): how far it has turned, kept only where it is drawn. */
public final class PaleMulinoEntity extends BlockEntity {
	private double before, angle, speed = -1;

	public PaleMulinoEntity(BlockPos pos, BlockState state) {
		super(ArrediFeature.PALE, pos, state);
		// no two mills with their sails at the same point
		angle = Math.floorMod(pos.getX() * 31L + pos.getZ() * 17L, 60);
		before = angle;
	}

	/** A tick of the client: the heavy wheel follows the wind slowly. */
	void turn(Level level) {
		double wanted = Vento.sails(level.getOverworldClockTime(), level.getRainLevel(1));
		speed = speed < 0 ? wanted : speed + (wanted - speed) * 0.01;
		before = angle;
		angle += speed;
		if (angle >= 360) {
			angle -= 360;
			before -= 360;
		}
	}

	/** Degrees the wheel has turned, {@code partial} of a tick after the last one. */
	public double angle(float partial) {
		return before + (angle - before) * partial;
	}
}
