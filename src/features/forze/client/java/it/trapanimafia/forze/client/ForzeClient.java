package it.trapanimafia.forze.client;

import it.trapanimafia.forze.ForzeFeature;
import it.trapanimafia.forze.Interruttori;
import it.trapanimafia.forze.Schiera;
import it.trapanimafia.forze.Sistema;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import it.trapanimafia.world.live.cielo.Voli;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/** What the armed forces and the two services (phase 28) show. */
public final class ForzeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Bandiera.register();
		Pattuglia.register();
		Vetri.register();
		Costa.register();
		Mirino.register();
		Modellino.register();
		Anelli.register();
		Cruscotto.register();
		Schizzi.register();
		SimulatoreScreen.register();
		PhoneApps.register(new PaginaApp("concorsi", Component.translatable("trapani_mafia.phone.app.concorsi"), 0xFF4F5A7C, "Con", 24, null, 0));
		EntityRendererProvider<Schiera> none = NoopRenderer::new; // one sees who is in it
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.SCHIERA), none);
		EntityRendererProvider<it.trapanimafia.forze.Aeroplanino> paper = AeroplaninoRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.AEROPLANINO), paper);
		EntityRendererProvider<it.trapanimafia.forze.Simulacro> wood = SimulacroRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.SIMULACRO), wood);
		EntityRendererProvider<it.trapanimafia.forze.Stazione> trailer = StazioneRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.STAZIONE), trailer);
		EntityRendererProvider<it.trapanimafia.forze.CacciaEntity> jet = CacciaRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.CACCIA), jet);
		EntityRendererProvider<it.trapanimafia.forze.BattelloEntity> boat = BattelloRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.BATTELLO), boat);
		ClientPlayNetworking.registerGlobalReceiver(Interruttori.TYPE, (p, context) -> {
			if (!context.client().hasSingleplayerServer()) {
				Sistema.segui(p.accesi());
				Voli.daCapo();
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.forze.InMare.Notizia.TYPE, (p, context) -> Costa.stato = p.stato());
		PhoneApps.register(new PaginaApp("mare", Component.translatable("trapani_mafia.phone.app.mare"), 0xFF2F7F9C, "Mar", 25, null, 0));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			Costa.stato = it.trapanimafia.forze.GuardiaCostiera.Stato.NIENTE;
			Sistema.segui(-1);
			Voli.daCapo();
		});
	}
}
