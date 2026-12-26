package it.trapanimafia.armi.client.mixin;

import it.trapanimafia.armi.client.InMira;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Through the glass of the carbine one looks as through a spyglass: slowly, in a round window (phase 29 [AR-2]). */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "isScoping", at = @At("HEAD"), cancellable = true)
	private void trapani$glass(CallbackInfoReturnable<Boolean> info) {
		if (InMira.vetro((Player) (Object) this)) {
			info.setReturnValue(true);
		}
	}
}
