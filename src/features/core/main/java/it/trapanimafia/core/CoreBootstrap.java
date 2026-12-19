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
		TrapaniItems.init();
		TrapaniCommands.init();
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
