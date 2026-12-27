package it.trapanimafia.ombre.client;

import it.trapanimafia.ombre.Messaggi.Guarda;
import it.trapanimafia.ombre.Messaggi.Posa;
import it.trapanimafia.phone.client.PhoneScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/** Counts how long the telephone is looked at, app by app, and tells the server every five seconds, or when something else is looked at (phase 30 [DD-43]). It says nothing else, and nobody else hears it. */
final class Contatore {
	private static final int OGNI = 100;
	private static String app;
	private static int ticks;

	private Contatore() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Contatore::tick);
		ClientPlayNetworking.registerGlobalReceiver(Posa.TYPE, (p, context) -> {
			if (PhoneScreen.mostra(context.client().gui.screen()) != null) {
				context.client().gui.setScreen(null);
			}
		});
	}

	private static void tick(Minecraft client) {
		String now = client.player == null ? null : PhoneScreen.mostra(client.gui.screen());
		if (app != null && (!app.equals(now) || ticks >= OGNI)) {
			if (ticks > 0 && client.player != null && ClientPlayNetworking.canSend(Guarda.TYPE)) {
				ClientPlayNetworking.send(new Guarda(app, ticks));
			}
			ticks = 0;
		}
		app = now;
		if (app != null) {
			ticks++;
		}
	}
}
