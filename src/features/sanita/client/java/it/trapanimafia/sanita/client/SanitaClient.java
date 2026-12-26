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
		EntityRendererProvider<it.trapanimafia.sanita.VoloEntity> flies = context -> new VoloRenderer(context, false), sails = context -> new VoloRenderer(context, true);
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(it.trapanimafia.sanita.VoloEntity.ELICOTTERO), flies);
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(it.trapanimafia.sanita.VoloEntity.BARCA), sails);
		SintomiSchermo.register();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.sanita.SalaOperatoria.Apri.TYPE, (packet, context) -> context.client().execute(() -> context.client().gui.setScreen(new PrecisioneScreen(packet))));
		// what the keys ask of the helicopter, for who is at its controls: ahead and back, to the sides, up with the jump, down with the sprint
		it.trapanimafia.sanita.VoloEntity.tasti = p -> {
			if (!(p instanceof net.minecraft.client.player.LocalPlayer me) || net.minecraft.client.Minecraft.getInstance().gui.screen() != null) {
				return it.trapanimafia.sanita.Pilotaggio.Comandi.NIENTE;
			}
			var k = me.input.keyPresses;
			return new it.trapanimafia.sanita.Pilotaggio.Comandi((k.forward() ? 1 : 0) - (k.backward() ? 1 : 0), (k.right() ? 1 : 0) - (k.left() ? 1 : 0), (k.jump() ? 1 : 0) - (k.sprint() ? 1 : 0));
		};
		// how old the food one carries is, for who looks at it before eating
		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			String id = stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			long since = it.trapanimafia.sanita.QualitaCibo.deperibile(id) ? it.trapanimafia.sanita.Cibo.preso(stack) : Long.MIN_VALUE;
			var level = net.minecraft.client.Minecraft.getInstance().level;
			if (since != Long.MIN_VALUE && level != null) {
				var now = it.trapanimafia.sanita.QualitaCibo.stato(id, Math.max(0, it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime()) - since));
				lines.add(net.minecraft.network.chat.Component.translatable(now.key()).withStyle(switch (now) {
					case FRESCO -> net.minecraft.ChatFormatting.DARK_GREEN;
					case IERI -> net.minecraft.ChatFormatting.YELLOW;
					case VECCHIO -> net.minecraft.ChatFormatting.RED;
				}));
			}
		});
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("salute", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.salute"), 0xFF2A8E96, "Sal", 52, null, 48));
	}
}
