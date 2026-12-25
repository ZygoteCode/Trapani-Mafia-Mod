package it.trapanimafia.world.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.trapanimafia.world.client.StagioniClient;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The colour of the grass by the month (phase 14 [TF-25]): on the client alone, and only in Trapani. */
@Mixin(Biome.class)
abstract class ErbaMixin {
	@ModifyReturnValue(method = "getGrassColor", at = @At("RETURN"), require = 0)
	private int trapani$season(int colour) {
		return StagioniClient.erba(colour);
	}
}
