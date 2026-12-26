package it.trapanimafia.forze;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/** The other half of the app of the calls: the civil service, which has its own pages (phase 28 [FA-27]). Until it is there, or where it is switched off, its place is empty. */
final class Concorsi {
	/** What the other call has to show and to do. */
	interface Civile {
		/** What the first page says of it. */
		void voce(ServerPlayer p, Pagina.Penna w);

		Pagina pagina(ServerPlayer p, String about);

		void tasto(ServerPlayer p, String about, String action);
	}

	static volatile Civile altro;

	private Concorsi() {
	}

	static Consumer<Pagina.Penna> voce(ServerPlayer p) {
		Civile c = altro;
		return c == null || !Sistema.SERVIZIO_CIVILE.acceso() ? null : w -> c.voce(p, w);
	}

	static Pagina civile(ServerPlayer p, String about) {
		Civile c = altro;
		return c == null || !Sistema.SERVIZIO_CIVILE.acceso() ? null : c.pagina(p, about);
	}

	static void tasto(ServerPlayer p, String about, String action) {
		Civile c = altro;
		if (c != null && Sistema.SERVIZIO_CIVILE.acceso()) {
			c.tasto(p, about, action);
		}
	}
}
