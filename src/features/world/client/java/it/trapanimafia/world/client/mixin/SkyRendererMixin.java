package it.trapanimafia.world.client.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import it.trapanimafia.world.client.FarBackdrop;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts {@link FarBackdrop} at the end of the sky, where the game has no event: in the picture of the sky itself, so that the
 * last chunks fade into the land behind them. Nothing of the sky is replaced.
 */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = "prepare", at = @At("HEAD"))
	private void trapani$prepare(SkyRenderState state, CallbackInfo info) {
		FarBackdrop.prepare();
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void trapani$horizon(SkyRenderState state, RenderPass pass, Vector4f fog, CallbackInfo info) {
		FarBackdrop.render(state, pass);
	}
}
