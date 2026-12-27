package it.trapanimafia.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/**
 * Whether somebody has a paper that says who they are (phase 32 [AD-9]): asked by who draws up a deed and by who enrols for a licence, answered by the last of the features. It never stops anybody for long: the receipt of a new one,
 * got at the window the same morning, is good as well.
 */
public final class Documento {
	/** Told by who keeps the papers; until then everybody is who they say. */
	public static volatile Predicate<ServerPlayer> valido = p -> true;

	private Documento() {
	}

	/** Asks for it, and says what to do to who has none that is good. @return whether they have to come back */
	public static boolean manca(ServerPlayer p) {
		if (valido.test(p)) {
			return false;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.documento.manca").withStyle(ChatFormatting.GOLD));
		return true;
	}
}
