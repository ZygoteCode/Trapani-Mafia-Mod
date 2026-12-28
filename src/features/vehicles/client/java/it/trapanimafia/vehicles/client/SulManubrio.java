package it.trapanimafia.vehicles.client;

import it.trapanimafia.client.mesh.Rullata;
import it.trapanimafia.residents.entity.InPiedi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * How a player is on a vehicle (phase 15 [NC3-209], phase 19 [UL-25]): on their feet on the electric scooter, one ahead of the other; the hands of who drives on what the model has for them, a handlebar or a wheel; leaning
 * with what has two wheels.
 */
public final class SulManubrio {
	/**
	 * @param onFoot the legs of who stands on a scooter
	 * @param arms   the turns of the right arm about x and y, then of the left one; null for those of the game
	 * @param steso  who lies on a stretcher: how high it is over their feet, how far the heels are from there (Giaciglio); null for the others; {@code verso} which way the head is
	 * @param lean   how much the vehicle leans, in radians, more than nothing to the right; over the ground by high blocks
	 */
	public record Posa(boolean onFoot, float[] arms, float lean, float high, float[] steso, float verso) {
		Posa(boolean onFoot, float[] arms, float lean, float high) {
			this(onFoot, arms, lean, high, null, 0);
		}
	}

	public static final RenderStateDataKey<Posa> KEY = RenderStateDataKey.create(() -> "trapani_mafia: sul manubrio");
	public static final RenderStateDataKey<it.trapanimafia.client.mesh.Assetto.Posa> ASSETTO = RenderStateDataKey.create(() -> "trapani_mafia: assetto");
	/** How far the seat of a player is over their feet, and how large they are drawn. */
	private static final float HIPS = 0.6f * 16, SIZE = 0.9375f;
	/** What the hands hold, written in the models by tools/gen_mezzi.py: right hand and left hand, in pixels, x to the right, y up, z behind. */
	private static final Map<VehicleType, float[]> PRESE = new EnumMap<>(VehicleType.class);

	private SulManubrio() {
	}

	static void prese(VehicleType kind, float[] holds) {
		if (holds == null) {
			PRESE.remove(kind);
		} else {
			PRESE.put(kind, holds);
		}
	}

	/** How a player is drawn now, or null when there is nothing to say. */
	public static Posa di(net.minecraft.world.entity.Avatar who, float partial) {
		if (who.getVehicle() instanceof it.trapanimafia.residents.entity.Giaciglio bed && bed.steso(who)) {
			return new Posa(false, null, 0, 0, new float[] {bed.sopra(who), bed.talloni(who)}, who.getVehicle().getYRot(partial));
		}
		boolean onFoot = who.getVehicle() instanceof InPiedi v && v.standing(who);
		if (!(who.getVehicle() instanceof VehicleEntity car)) {
			return onFoot ? new Posa(true, null, 0, 0) : null;
		}
		boolean drives = who instanceof Player && car.getControllingPassenger() == who;
		float[] holds = drives ? PRESE.get(car.kind()) : null, seat = car.kind().seat(0);
		float lean = due(car.kind()) ? Rullata.di(car, 1.3f).piega(partial) : 0;
		return new Posa(onFoot, holds == null ? null : braccia(holds, seat), lean, seat[1] - HIPS / 16);
	}

	private static boolean due(VehicleType kind) {
		return kind == VehicleType.MOTORINO || kind.pedals();
	}

	/** The turns of two straight arms towards what the hands hold, from a seat (x to the left, y up, z ahead, in blocks). */
	static float[] braccia(float[] holds, float[] seat) {
		float[] out = new float[4];
		for (int k = 0; k < 2; k++) {
			// in the space of the model of a player: x to the left, y down from the neck, z behind; the right shoulder first
			double x = -(holds[k * 3] + seat[0] * 16) / SIZE - (k == 0 ? -5 : 5), y = 24 - (holds[k * 3 + 1] - seat[1] * 16 + HIPS) / SIZE - 2, z = (holds[k * 3 + 2] + seat[2] * 16) / SIZE;
			double far = Math.max(0.01, Math.sqrt(x * x + y * y + z * z));
			out[k * 2] = (float) -Math.acos(y / far);
			out[k * 2 + 1] = (float) Math.atan2(-x, -z);
		}
		return out;
	}

	public static void pose(PlayerModel model, AvatarRenderState state) {
		Posa p = state.getData(KEY);
		if (p == null) {
			return;
		}
		if (p.arms != null) {
			model.rightArm.xRot = p.arms[0];
			model.rightArm.yRot = p.arms[1];
			model.leftArm.xRot = p.arms[2];
			model.leftArm.yRot = p.arms[3];
			model.rightArm.zRot = model.leftArm.zRot = 0f;
		}
		if (p.onFoot) {
			if (p.arms == null) {
				model.rightArm.xRot = model.leftArm.xRot = -1.05f;
				model.rightArm.yRot = -0.12f;
				model.leftArm.yRot = 0.12f;
				model.rightArm.zRot = model.leftArm.zRot = 0f;
			}
			model.rightLeg.xRot = -0.16f;
			model.leftLeg.xRot = 0.18f;
		}
	}
}
