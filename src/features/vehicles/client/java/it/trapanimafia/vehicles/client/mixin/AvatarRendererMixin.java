package it.trapanimafia.vehicles.client.mixin;

import it.trapanimafia.residents.entity.InPiedi;
import it.trapanimafia.vehicles.client.SulManubrio;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player on an electric scooter is on their feet: the game has every passenger sit (phase 19 [UL-25]). */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void trapani$onFoot(Avatar player, AvatarRenderState state, float partial, CallbackInfo info) {
		boolean standing = player.getVehicle() instanceof InPiedi v && v.standing(player);
		if (standing) {
			state.isPassenger = false;
			state.walkAnimationSpeed = 0;
		}
		state.setData(SulManubrio.KEY, standing);
	}
}
