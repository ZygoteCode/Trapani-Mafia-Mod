package it.trapanimafia.world.client.mixin;

import it.trapanimafia.world.client.Atmosphere;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets {@link Atmosphere} add its layers after those of the game. The game puts the attributes of a level together in
 * this method and offers no event for it; nothing of it is replaced.
 */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
	private void trapani$addLayers(EnvironmentAttributeSystem.Builder builder, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> info) {
		Atmosphere.addLayers((ClientLevel) (Object) this, builder);
	}
}
