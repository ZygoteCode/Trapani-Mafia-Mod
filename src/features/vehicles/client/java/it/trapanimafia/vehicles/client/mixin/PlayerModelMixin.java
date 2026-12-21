package it.trapanimafia.vehicles.client.mixin;

import it.trapanimafia.vehicles.client.SulManubrio;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hands of who rides an electric scooter are on its handlebar (phase 19 [UL-25]). */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void trapani$handlebar(AvatarRenderState state, CallbackInfo info) {
		SulManubrio.pose((PlayerModel) (Object) this, state);
	}
}
