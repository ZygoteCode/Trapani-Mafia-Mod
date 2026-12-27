package it.trapanimafia.quotidiano.client;

import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.network.chat.Component;

/** The life of every day on the screen (phase 32). */
public final class QuotidianoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Biglietto.register();
		CartaScreen.register();
		it.trapanimafia.quotidiano.client.sport.GiocoClient.register();
		it.trapanimafia.quotidiano.client.motori.PompaDisegnata.register();
		PhoneApps.register(new PaginaApp("carte", Component.translatable("trapani_mafia.phone.app.carte"), 0xFF2C6E8C, "Id", 29, Component.translatable("trapani_mafia.carte.campo"), 9));
		PhoneApps.register(new PaginaApp("meteo", Component.translatable("trapani_mafia.phone.app.meteo"), 0xFF4A90C2, "Met", 30, null, 0));
	}
}
