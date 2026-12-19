package it.trapanimafia.factions.client;

import it.trapanimafia.factions.FactionsFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client entrypoint of the factions feature. */
public final class FactionsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ProvinceAutotest.register();
		ClientPlayNetworking.registerGlobalReceiver(FactionsFeature.OpenChoice.TYPE,
				(payload, context) -> context.client().gui.setScreen(new RoleChoiceScreen(payload.schoolMode())));
	}
}
