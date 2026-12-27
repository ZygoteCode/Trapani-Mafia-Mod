package it.trapanimafia.ombre.client;

import it.trapanimafia.ombre.Livello;
import it.trapanimafia.ombre.Messaggi.Quanto;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

/** What the module of the addictions shows (phase 30). */
public final class OmbreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SceltaLivello.register();
		Velo.register();
		Cinema.register();
		PhoneApps.register(new PaginaApp("aiuto", Component.translatable("trapani_mafia.phone.app.aiuto"), 0xFF3F7F86, "?", 27, null, 0));
		ClientPlayNetworking.registerGlobalReceiver(Quanto.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Livello.segui(p.livello());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Livello.segui(-1));
	}
}
