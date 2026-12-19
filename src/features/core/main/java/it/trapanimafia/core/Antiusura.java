package it.trapanimafia.core;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;

/**
 * Who falls behind with the rent or the mortgage (phase 16 [NC-59]): the anti-usury fund offers a loan without interest before anybody else offers one
 * with. Called by realestate, answered by civic.
 */
public final class Antiusura {
	/** A player fell behind with a payment for a property (its label). */
	public static volatile BiConsumer<ServerPlayer, String> behind = (p, label) -> {
	};

	private Antiusura() {
	}
}
