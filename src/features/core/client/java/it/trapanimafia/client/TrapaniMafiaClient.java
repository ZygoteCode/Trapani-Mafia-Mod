package it.trapanimafia.client;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Client entrypoint: renderers, screens, key bindings and HUD live in the features; here the Italian of the Sicilian
 * language ({@link Talianu}) and the language check of the autotest (the Sicilian language declared in pack.mcmeta must
 * appear and translate the mod's interface, with the Italian where it is promised).
 */
public final class TrapaniMafiaClient implements ClientModInitializer {
	private static String previous = "it_it";

	@Override
	public void onInitializeClient() {
		TrapaniMafiaMod.LOGGER.info("Client Trapani Mafia pronto.");
		Talianu.init();
		SessioneClient.init();
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			var lm = ctx.mc.getLanguageManager();
			ctx.check(lm.getLanguages().containsKey("scn_it"), "Sicilian (scn_it) is among the game languages");
			previous = lm.getSelected();
			lm.setSelected("scn_it");
			ctx.mc.options.languageCode = "scn_it";
			ctx.mc.reloadResourcePacks();
			return true;
		});
		steps.add(ClientAutotest.waitTicks(240));
		steps.add(ctx -> {
			String messages = I18n.get("trapani_mafia.phone.app.messages");
			String news = I18n.get("trapani_mafia.phone.app.news");
			String memoria = I18n.get("trapani_mafia.memoria.intro");
			ctx.check("Missaggi".equals(messages), "Sicilian interface: Messaggi -> " + messages);
			ctx.check("Nutizzi".equals(news), "Sicilian interface: Notizie -> " + news);
			ctx.check(memoria.startsWith("Vittime innocenti"), "keys kept in Italian on purpose (Memoria) stay Italian, not English: " + memoria);
			String done = I18n.get("gui.done");
			String given = I18n.get("commands.gamemode.success.self", "x");
			ctx.check("Fattu".equals(done) && given.contains("modalità"), "Minecraft's own texts are in Sicilian where the mod has them, in Italian and not in English elsewhere: gui.done -> " + done + ", a command -> " + given);
			Component chat = Talianu.decorate(Component.translatable("trapani_mafia.world.goodbye"));
			String hover = chat.getStyle().getHoverEvent() instanceof HoverEvent.ShowText text ? text.value().getString() : "";
			ctx.check(hover.contains("Hai lasciato Trapani"), "a Sicilian chat message shows its Italian on hover: " + hover);
			ctx.mc.getLanguageManager().setSelected(previous);
			ctx.mc.options.languageCode = previous;
			ctx.mc.reloadResourcePacks();
			return true;
		});
		steps.add(ClientAutotest.waitTicks(240));
		steps.add(ctx -> {
			ctx.check(I18n.get("trapani_mafia.phone.app.messages").equals("Messaggi"), "back to Italian");
			Component chat = Talianu.decorate(Component.translatable("trapani_mafia.world.goodbye"));
			ctx.check(chat.getStyle().getHoverEvent() == null, "in Italian the chat messages get no Italian hover");
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
