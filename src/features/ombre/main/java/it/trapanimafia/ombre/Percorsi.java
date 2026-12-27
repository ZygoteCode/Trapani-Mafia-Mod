package it.trapanimafia.ombre;

import net.minecraft.server.level.ServerPlayer;

/** The way out of it, for who plays (phase 30 [DD-18]). Server thread. */
final class Percorsi {
	private Percorsi() {
	}

	/** One has said yes to a first appointment. */
	static void chiede(ServerPlayer p) {
		Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
	}
}
