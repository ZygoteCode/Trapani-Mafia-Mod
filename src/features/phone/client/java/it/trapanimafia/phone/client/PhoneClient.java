package it.trapanimafia.phone.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.phone.PhoneFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/** Client entrypoint of the phone: key binding, opening from the item, built-in apps. */
public final class PhoneClient implements ClientModInitializer {
	/** The mod's key category, registered in the core (the Italian key of the Sicilian language lives there too). */
	public static final KeyMapping.Category CATEGORY = it.trapanimafia.client.TrapaniKeys.CATEGORY;
	public static final KeyMapping OPEN = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.phone", InputConstants.KEY_Y, CATEGORY));

	private static volatile java.util.List<PhoneFeature.Entry> directory = java.util.List.of();
	private static volatile String lastOutcome = "";
	private static volatile PhoneFeature.CallView lastCall;

	/** The answer to the last call, or null while it rings. */
	public static PhoneFeature.CallView lastCall() {
		return lastCall;
	}

	static void clearCall() {
		lastCall = null;
	}

	/** Players reachable now, as last sent by the server. */
	public static java.util.List<PhoneFeature.Entry> directory() {
		return directory;
	}

	/** Outcome of the last message sent: "sent" or a translation key of the refusal. */
	public static String lastOutcome() {
		return lastOutcome;
	}

	static void requestDirectory() {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(PhoneFeature.Action.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new PhoneFeature.Action("directory"));
		}
	}

	/** Draws a photograph of the Gazzetta della Falce as wide as asked. @return the height it takes, 0 when there is none */
	public static int photograph(net.minecraft.client.gui.GuiGraphicsExtractor g, String name, int x, int y, int w) {
		return BuiltinApps.photograph(g, name, x, y, w);
	}

	/** A headline of the Gazzetta della Falce as the news app shows it (key with "|"-separated arguments). */
	public static net.minecraft.network.chat.Component headline(String news) {
		return BuiltinApps.headline(news);
	}

	@Override
	public void onInitializeClient() {
		BuiltinApps.register();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(PhoneFeature.Directory.TYPE, (payload, context) -> {
			directory = payload.entries();
			if (!payload.outcome().isEmpty()) {
				lastOutcome = payload.outcome();
				if (!"sent".equals(payload.outcome()) && context.client().player != null) {
					context.client().player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(payload.outcome()));
				}
			}
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(PhoneFeature.CallView.TYPE,
				(payload, context) -> lastCall = payload);
		MessagingAutotest.register();
		GuideAutotest.register();
		// a citizen's name tag is shown once they are in the player's contacts (introduced, or family)
		it.trapanimafia.residents.client.ResidentsClient.setNameKnown(id -> {
			var player = Minecraft.getInstance().player;
			it.trapanimafia.phone.PhoneData data = player == null ? null : player.getAttached(PhoneFeature.PHONE);
			if (data == null) {
				return false;
			}
			String key = id.toString();
			for (it.trapanimafia.phone.PhoneData.Contact c : data.contacts()) {
				if (c.residentId().equals(key)) {
					return true;
				}
			}
			return false;
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (OPEN.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null && mc.player.getInventory().contains(new ItemStack(PhoneFeature.TELEFONO))) {
					mc.gui.setScreen(new PhoneScreen());
				}
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() && player.getItemInHand(hand).is(PhoneFeature.TELEFONO)) {
				Minecraft.getInstance().gui.setScreen(new PhoneScreen());
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}
}
