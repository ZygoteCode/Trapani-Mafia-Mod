package it.trapanimafia.forze.client;

import it.trapanimafia.forze.ForzeFeature;
import it.trapanimafia.forze.Schiera;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.client.PaginaApp;
import net.fabricmc.api.ClientModInitializer;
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
		PhoneApps.register(new PaginaApp("concorsi", Component.translatable("trapani_mafia.phone.app.concorsi"), 0xFF4F5A7C, "Con", 24, null, 0));
		EntityRendererProvider<Schiera> none = NoopRenderer::new; // one sees who is in it
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.SCHIERA), none);
	}
}
