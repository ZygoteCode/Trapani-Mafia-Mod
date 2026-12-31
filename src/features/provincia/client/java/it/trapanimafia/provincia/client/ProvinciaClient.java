package it.trapanimafia.provincia.client;

import net.fabricmc.api.ClientModInitializer;

/** What the province that lives (phase 20) shows on the phone. */
public final class ProvinciaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ProvinciaApp.register();
		TappeAutotest.register();
		it.trapanimafia.provincia.client.fuoco.FuocoClient.register();
		FumoClient.register();
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.provincia.pompieri.GommoneEntity> boat = GommoneRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(it.trapanimafia.provincia.pompieri.GommoneEntity.TIPO), boat);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.provincia.pompieri.SalaOperativa.Comincia.TYPE,
				(q, context) -> context.client().gui.setScreen(new SalaScreen(q.seme())));
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.provincia.cava.MacchinaCavaEntity> quarry = it.trapanimafia.provincia.client.cava.MacchinaCavaRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(it.trapanimafia.provincia.cava.MacchinaCavaEntity.TIPO), quarry);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.provincia.cava.Cava.Leggi.TYPE,
				(q, context) -> context.client().gui.setScreen(new it.trapanimafia.provincia.client.cava.PareteScreen(q.seme())));
	}
}
