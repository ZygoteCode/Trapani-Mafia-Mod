package it.trapanimafia.armi.client;

import it.trapanimafia.armi.ArmiFeature;
import it.trapanimafia.armi.Interruttori;
import it.trapanimafia.armi.Parte;
import it.trapanimafia.armi.PiattelloEntity;
import it.trapanimafia.armi.SelvaticoEntity;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/** What the module of who has a licence shows (phase 29). */
public final class ArmiClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		InMira.register();
		it.trapanimafia.residents.client.CittadinoRenderer.fondine = Parte.FODERI::acceso;
		SceltaMondo.register();
		EntityRendererProvider<PiattelloEntity> clay = PiattelloRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ArmiFeature.PIATTELLO), clay);
		EntityRendererProvider<SelvaticoEntity> wild = SelvaticoRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ArmiFeature.SELVATICO), wild);
		EntityRendererProvider<SelvaticoEntity> dog = context -> new SelvaticoRenderer(context); // one of its own: the registry does not take the same twice
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ArmiFeature.CANE), dog);
		EntityRendererProvider<it.trapanimafia.armi.Freccia> arrow = FrecciaRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ArmiFeature.FRECCIA), arrow);
		PhoneApps.register(new PaginaApp("documenti", Component.translatable("trapani_mafia.phone.app.documenti"), 0xFF7A6A3E, "Doc", 26, null, 0));
		PhoneApps.register(new PaginaApp("caccia", Component.translatable("trapani_mafia.phone.app.caccia"), 0xFF5E7F4A, "Cac", 27, null, 0));
		ClientPlayNetworking.registerGlobalReceiver(Interruttori.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Parte.segui(p.accesi());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Parte.segui(-1));
	}
}
