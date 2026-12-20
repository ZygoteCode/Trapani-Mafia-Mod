package it.trapanimafia.viaggi.client;

import it.trapanimafia.viaggi.Biglietteria;
import it.trapanimafia.viaggi.CabinaEntity;
import it.trapanimafia.viaggi.ViaggiFeature;
import it.trapanimafia.world.client.funivia.FuniviaRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;

/** The cabins one rides are drawn by FuniviaRenderer with all the others: their entity draws nothing; the screen of the ticket machine. */
public final class ViaggiClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		it.trapanimafia.phone.client.PhoneApps.register(new PartenzeApp());
		EntityRendererProvider<CabinaEntity> none = NoopRenderer::new;
		Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ViaggiFeature.CABINA), none);
		EntityRendererProvider<it.trapanimafia.viaggi.TrenoEntity> train = NoopRenderer::new;
		Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ViaggiFeature.TRENO), train);
		EntityRendererProvider<it.trapanimafia.viaggi.AliscafoEntity> deck = NoopRenderer::new;
		Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ViaggiFeature.ALISCAFO), deck);
		// the trips to the comuni of the province leave from the «Provincia» app
		it.trapanimafia.memoria.client.ProvinciaApp.traveller = id -> ClientPlayNetworking.send(new it.trapanimafia.viaggi.Provincia.Vai(id));
		it.trapanimafia.memoria.client.ProvinciaApp.canLeave = id -> {
			var me = Minecraft.getInstance().player;
			return me != null && it.trapanimafia.viaggi.Provincia.canLeave(me.getX(), me.getZ(), id);
		};
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.viaggi.Gite.Gita.TYPE, (gita, context) -> context.client().execute(() -> Minecraft.getInstance().gui.setScreen(new GitaScreen(gita.island()))));
		ClientPlayNetworking.registerGlobalReceiver(Biglietteria.Vista.TYPE, (view, context) -> context.client().execute(() -> Minecraft.getInstance().gui.setScreen(new BiglietteriaScreen(view))));
		FuniviaAutotest.register();
		EgadiAutotest.register();
		TrenoAutotest.register();
		FuniviaRenderer.players = ride -> {
			var level = Minecraft.getInstance().level;
			if (level == null) {
				return 0;
			}
			for (Entity e : level.entitiesForRendering()) {
				if (e instanceof CabinaEntity c && c.ride() == ride) {
					return c.getPassengers().size();
				}
			}
			return 0;
		};
	}
}
