package it.trapanimafia.silvestro;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The cardboard that is left (phase 31 [CB-34, CB-36]): whoever picks it up has it in their hands until they find a bin or somebody with a sack. */
final class Resti {
	private Resti() {
	}

	static void raccoglie(ServerPlayer p, int many) {
		if (many <= 0) {
			return;
		}
		ItemStack paper = new ItemStack(SilvestroFeature.RESTI, many);
		if (!p.getInventory().add(paper)) {
			p.drop(paper, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.raccolto").withStyle(ChatFormatting.GREEN));
	}
}
