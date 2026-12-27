package it.trapanimafia.silvestro.client;

import it.trapanimafia.silvestro.BottoEntity;
import it.trapanimafia.silvestro.SilvestroFeature;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

/** The last night of the year on the screen (phase 31). */
public final class SilvestroClient implements ClientModInitializer {
	/** The datum of what burns in a hand. */
	static DataComponentType<Long> acceso() {
		return SilvestroFeature.acceso();
	}

	@Override
	public void onInitializeClient() {
		EntityRendererProvider<BottoEntity> one = BottoRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(SilvestroFeature.BOTTO), one);
		Volanti.register();
		Fuochi.register();
		Notte.register();
	}
}
