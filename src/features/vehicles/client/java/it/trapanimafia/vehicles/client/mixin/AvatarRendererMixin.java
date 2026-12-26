package it.trapanimafia.vehicles.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.vehicles.client.SulManubrio;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player on an electric scooter is on their feet: the game has every passenger sit (phase 19 [UL-25]). On two wheels one leans with them (phase 15 [NC3-208]). */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void trapani$onFoot(Avatar player, AvatarRenderState state, float partial, CallbackInfo info) {
		SulManubrio.Posa how = SulManubrio.di(player, partial);
		if (how != null && how.onFoot()) {
			state.isPassenger = false;
			state.walkAnimationSpeed = 0;
		}
		if (how != null && how.steso() != null) { // on their back, on a stretcher (phase 27)
			state.isPassenger = false;
			state.walkAnimationSpeed = 0;
			state.bodyRot = how.verso();
			state.yRot = 0;
			state.xRot = 0;
		}
		state.setData(SulManubrio.KEY, how);
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void trapani$lean(AvatarRenderState state, PoseStack pose, float turn, float scale, CallbackInfo info) {
		SulManubrio.Posa how = state.getData(SulManubrio.KEY);
		if (how != null && how.steso() != null) {
			it.trapanimafia.residents.client.CittadinoRenderer.stende(pose, how.steso());
			return;
		}
		if (how != null && how.lean() != 0) {
			// about where the wheels are on the road
			pose.translate(0, -how.high(), 0);
			pose.rotateDegrees(Axis.ZP, (float) -Math.toDegrees(how.lean()));
			pose.translate(0, how.high(), 0);
		}
	}
}
