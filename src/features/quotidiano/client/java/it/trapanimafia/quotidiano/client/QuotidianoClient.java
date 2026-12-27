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
		PhoneApps.register(new PaginaApp("stelle", Component.translatable("trapani_mafia.phone.app.stelle"), 0xFFE0A526, "3★", 31, null, 0));
		PhoneApps.register(new PaginaApp("chat", Component.translatable("trapani_mafia.phone.app.chat"), 0xFF3E8F52, "Ch", 32, null, 0));
		PhoneApps.register(new PaginaApp("stagioni", Component.translatable("trapani_mafia.phone.app.stagioni"), 0xFFB5562F, "Sta", 33, null, 0));
		PhoneApps.register(new PaginaApp("universita", Component.translatable("trapani_mafia.phone.app.universita"), 0xFF6B4A8C, "Un", 34, null, 0));
	}
}
