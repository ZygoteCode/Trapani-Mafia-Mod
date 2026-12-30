package it.trapanimafia.core;

/** Initializes core services shared by all features. */
public final class CoreBootstrap {
	private static boolean initialized;

	private CoreBootstrap() {
	}

	public static synchronized void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		TrapaniConfig.load();
		TrapaniScheduler.init();
		Sessione.register();
		Era.register();
		Oggi.register();
		TrapaniItems.init();
		TrapaniCommands.init();
		Scelte.register();
		Incolumi.register();
		// the names of real bosses are kept out of the chat (docs/studi/MAFIA_E_ANTIMAFIA.md, 5.6)
		net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
			if (NomiBloccati.contains(message.signedContent())) {
				sender.sendSystemMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.nomi_bloccati"));
				return false;
			}
			int reach = TrapaniConfig.get().gameplay.proximityChat;
			if (reach > 0 && Prossimita.inCity.test(sender)) {
				// a voice in the street: only who is near hears it, in grey with the name
				Prossimita.say(sender, message.signedContent(), reach);
				return false;
			}
			return true;
		});
		TrapaniCommands.contribute((root, context) -> root.then(net.minecraft.commands.Commands.literal("reload")
				.requires(TrapaniCommands.ADMIN)
				.executes(c -> {
					TrapaniConfig.load();
					c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.translatable("trapani_mafia.command.reloaded",
							TrapaniConfig.path().toString()), true);
					return 1;
				})));
	}
}
