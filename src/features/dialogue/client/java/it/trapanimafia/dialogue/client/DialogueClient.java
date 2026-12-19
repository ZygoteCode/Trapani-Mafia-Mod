package it.trapanimafia.dialogue.client;

import it.trapanimafia.dialogue.net.DialoguePayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.function.Predicate;

/** Client entrypoint of the dialogue feature. */
public final class DialogueClient implements ClientModInitializer {
	/** Chooses an option of the open conversation, as a click on it does. @return whether it was there */
	public static boolean choose(String option) {
		return Minecraft.getInstance().gui.screen() instanceof DialogueScreen screen && choose(screen, o -> o.id().equals(option));
	}

	/** The same with the first option whose name begins so. */
	public static boolean chooseFirst(String prefix) {
		return Minecraft.getInstance().gui.screen() instanceof DialogueScreen screen && choose(screen, o -> o.id().startsWith(prefix));
	}

	private static boolean choose(DialogueScreen screen, Predicate<DialoguePayloads.View.Opt> wanted) {
		var found = screen.view().options().stream().filter(wanted).findFirst();
		found.ifPresent(o -> ClientPlayNetworking.send(new DialoguePayloads.Choice(screen.entityId(), o.id())));
		return found.isPresent();
	}

	@Override
	public void onInitializeClient() {
		DialogueAutotest.register();
		NameDayAutotest.register();
		ClientPlayNetworking.registerGlobalReceiver(DialoguePayloads.View.TYPE, (payload, context) -> {
			var mc = context.client();
			if (mc.gui.screen() instanceof DialogueScreen screen && screen.entityId() == payload.entityId()) {
				screen.update(payload);
			} else {
				mc.gui.setScreen(new DialogueScreen(payload));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(DialoguePayloads.Close.TYPE, (payload, context) -> {
			var mc = context.client();
			if (mc.gui.screen() instanceof DialogueScreen screen && screen.entityId() == payload.entityId()) {
				mc.gui.setScreen(null);
			}
		});
	}
}
