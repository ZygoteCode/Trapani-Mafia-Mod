package it.trapanimafia.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a vehicle lies on the ground it is on (phase 28 [FA-42, FA-44], and since phase 32-bis [NC2-14] every one of them): the ground is felt under its four wheels, and it leans ahead, back or aside as
 * they say, softly, so that a hump is a nod and not a jerk. On the screen: for the game it stays a box. Who rides goes with it.
 */
public final class Assetto {
	/** How high the top of a block is under a point, over the block's own cell. */
	@FunctionalInterface
	public interface Suolo {
		double cima(Level level, BlockPos pos, BlockState state, double x, double z);
	}

	/** Which way the vehicle somebody rides looks, and how it lies: what a frame needs to lean them with it. */
	public record Posa(float yaw, float pitch, float roll) {
		/** Leans the pose of a rider, which is at their feet and looks as the world does: their seat has taken them where they are ({@link #sposta}). */
		public void porta(PoseStack pose) {
			pose.rotateDegrees(Axis.YP, 180 - yaw);
			inclina(pose, pitch, roll, 0);
			pose.rotateDegrees(Axis.YP, yaw - 180);
		}
	}

	private static final Map<Entity, Assetto> ALL = new WeakHashMap<>();
	/** How much of the way it goes in a tick; the most it leans ahead and aside, in radians. */
	private static final float SOFFICE = 0.28f, MUSO = 0.6f, FIANCO = 0.4f;
	/** Farther than this over the ground, or under it, a vehicle is on something else. */
	private static final double SOPRA = 0.55;
	private static volatile Suolo suolo = (level, pos, state, x, z) -> {
		VoxelShape shape = state.getCollisionShape(level, pos);
		return shape.isEmpty() ? Double.NaN : shape.max(Direction.Axis.Y);
	};

	private int tick = Integer.MIN_VALUE, fermo;
	private double x, y, z;
	private float yaw, pitch, roll, lift, pitchBefore, rollBefore, liftBefore;

	/** The world knows better than a box how high a street that climbs is at a point. */
	public static void suolo(Suolo how) {
		suolo = how;
	}

	/**
	 * Of a vehicle, brought up to this tick.
	 *
	 * @param length half as long as from an axle to the other, {@code width} half as wide as it stands, in blocks; 0 for what has two wheels, which leans by itself
	 */
	public static Assetto di(Entity e, double length, double width) {
		Assetto a = ALL.computeIfAbsent(e, k -> new Assetto());
		if (a.tick != e.tickCount) {
			a.avanza(e, length, width);
			a.tick = e.tickCount;
		}
		return a;
	}

	/** How who rides something leans; null when they ride nothing that does, or it lies flat. */
	public static Posa di(Entity rider, float partial) {
		Entity v = rider.getVehicle();
		Assetto a = v == null ? null : ALL.get(v);
		return a == null || a.muso(partial) == 0 && a.fianco(partial) == 0 ? null : new Posa(v.getYRot(partial), a.muso(partial), a.fianco(partial));
	}

	/** Where a point over the foot of a vehicle goes with it as it lies now: the seats. */
	public static Vec3 sposta(Entity vehicle, Vec3 at) {
		Assetto a = ALL.get(vehicle);
		if (a == null || a.pitch == 0 && a.roll == 0 && a.lift == 0) {
			return at;
		}
		float turn = (float) Math.toRadians(180 - vehicle.getYRot());
		Vector3f p = new Quaternionf().rotateY(turn).rotateX(a.pitch).rotateZ(a.roll).rotateY(-turn).transform(new Vector3f((float) at.x, (float) at.y, (float) at.z));
		return new Vec3(p.x, p.y + a.lift, p.z);
	}

