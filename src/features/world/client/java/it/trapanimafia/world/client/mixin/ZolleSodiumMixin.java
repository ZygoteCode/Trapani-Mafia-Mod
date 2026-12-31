package it.trapanimafia.world.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.trapanimafia.world.client.StagioniClient;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ZolleMixin} for those who play with Sodium, which reads the land it draws through a slice of its own. Without Sodium there is nothing to change, and nothing happens. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
abstract class ZolleSodiumMixin {
	@ModifyReturnValue(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"), require = 0)
	private BlockState trapani$season(BlockState state) {
		return StagioniClient.mostra(state);
	}
}
