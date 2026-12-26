package it.trapanimafia.sanita.client;

import it.trapanimafia.sanita.BarellaEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** What the health service (phase 27) shows. */
public final class SanitaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererProvider<BarellaEntity> bed = BarellaRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(BarellaEntity.TIPO), bed);
		SintomiSchermo.register();
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("salute", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.salute"), 0xFF2A8E96, "Sal", 52, null, 48));
	}
}