	private void avanza(Entity e, double length, double width) {
		boolean first = tick == Integer.MIN_VALUE, still = !first && e.getX() == x && e.getY() == y && e.getZ() == z && e.getYRot() == yaw;
		pitchBefore = pitch;
		rollBefore = roll;
		liftBefore = lift;
		fermo = still ? fermo + 1 : 0;
		if (fermo > 24 && fermo % 40 != 0) {
			return; // parked: it lies as it lies
		}
		double was = y, turn = Math.toRadians(e.getYRot()), fx = -Math.sin(turn), fz = Math.cos(turn), rx = -fz, rz = fx;
		x = e.getX();
		y = e.getY();
		z = e.getZ();
		yaw = e.getYRot();
		double[] h = new double[4]; // ahead on the right, ahead on the left, behind on the right, behind on the left
		for (int k = 0; k < 4; k++) {
			double a = k < 2 ? length : -length, s = k % 2 == 0 ? width : -width;
			h[k] = sotto(e.level(), x + fx * a + rx * s, y, z + fz * a + rz * s, 0.4 + 0.5 * length);
		}
		float[] now = posa(h, length, width);
		pitch = first ? now[0] : Mth.lerp(SOFFICE, pitch, now[0]);
		roll = first ? now[1] : Mth.lerp(SOFFICE, roll, now[1]);
		// the box goes up a step all at once: what one sees goes on from where it was
		double jump = first ? 0 : y - was;
		if (Math.abs(jump) > 0.1 && Math.abs(jump) < 1.3) {
			lift -= (float) jump;
			liftBefore -= (float) jump;
		}
		lift = first ? now[2] : Mth.lerp(SOFFICE, lift, now[2]);
		if (Math.abs(pitch) + Math.abs(roll) + Math.abs(lift) < 0.002) {
			pitch = roll = lift = 0;
		}
		if (first) {
			pitchBefore = pitch;
			rollBefore = roll;
			liftBefore = lift;
		}
	}

	/**
	 * From the ground under the four wheels over that of the box (ahead on the right, ahead on the left, behind on the right, behind on the left): how much the nose is up and the right side is up, in
	 * radians, and how far the middle is over the box. Pure.
	 */
	public static float[] posa(double[] h, double length, double width) {
		double ahead = (h[0] + h[1]) / 2, behind = (h[2] + h[3]) / 2, right = (h[0] + h[2]) / 2, left = (h[1] + h[3]) / 2;
		if (Math.abs(ahead + behind) / 2 > SOPRA) {
			return new float[3]; // it is not on this ground: on a lorry, on a ship, on a lift
		}
		return new float[] {(float) Math.clamp(Math.atan2(ahead - behind, 2 * length), -MUSO, MUSO), width < 0.05 ? 0 : (float) Math.clamp(Math.atan2(right - left, 2 * width), -FIANCO, FIANCO),
				(float) ((ahead + behind) / 2)};
	}

	/** How far over (or under) the box the ground is at a point; nothing where it is farther than a wheel can be: the vehicle is on a lorry, on a ship, in the air. */
	private static double sotto(Level level, double x, double y, double z, double far) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int by = Mth.floor(y + far); by >= Mth.floor(y - far - 1); by--) {
			at.set(Mth.floor(x), by, Mth.floor(z));
			BlockState state = level.getBlockState(at);
			double top = state.isAir() ? Double.NaN : suolo.cima(level, at, state, x, z);
			if (!Double.isNaN(top)) {
				double over = by + top - y;
				return Math.abs(over) > far ? 0 : over;
			}
		}
		return 0;
	}

	/** Leans a pose that stands at the foot of a vehicle, its nose to the north. */
	static void inclina(PoseStack pose, float pitch, float roll, float lift) {
		pose.translate(0, lift, 0);
		pose.rotateDegrees(Axis.XP, (float) Math.toDegrees(pitch));
		pose.rotateDegrees(Axis.ZP, (float) Math.toDegrees(roll));
	}

	public float muso(float partial) {
		return Mth.lerp(partial, pitchBefore, pitch);
	}

	public float fianco(float partial) {
		return Mth.lerp(partial, rollBefore, roll);
	}

	public float alto(float partial) {
		return Mth.lerp(partial, liftBefore, lift);
	}

	/** Leans the pose of a vehicle whose nose looks to the north there. */
	public static void inclina(PoseStack pose, float[] lies) {
		if (lies != null) {
			inclina(pose, lies[0], lies[1], lies[2]);
		}
	}

	/** How it lies now, for a frame: nose, right side, height; null when it lies flat. */
	public float[] ora(float partial) {
		float a = muso(partial), b = fianco(partial), c = alto(partial);
		return a == 0 && b == 0 && c == 0 ? null : new float[] {a, b, c};
	}
}
