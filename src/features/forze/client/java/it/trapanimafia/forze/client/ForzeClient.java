package it.trapanimafia.forze.client;

import net.fabricmc.api.ClientModInitializer;

/** What the armed forces and the two services (phase 28) show. */
public final class ForzeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Bandiera.register();
	}
}
