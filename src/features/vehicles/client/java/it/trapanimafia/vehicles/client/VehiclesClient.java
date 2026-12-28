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
	/** The horn of whoever drives (phase 16). */
	public static final net.minecraft.client.KeyMapping HORN = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(
			new net.minecraft.client.KeyMapping("key.trapani_mafia.clacson", com.mojang.blaze3d.platform.InputConstants.KEY_N, it.trapanimafia.phone.client.PhoneClient.CATEGORY));

	@Override
	public void onInitializeClient() {
		it.trapanimafia.vehicles.VehicleEntity.inclinato = it.trapanimafia.client.mesh.Assetto::sposta;
		Autoradio.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Motori::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (HORN.consumeClick()) {
				if (mc.player != null && mc.player.getVehicle() instanceof it.trapanimafia.vehicles.VehicleEntity
						&& net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(it.trapanimafia.vehicles.Clacson.Suona.TYPE)) {
					net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new it.trapanimafia.vehicles.Clacson.Suona());
				}
			}
		});
		ModelLayerRegistry.registerModelLayer(CarroAttrezziRenderer.LAYER, SoccorsoModels::carroAttrezzi);
		ModelLayerRegistry.registerModelLayer(CompattatoreRenderer.LAYER, RifiutiModels::compattatore);
		EntityRendererProvider<it.trapanimafia.vehicles.CompattatoreEntity> compattatore = CompattatoreRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.COMPATTATORE), compattatore);
		ModelLayerRegistry.registerModelLayer(AutobotteRenderer.LAYER, AutobotteModels::autobotte);
		EntityRendererProvider<it.trapanimafia.vehicles.AutobotteEntity> autobotte = AutobotteRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.AUTOBOTTE), autobotte);
		ModelLayerRegistry.registerModelLayer(CestelloRenderer.LAYER, CestelloModels::cestello);
		EntityRendererProvider<it.trapanimafia.vehicles.CestelloEntity> cestello = CestelloRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.CESTELLO), cestello);
		ModelLayerRegistry.registerModelLayer(SpazzatriceRenderer.LAYER, SpazzatriceModels::spazzatrice);
		EntityRendererProvider<it.trapanimafia.vehicles.SpazzatriceEntity> spazzatrice = SpazzatriceRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.SPAZZATRICE), spazzatrice);
		EntityRendererProvider<it.trapanimafia.vehicles.CarroAttrezziEntity> carro = CarroAttrezziRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(VehiclesFeature.CARRO_ATTREZZI), carro);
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
		// a lorry keeps to the way of the heavy vehicles, out of the old town and off the seafront (phase 19 [UL-27])
		it.trapanimafia.world.client.Navigator.heavy(() -> {
			var player = net.minecraft.client.Minecraft.getInstance().player;
			return player != null && player.getVehicle() instanceof VehicleEntity car && car.kind() == VehicleType.CAMION;
		});
		VehicleAutotest.register();
		TaxiClient.init();
		BusAutotest.register();
	}
}
