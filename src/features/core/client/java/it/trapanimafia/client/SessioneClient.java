package it.trapanimafia.client;

import it.trapanimafia.core.Sessione;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** What the screen has been told of a world, the pins on the map, the houses for sale, the taxi on its way, is forgotten on leaving it [NC2-9]: the fields of sessione/stati_client.txt go back as they were when the game started. */
final class SessioneClient {
	private static Sessione.Memoria memoria;

	private SessioneClient() {
	}

	static void init() {
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> memoria = Sessione.Memoria.legge("/sessione/stati_client.txt"));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
			if (memoria != null) {
				memoria.ridai();
			}
		}));
	}
}
