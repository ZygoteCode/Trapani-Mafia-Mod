package it.trapanimafia.forze.client.mixin;

import it.trapanimafia.forze.client.Mirino;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who looks through the training piece at the range sees as one does through a spyglass: near, slowly, in a round window (phase 28 [FA-23]). */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "isScoping", at = @At("HEAD"), cancellable = true)
	private void trapani$range(CallbackInfoReturnable<Boolean> info) {
		if (Mirino.guarda((Player) (Object) this)) {
			info.setReturnValue(true);
		}
	}
}
