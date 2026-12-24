package it.trapanimafia.world.client.mixin;

import it.trapanimafia.world.client.EffettiClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The ceiling on the flames and the smoke that are drawn in a tick, whoever makes them (phase 26 [VF-50]): the game offers no event for it. */
@Mixin(ClientLevel.class)
abstract class FiammeMixin {
	@Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true)
	private void trapani$ceiling(ParticleOptions what, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double vx, double vy, double vz, CallbackInfo info) {
		if (!EffettiClient.passa(what, ((ClientLevel) (Object) this).getGameTime())) {
			info.cancel();
		}
	}
}
