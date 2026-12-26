package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a heavy vehicle lies on the ground it is on (phase 28 [FA-42, FA-44]): the ground is felt under its four corners, and it leans ahead, back or aside as they say, softly, so that a hump of earth is climbed and not jumped on to. Only
 * on the screen: for the game it stays a box.
 */
final class Assetto {
	private static final Map<VehicleEntity, Assetto> ALL = new WeakHashMap<>();
	/** Half as long and half as wide as it stands, how far over and under itself it looks for the ground, how much of the way it goes in a tick; the most it leans, in radians. */
	private static final double LUNGO = 2.1, LARGO = 1.1, CERCA = 1.6;
	private static final float SOFFICE = 0.28f, MASSIMO = 0.5f;

	private int tick = Integer.MIN_VALUE;
	private float pitch, roll, lift, pitchBefore, rollBefore, liftBefore;

	static Assetto di(VehicleEntity e) {
		Assetto a = ALL.computeIfAbsent(e, k -> new Assetto());
		if (a.tick != e.tickCount) {
			a.avanza(e);
			a.tick = e.tickCount;
		}
		return a;
	}

	private void avanza(VehicleEntity e) {
		double yaw = Math.toRadians(e.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -fz, rz = fx;
		double[] h = new double[4]; // ahead on the right, ahead on the left, behind on the right, behind on the left
		for (int k = 0; k < 4; k++) {
			double a = k < 2 ? LUNGO : -LUNGO, s = k % 2 == 0 ? LARGO : -LARGO;
			h[k] = suolo(e.level(), e.getX() + fx * a + rx * s, e.getY(), e.getZ() + fz * a + rz * s);
		}
		float[] now = posa(h);
		pitchBefore = pitch;
		rollBefore = roll;
		liftBefore = lift;
		boolean first = tick == Integer.MIN_VALUE;
		pitch = first ? now[0] : Mth.lerp(SOFFICE, pitch, now[0]);
		roll = first ? now[1] : Mth.lerp(SOFFICE, roll, now[1]);
		// the box goes up a step all at once: what one sees goes on from where it was
		double jump = e.getY() - e.yo;
		lift = first ? now[2] : Mth.lerp(SOFFICE, (float) (lift - (Math.abs(jump) > 0.3 && Math.abs(jump) < 1.3 ? jump : 0)), now[2]);
		if (first) {
			pitchBefore = pitch;
			rollBefore = roll;
			liftBefore = lift;
		}
	}

	/** From the ground under the four corners over that of the box: how much the nose is up and the right side is up, in radians, and how far the middle is over the box. Pure. */
	static float[] posa(double[] h) {
		double ahead = (h[0] + h[1]) / 2, behind = (h[2] + h[3]) / 2, right = (h[0] + h[2]) / 2, left = (h[1] + h[3]) / 2;
		return new float[] {(float) Math.clamp(Math.atan2(ahead - behind, 2 * LUNGO), -MASSIMO, MASSIMO), (float) Math.clamp(Math.atan2(right - left, 2 * LARGO), -MASSIMO, MASSIMO), (float) ((ahead + behind) / 2)};
	}

	/** How far over (or under) the box the ground is at a point: nothing where it is not found. */
	private static double suolo(Level level, double x, double y, double z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int by = Mth.floor(y + CERCA); by >= Mth.floor(y - CERCA - 1); by--) {
			at.set(Mth.floor(x), by, Mth.floor(z));
			VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
			if (!shape.isEmpty()) {
				double top = by + shape.max(Direction.Axis.Y) - y;
				return top > CERCA ? 0 : Math.max(top, -CERCA);
			}
		}
		return 0;
	}

	float muso(float partial) {
		return Mth.lerp(partial, pitchBefore, pitch);
	}

	float fianco(float partial) {
		return Mth.lerp(partial, rollBefore, roll);
	}

	float alto(float partial) {
		return Mth.lerp(partial, liftBefore, lift);
	}
}
