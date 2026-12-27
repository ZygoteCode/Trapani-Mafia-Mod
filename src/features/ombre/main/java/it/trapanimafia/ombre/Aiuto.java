package it.trapanimafia.ombre;

import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** The app «Aiuto» on the phone (phase 30 [DD-19]). It is always there, at every level. Server thread. */
final class Aiuto {
	private Aiuto() {
	}

	static void register() {
		Pagine.app("aiuto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Resident r = null;
				try {
					String who = Taccuino.conti(p).chi();
					r = who.isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(who));
				} catch (IllegalArgumentException e) {
					// a save written by hand: nobody is named
				}
				return PaginaAiuto.comeStai(Ombre.di(p), Taccuino.offerte(p), Taccuino.conti(p), Taccuino.tasca(p), r == null ? "" : r.identity().firstName(), Ombre.ora(p), Ombre.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("paga") && !Domani.restituisce(p)) {
					p.sendOverlayMessage(Component.translatable(PaginaAiuto.T + "conto.non_basta"));
				}
			}
		});
	}
}
