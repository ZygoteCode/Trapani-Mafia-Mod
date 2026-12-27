package it.trapanimafia.ombre;

import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Malori;
import it.trapanimafia.sanita.Serd;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** The app «Aiuto» on the phone (phase 30 [DD-19]). It is always there, at every level; whoever opens it when they are not well finds one thing to do before all the others. Server thread. */
final class Aiuto {
	private Aiuto() {
	}

	static void register() {
		Pagine.app("aiuto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				boolean school = TrapaniConfig.get().gameplay.schoolMode, bad = Malore.sta(p);
				return switch (about) {
					case "adesso" -> bad ? PaginaMalore.adesso(Malore.chiamato(p) || Malori.stato(p) > 1) : PaginaAiuto.indice(school, false, Taccuino.procedimento(p));
					case "numeri" -> PaginaAiuto.numeri(Elenco.numeri(), school);
					case "dove" -> PaginaAiuto.dove(Serd.sedi(), Serd.orari());
					case "amico" -> PaginaMalore.amico();
					case "come" -> school ? PaginaAiuto.indice(true, bad) : come(p);
					case "percorso" -> school ? PaginaAiuto.indice(true, bad) : PaginaPercorso.stato(Taccuino.programma(p), Taccuino.gruppo(p), null, Ombre.giorno(p));
					default -> PaginaAiuto.indice(school, bad, Taccuino.procedimento(p));
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				switch (action) {
					case "indietro" -> Pagine.apri(p, "aiuto:");
					case "adesso", "numeri", "dove", "amico", "come", "percorso" -> Pagine.apri(p, "aiuto:" + action);
					case "118" -> Malore.chiama118(p);
					case "casa" -> Malore.chiamaCasa(p);
					case "linea" -> chiama(p);
					case "lettera" -> Pagine.mostra(p, "prefettura:lettera");
					case "paga" -> {
						if (!Domani.restituisce(p)) {
							p.sendOverlayMessage(Component.translatable(PaginaAiuto.T + "conto.non_basta"));
						}
					}
					default -> {
						if (action.startsWith("va/")) {
							Serd.sedi().stream().filter(s -> action.endsWith("/" + s.id())).findFirst().ifPresent(s -> Pagine.portami(p, Component.translatable(PaginaAiuto.T + "dove.nome", s.nome()), s.x(), s.z()));
						}
					}
				}
			}
		});
	}

	/** The line of the game, straight from here. */
	static void chiama(ServerPlayer p) {
		var line = Numeri.CALLS.get(Centralino.NUMERO);
		if (line != null) {
			OmbreSuoni.suona(p, OmbreSuoni.LINEA, 0.7f);
			p.sendOverlayMessage(Component.translatable(line.apply(p)));
		}
	}

	private static Pagina come(ServerPlayer p) {
		Resident r = null;
		try {
			String who = Taccuino.conti(p).chi();
			r = who.isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(who));
		} catch (IllegalArgumentException e) {
			// a save written by hand: nobody is named
		}
		return PaginaAiuto.comeStai(Ombre.di(p), Taccuino.offerte(p), Taccuino.conti(p), Taccuino.tasca(p), r == null ? "" : r.identity().firstName(), Taccuino.procedimento(p), Ombre.ora(p), Ombre.giorno(p));
	}
}
