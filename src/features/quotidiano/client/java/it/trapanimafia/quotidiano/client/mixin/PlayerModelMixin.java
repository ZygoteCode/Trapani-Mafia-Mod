package it.trapanimafia.quotidiano.client.mixin;

import it.trapanimafia.quotidiano.client.Mani;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The arms of who plays (phase 32). */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void trapani$hands(AvatarRenderState state, CallbackInfo info) {
		Mani.posa((PlayerModel) (Object) this, state);
	}
}
