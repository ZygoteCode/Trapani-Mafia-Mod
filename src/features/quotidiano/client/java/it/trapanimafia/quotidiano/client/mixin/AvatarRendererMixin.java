package it.trapanimafia.quotidiano.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.quotidiano.client.Mani;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player does with the hands in a game (phase 32) is seen by everybody. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void trapani$hands(Avatar who, AvatarRenderState state, float partial, CallbackInfo info) {
		Mani.prende(who, state, partial);
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void trapani$fall(AvatarRenderState state, PoseStack pose, float turn, float scale, CallbackInfo info) {
		Mani.cade(state, pose);
	}
}
