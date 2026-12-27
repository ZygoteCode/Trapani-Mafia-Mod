package it.trapanimafia.ombre.client;

import it.trapanimafia.ombre.Livello;
import it.trapanimafia.ombre.Messaggi.Quanto;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** What the module of the addictions shows (phase 30). */
public final class OmbreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SceltaLivello.register();
		Velo.register();
		Cinema.register();
		ClientPlayNetworking.registerGlobalReceiver(Quanto.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Livello.segui(p.livello());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Livello.segui(-1));
	}
}
