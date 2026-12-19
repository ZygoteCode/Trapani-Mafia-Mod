package it.trapanimafia.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** The proximity chat (phase 16 [NC-87]): what is said in the street reaches who is near; who is alone hears only the echo of their voice. */
public final class Prossimita {
	/** Whether a player is in the city dimension. Set by world. */
	public static volatile Predicate<ServerPlayer> inCity = p -> false;

	private Prossimita() {
	}

	/** Whether a listener at a distance hears a voice that reaches so far. */
	public static boolean hears(double distance, int reach) {
		return distance <= reach;
	}

	static void say(ServerPlayer sender, String text, int reach) {
		Component line = Component.translatable("trapani_mafia.chat.voce", sender.getName(), text).withStyle(ChatFormatting.WHITE);
		int heard = 0;
		for (ServerPlayer p : sender.level().getServer().getPlayerList().getPlayers()) {
			if (p.level() == sender.level() && hears(p.distanceTo(sender), reach)) {
				p.sendSystemMessage(line);
				heard += p == sender ? 0 : 1;
			}
		}
		if (heard == 0) {
			sender.sendSystemMessage(Component.translatable("trapani_mafia.chat.nessuno", reach).withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
