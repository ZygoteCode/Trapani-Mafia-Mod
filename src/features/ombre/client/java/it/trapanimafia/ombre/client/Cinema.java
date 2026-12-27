package it.trapanimafia.ombre.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.ombre.Messaggi.Gira;
import it.trapanimafia.ombre.OmbreSuoni;
import it.trapanimafia.ombre.Riprese;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Disegno.Forma;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/** The shot on the whole screen (phase 30 [DD-6]): two seconds of a dark figure in a corner, or four, a cut, black; then the town again. Over everything else, and one can leave it with the key that leaves anything. */
final class Cinema {
	private static Gira gira;
	private static int gone;

	private Cinema() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Gira.TYPE, (s, context) -> context.client().execute(() -> {
			gira = s;
			gone = 0;
			context.client().getSoundManager().play(SimpleSoundInstance.forLocalAmbience(s.ticks() > 50 ? OmbreSuoni.STACCO_LUNGO : OmbreSuoni.STACCO, 1, 0.9f));
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> gira = null));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (gira != null && (mc.gui.screen() instanceof PauseScreen || ++gone > gira.ticks())) {
				gira = null;
			}
		});
		HudElementRegistry.addLast(TrapaniIds.id("ombre_cinema"), Cinema::hud);
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (gira == null || mc.player == null) {
			return;
		}
		DeltaTracker delta = mc.getDeltaTracker();
		double t = Math.clamp((gone + delta.getGameTimeDeltaPartialTick(false)) / gira.ticks(), 0, 1);
		disegna(Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		}), g.guiWidth(), g.guiHeight(), gira.quale(), t);
	}

	/** The frame at a part of the shot, with the two black bands of a film. Draws it on anything. */
	static void disegna(Tela t, int w, int h, int which, double at) {
		double black = Riprese.nero(which, at);
		if (black < 1 && at < 0.9) {
			double scale = Math.max(w / (double) Riprese.LARGO, h / (double) Riprese.ALTO);
			int ox = (int) ((w - Riprese.LARGO * scale) / 2), oy = (int) ((h - Riprese.ALTO * scale) / 2);
			for (Forma f : Riprese.quadro(which, at)) {
				for (int[] r : Disegno.righe(f.punti(), scale)) {
					int x0 = Math.clamp(ox + r[1], 0, w), x1 = Math.clamp(ox + r[2], 0, w), y = oy + r[0];
					if (x1 > x0 && y >= 0 && y < h) {
						t.fill(x0, y, x1, y + 1, f.colore());
					}
				}
			}
			int band = h / 9;
			t.fill(0, 0, w, band, 0xFF000000);
			t.fill(0, h - band, w, h, 0xFF000000);
		}
		if (black > 0) {
			t.fill(0, 0, w, h, (int) (Math.clamp(black, 0, 1) * 255) << 24);
		}
	}
}
