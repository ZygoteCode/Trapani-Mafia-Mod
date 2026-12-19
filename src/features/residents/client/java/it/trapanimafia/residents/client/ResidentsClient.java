package it.trapanimafia.residents.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.ResidentsFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Client entrypoint of the residents feature. */
public final class ResidentsClient implements ClientModInitializer {
	private static java.util.function.Predicate<java.util.UUID> nameKnown = id -> true;

	/**
	 * Decides whether the local player knows a resident's name (their name tag is shown only then).
	 * The phone feature answers from the contacts the player has been introduced to.
	 */
	public static void setNameKnown(java.util.function.Predicate<java.util.UUID> predicate) {
		nameKnown = predicate;
	}

	public static boolean knowsName(java.util.UUID resident) {
		return nameKnown.test(resident);
	}

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(CittadinoModel.LAYER, CittadinoMesh::create);
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(TrapaniIds.id("ritratti"), (ResourceManagerReloadListener) resources -> Ritratti.clear());
		EntityRendererProvider<it.trapanimafia.residents.entity.CittadinoEntity> provider = CittadinoRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ResidentsFeature.CITTADINO), provider);
		EntityRendererProvider<it.trapanimafia.residents.entity.SeatEntity> seat = net.minecraft.client.renderer.entity.NoopRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ResidentsFeature.SEAT), seat);
	}
}
