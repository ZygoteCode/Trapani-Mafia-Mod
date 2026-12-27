package it.trapanimafia.ombre.client;

import it.trapanimafia.armi.SelvaticoEntity;
import it.trapanimafia.armi.client.SelvaticoRenderer;
import it.trapanimafia.ombre.Livello;
import it.trapanimafia.ombre.Messaggi.Quanto;
import it.trapanimafia.ombre.MezzoFermoEntity;
import it.trapanimafia.ombre.OmbreFeature;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import it.trapanimafia.vehicles.Guida;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/** What the module of the addictions shows (phase 30). */
public final class OmbreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SceltaLivello.register();
		Velo.register();
		Cinema.register();
		Guida.mano = new Mani();
		EntityRendererProvider<SelvaticoEntity> dog = context -> new SelvaticoRenderer(context);
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(OmbreFeature.CANE), dog);
		EntityRendererProvider<MezzoFermoEntity> van = MezzoFermoRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(OmbreFeature.MEZZO), van);
		Contatore.register();
		PhoneApps.register(new PaginaApp("tempo", Component.translatable("trapani_mafia.phone.app.tempo"), 0xFF5A62C8, "T", 28, null, 0));
		PhoneApps.register(new PaginaApp("aiuto", Component.translatable("trapani_mafia.phone.app.aiuto"), 0xFF3F7F86, "?", 27, null, 0));
		ClientPlayNetworking.registerGlobalReceiver(Quanto.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Livello.segui(p.livello());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Livello.segui(-1));
	}
}
