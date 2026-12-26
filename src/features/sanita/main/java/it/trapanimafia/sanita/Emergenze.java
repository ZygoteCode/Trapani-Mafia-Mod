package it.trapanimafia.sanita;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Those of the town who are unwell in the street, and whom somebody may call for (phase 27 [OS-17]). Server thread. */
final class Emergenze {
	/** One of them: who, with what, where. */
	record Una(UUID chi, String condizione, double x, double z) {
	}

	private Emergenze() {
	}

	/** The nearest one to a player that nobody has called for yet, or null. */
	static Una presso(ServerPlayer p, double within) {
		return null;
	}

	/** Somebody has called for them. */
	static Soccorso chiama(ServerLevel city, Una one, UUID caller) {
		return Soccorsi.chiama(city, one.chi(), false, caller, one.condizione(), one.x(), one.z(), true);
	}
}
