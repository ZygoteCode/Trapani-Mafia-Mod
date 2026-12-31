package it.trapanimafia.core.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.trapanimafia.core.Singolare;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** In the sentences of the mod, and in no others, what follows a number that is one is in the singular ({@link Singolare}). */
@Mixin(TranslatableContents.class)
abstract class TranslatableContentsMixin {
	@Shadow
	@Final
	private String key;

	@ModifyExpressionValue(method = "decompose", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList$Builder;build()Lcom/google/common/collect/ImmutableList;"))
	private ImmutableList<FormattedText> trapaniMafia$one(ImmutableList<FormattedText> parts) {
		return key.startsWith("trapani_mafia.") ? ImmutableList.copyOf(Singolare.pezzi(parts)) : parts;
	}
}
