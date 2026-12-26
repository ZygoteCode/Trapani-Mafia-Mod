package it.trapanimafia.armi.client.mixin;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.client.InMira;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who takes aim sees a little nearer; through the glass of the carbine, much nearer (phase 29 [AR-2]). */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
	private void trapani$aim(boolean first, float effects, CallbackInfoReturnable<Float> info) {
		Arma a = first ? InMira.mira((AbstractClientPlayer) (Object) this) : null;
		if (a != null) {
			info.setReturnValue(a.vista());
		}
	}
}
