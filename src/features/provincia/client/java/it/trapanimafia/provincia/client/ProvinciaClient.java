package it.trapanimafia.provincia.client;

import net.fabricmc.api.ClientModInitializer;

/** What the province that lives (phase 20) shows on the phone. */
public final class ProvinciaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ProvinciaApp.register();
		it.trapanimafia.provincia.client.fuoco.FuocoClient.register();
		FumoClient.register();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.provincia.pompieri.SalaOperativa.Comincia.TYPE,
				(q, context) -> context.client().gui.setScreen(new SalaScreen(q.seme())));
	}
}
