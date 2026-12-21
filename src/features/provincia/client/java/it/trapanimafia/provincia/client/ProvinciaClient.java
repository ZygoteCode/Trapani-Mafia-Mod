package it.trapanimafia.provincia.client;

import net.fabricmc.api.ClientModInitializer;

/** What the province that lives (phase 20) shows on the phone. */
public final class ProvinciaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ProvinciaApp.register();
		it.trapanimafia.provincia.client.fuoco.FuocoClient.register();
	}
}
