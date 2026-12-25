package it.trapanimafia.world.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.trapanimafia.world.client.StagioniClient;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The leaves of the season in the place of those of the ground, only while the land is drawn (phase 14 [TF-13]): whoever draws it another way shows them as they are. */
@Mixin(RenderSectionRegion.class)
abstract class ZolleMixin {
	@ModifyReturnValue(method = "getBlockState", at = @At("RETURN"), require = 0)
	private BlockState trapani$season(BlockState state) {
		return StagioniClient.mostra(state);
	}
}
