package it.trapanimafia.armi.client;

import it.trapanimafia.armi.Interruttori;
import it.trapanimafia.armi.Parte;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

/** What the module of who has a licence shows (phase 29). */
public final class ArmiClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		InMira.register();
		SceltaMondo.register();
		PhoneApps.register(new PaginaApp("documenti", Component.translatable("trapani_mafia.phone.app.documenti"), 0xFF7A6A3E, "Doc", 26, null, 0));
		ClientPlayNetworking.registerGlobalReceiver(Interruttori.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Parte.segui(p.accesi());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Parte.segui(-1));
	}
}
