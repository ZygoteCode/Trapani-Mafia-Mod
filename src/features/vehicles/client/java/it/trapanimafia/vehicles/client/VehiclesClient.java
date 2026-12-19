package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;

/** Client entrypoint of the vehicles feature: model layers and renderers. */
public final class VehiclesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		for (VehicleType kind : VehicleType.values()) {
			ModelLayerRegistry.registerModelLayer(VehicleModels.layer(kind), () -> VehicleModels.create(kind));
			EntityRendererProvider<VehicleEntity> provider = context -> new VehicleRenderer(context, kind);
			Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.type(kind)), provider);
		}
		// at the wheel the navigator keeps to the carriageways and to the one-way streets
		it.trapanimafia.world.client.Navigator.driving(() -> {
			var player = net.minecraft.client.Minecraft.getInstance().player;
			return player != null && player.getVehicle() instanceof VehicleEntity car && car.getFirstPassenger() == player;
		});
		VehicleAutotest.register();
		TaxiClient.init();
		BusAutotest.register();
	}
}
