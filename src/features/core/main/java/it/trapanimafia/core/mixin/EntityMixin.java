package it.trapanimafia.core.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.trapanimafia.core.Riparo;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * One can get on what does not last (phase 33). The game lets nobody ride a creature of a kind that is not saved with the world, and most of our vehicles are of such kinds, because they
 * belong to the hour and not to the world: under the groups of the Mysteries there was nobody, and on the cable car, on the train, on the stretcher one could not get. Whoever is on
 * board when the game is closed finds themself where they were, on foot: with a vehicle that is not saved the game does so by itself.
 */
@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyExpressionValue(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
	private boolean trapaniMafia$onBoard(boolean saved, Entity vehicle) {
		return saved || Riparo.nostra(vehicle);
	}
}
