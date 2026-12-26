package it.trapanimafia.forze.client;

import it.trapanimafia.forze.ForzeFeature;
import it.trapanimafia.forze.Schiera;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** What the armed forces and the two services (phase 28) show. */
public final class ForzeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Bandiera.register();
		EntityRendererProvider<Schiera> none = NoopRenderer::new; // one sees who is in it
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ForzeFeature.SCHIERA), none);
	}
}
