package it.trapanimafia.world.client;

import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.world.live.CalendarSync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client entrypoint of the world feature. */
public final class WorldClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CityAutotest.register();
		Regia.register();
		LocationHud.register();
		Navigator.register();
		MiniMap.register();
		it.trapanimafia.world.client.mare.NaviRenderer.register();
		it.trapanimafia.world.client.mare.PescherecciRenderer.register();
		it.trapanimafia.world.client.cielo.AereiRenderer.register();
		it.trapanimafia.world.client.funivia.FuniviaRenderer.register();
		TrombaRenderer.register();
		it.trapanimafia.world.client.treno.TreniRenderer.register();
		it.trapanimafia.world.client.treno.BinariRenderer.register();
		it.trapanimafia.world.client.treno.SbarreRenderer.register();
		Paesaggio.register();
		StagioniClient.register();
		MuriSbiechi.register();
		ClientPlayNetworking.registerGlobalReceiver(CalendarSync.Today.TYPE, (today, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				CalendarSync.follow(today);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.world.guide.Portami.TYPE, (to, context) -> Navigator.go(to.name(), to.x(), to.z(), to.colour()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			HolyWeek.follow(null, HolyWeek.Phase.NONE);
			SanSilvestro.follow(null, SanSilvestro.Fase.NIENTE);
		});
	}
}
