package it.trapanimafia.quotidiano.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.sportelli.Messaggi.InFila;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The little ticket of the queue at the edge of the screen (phase 32 [AD-8]): one's number, who is being called, how long it will take. It is torn off when one has done. */
final class Biglietto {
	private static final int W = 84, PAPER = 0xFFFBF7EA, INK = 0xFF24262B, RED = 0xFFC2352B, GREY = 0xFF7B7768;
	private static InFila ora = InFila.NIENTE;

	private Biglietto() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(InFila.TYPE, (p, context) -> context.client().execute(() -> ora = p));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> ora = InFila.NIENTE));
		HudElementRegistry.addLast(TrapaniIds.id("quotidiano_biglietto"), Biglietto::hud);
	}

	/** For the previews. */
	static void mostra(InFila what) {
		ora = what;
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (ora.numero() <= 0 || mc.player == null || mc.gui.hud.isHidden() || mc.gui.screen() != null && !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)) {
			return;
		}
		disegna(g, mc.font, g.guiWidth() - W - 8, g.guiHeight() / 2 - 34, ora);
	}

	static void disegna(GuiGraphicsExtractor g, Font font, int x, int y, InFila q) {
		boolean mine = q.sportello() > 0;
		int h = 62;
		g.fill(x + 2, y + 2, x + W + 2, y + h + 2, 0x40000000);
		g.fill(x, y, x + W, y + h, PAPER);
		for (int k = 0; k < W; k += 6) { // torn from the machine
			g.fill(x + k, y - 2, x + k + 3, y, PAPER);
		}
		g.fill(x, y + 11, x + W, y + 12, mine ? RED : 0xFFCFC7AE);
		centro(g, font, Component.translatable("trapani_mafia.fila.biglietto"), x, y + 2, GREY);
		g.pose().pushMatrix();
		g.pose().translate(x + W / 2f, y + 16);
		g.pose().scale(2.4f, 2.4f);
		String n = String.valueOf(q.numero());
		g.text(font, n, -font.width(n) / 2, 0, mine ? RED : INK, false);
		g.pose().popMatrix();
		if (mine) {
			centro(g, font, Component.translatable(q.presente() ? "trapani_mafia.fila.biglietto.qui" : "trapani_mafia.fila.biglietto.vai", q.sportello()), x, y + 40, RED);
		} else {
			centro(g, font, Component.translatable("trapani_mafia.fila.biglietto.chiamano", q.chiamato()), x, y + 39, INK);
			centro(g, font, Component.translatable(q.davanti() == 0 ? "trapani_mafia.fila.biglietto.prossimo" : "trapani_mafia.fila.biglietto.davanti", q.davanti(), q.minuti()), x, y + 50, GREY);
		}
	}

	/** In the middle of the ticket, smaller when it would not fit. */
	private static void centro(GuiGraphicsExtractor g, Font font, Component c, int x, int y, int ink) {
		float s = Math.min(1, (W - 6) / (float) Math.max(1, font.width(c)));
		g.pose().pushMatrix();
		g.pose().translate(x + W / 2f, y + (1 - s) * 4);
		g.pose().scale(s, s);
		g.text(font, c, -font.width(c) / 2, 0, ink, false);
		g.pose().popMatrix();
	}
}
