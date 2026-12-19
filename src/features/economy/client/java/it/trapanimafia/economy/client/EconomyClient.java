package it.trapanimafia.economy.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small cash indicator in the top-right corner while in Trapani. */
public final class EconomyClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HudElementRegistry.addLast(TrapaniIds.id("cash"), EconomyClient::draw);
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Wallet w = mc.player.getAttached(EconomyFeature.WALLET);
		if (w == null) {
			return;
		}
		String text = Money.format(w.cash());
		int width = mc.font.width(text) + 10;
		int x = g.guiWidth() - width - 4;
		int y = 4;
		g.fill(x, y, x + width, y + 14, 0xA0141A22);
		g.fill(x, y + 13, x + width, y + 14, 0xFFC9A45C);
		g.text(mc.font, text, x + 5, y + 3, 0xFFFFE08A, true);
	}
}
