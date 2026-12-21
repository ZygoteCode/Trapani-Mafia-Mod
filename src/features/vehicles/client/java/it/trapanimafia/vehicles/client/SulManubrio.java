package it.trapanimafia.vehicles.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Who rides an electric scooter: on their feet, one ahead of the other, the hands on the handlebar (phase 19 [UL-25]). */
public final class SulManubrio {
	public static final RenderStateDataKey<Boolean> KEY = RenderStateDataKey.create(() -> "trapani_mafia: sul manubrio");

	private SulManubrio() {
	}

	public static void pose(PlayerModel model, AvatarRenderState state) {
		if (!Boolean.TRUE.equals(state.getData(KEY))) {
			return;
		}
		model.rightArm.xRot = model.leftArm.xRot = -1.05f;
		model.rightArm.yRot = -0.12f;
		model.leftArm.yRot = 0.12f;
		model.rightArm.zRot = model.leftArm.zRot = 0f;
		model.rightLeg.xRot = -0.16f;
		model.leftLeg.xRot = 0.18f;
	}
}
