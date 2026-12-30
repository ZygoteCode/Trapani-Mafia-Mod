package it.trapanimafia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.trapanimafia.core.Riparo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Consumer;

/** Somebody of ours who trips does not bring the world down with them: the game stops at the first creature that fails, here only those of others do. */
@Mixin(Level.class)
abstract class LevelMixin {
	@WrapMethod(method = "guardEntityTick")
	private <T extends Entity> void trapaniMafia$underARoof(Consumer<T> tick, T entity, Operation<Void> original) {
		if (!Riparo.nostra(entity)) {
			original.call(tick, entity);
			return;
		}
		try {
			original.call(tick, entity);
		} catch (RuntimeException e) {
			Riparo.caduta(entity, e);
		}
	}
}
