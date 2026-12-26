package it.trapanimafia.forze.client.mixin;

import it.trapanimafia.forze.client.Mirino;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Up in the turret, at one of the places of the long range, and on the station one looks through a glass that brings things nearer (phase 28 [FA-46, FA-47]). */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
	private void trapani$sight(boolean first, float effects, CallbackInfoReturnable<Float> info) {
		if (first && Mirino.inTorretta((AbstractClientPlayer) (Object) this)) {
			info.setReturnValue(Mirino.VICINO);
		} else if (first && Mirino.allaStazione((AbstractClientPlayer) (Object) this)) {
			info.setReturnValue(Mirino.CIELO);
		}
	}
}
