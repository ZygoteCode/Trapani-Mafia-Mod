package it.trapanimafia.justice;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** What others do with the time of a sentence (phase 32 [NC2-21]): who comes to visit, who waits at the gate. */
public final class InIstituto {
	/** Told every second of who is serving a sentence, with the seconds that are left; and at the end of it, with where one comes out. */
	public interface Visite {
		void secondo(ServerPlayer p, int left);

		void uscita(ServerPlayer p, BlockPos gate);
	}

	public static volatile Visite visite;

	private InIstituto() {
	}

	/** Whether somebody is serving a sentence. */
	public static boolean dentro(ServerPlayer p) {
		return JusticeFeature.data(p).detained();
	}

	/** How many things are written on somebody's record. */
	public static int reati(ServerPlayer p) {
		return JusticeFeature.data(p).nextId();
	}
}
