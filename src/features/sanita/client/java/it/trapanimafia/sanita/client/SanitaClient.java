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
