package it.trapanimafia.forze.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.forze.CacciaEntity;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who flies the jet is not drawn upright through its glass: the one with the helmet drawn with it sits there instead (phase 28 [FA-45]). */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Unique
	private static final RenderStateDataKey<Boolean> TRAPANI$IN_THE_JET = RenderStateDataKey.create(() -> "trapani_mafia:in_the_jet");

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void trapani$jet(Avatar who, AvatarRenderState state, float partial, CallbackInfo info) {
		state.setData(TRAPANI$IN_THE_JET, who.getVehicle() instanceof CacciaEntity);
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void trapani$small(AvatarRenderState state, PoseStack pose, float turn, float scale, CallbackInfo info) {
		if (Boolean.TRUE.equals(state.getData(TRAPANI$IN_THE_JET))) {
			pose.scale(0.001f, 0.001f, 0.001f);
		}
	}
}
