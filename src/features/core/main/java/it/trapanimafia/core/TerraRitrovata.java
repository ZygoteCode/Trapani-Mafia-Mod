package it.trapanimafia.core;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/** The cooperative of the land taken from the organisations (phase 16 [NC-49], phase 25 [IT-51]): the feature that works it tells of every shift, a later one keeps its public books. */
public final class TerraRitrovata {
	/** A player has done a shift, on a day. */
	public static volatile BiConsumer<ServerPlayer, Long> turno = (p, day) -> {
	};
	/** How many crates there are at the edge of the grove in the morning: the more land, the more. */
	public static volatile IntSupplier casse = () -> 4;
	/** Whether the land has been hurt and is being planted again. */
	public static volatile java.util.function.BooleanSupplier ripianta = () -> false;

	/** What part of the wage, out of a hundred, somebody has who is there on trial (phase 30 [DD-24]); 0 for whoever is not. */
	public static volatile java.util.function.ToIntFunction<ServerPlayer> quota = p -> 0;

	private TerraRitrovata() {
	}
}
