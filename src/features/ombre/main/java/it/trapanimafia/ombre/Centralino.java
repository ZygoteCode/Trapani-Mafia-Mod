package it.trapanimafia.ombre;

import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Linea Ascolto Drepano, which one finds among one's numbers (phase 30 [DD-20]). At every level but at school. Server thread. */
final class Centralino {
	static final String NUMERO = "linea_ascolto", NOME = "Linea Ascolto Drepano";
	private static final Map<UUID, Linea> IN_CORSO = new HashMap<>();
	private static final Oggi AIUTATO = new Oggi("ombre_linea");

	private Centralino() {
	}

	static void clear() {
		IN_CORSO.clear();
	}

	static void register() {
		TrapaniEvents.CITY_ENTERED.register((p, first) -> {
			if (!TrapaniConfig.get().gameplay.schoolMode && PhoneService.data(p).contacts().stream().noneMatch(c -> NUMERO.equals(c.residentId()))) {
				PhoneService.addContact(p, NUMERO, NOME, PaginaLinea.T + "chi");
			}
		});
		Numeri.CALLS.put(NUMERO, p -> {
			if (TrapaniConfig.get().gameplay.schoolMode) {
				return PaginaLinea.T + "chiusa.breve";
			}
			boolean open = Linea.aperta(Taccuino.ora(p));
			IN_CORSO.put(p.getUUID(), Linea.PRONTO);
			UUID id = p.getUUID();
			TrapaniScheduler.later(44, server -> {
				ServerPlayer q = server.getPlayerList().getPlayer(id);
				if (q != null) {
					OmbreSuoni.suona(q, OmbreSuoni.VOCE, 0.7f);
					Pagine.mostra(q, "linea_ascolto:");
				}
			});
			return PaginaLinea.T + (open ? "risponde" : "chiusa.breve");
		});
		Pagine.register("linea_ascolto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Linea.aperta(Taccuino.ora(p)) || IN_CORSO.getOrDefault(p.getUUID(), Linea.PRONTO).domanda() > 0 ? PaginaLinea.di(IN_CORSO.getOrDefault(p.getUUID(), Linea.PRONTO), Malore.sta(p)) : PaginaLinea.chiusa();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("numeri")) {
					Pagine.mostra(p, "aiuto:numeri");
					return;
				}
				Linea l = IN_CORSO.getOrDefault(p.getUUID(), Linea.PRONTO);
				if (action.length() == 1 && Character.isDigit(action.charAt(0))) {
					Linea next = l.dice(action.charAt(0) - '0');
					IN_CORSO.put(p.getUUID(), next);
					if (next.domanda() == Linea.FINE && l.domanda() != Linea.FINE) {
						finisce(p, next);
					}
				}
			}
		});
	}

	/** Somebody has listened: it helps, once a day; and if one has asked for an appointment one has it. */
	private static void finisce(ServerPlayer p, Linea l) {
		long day = Ombre.giorno(p);
		if (!l.altro() && AIUTATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			AIUTATO.put(p.getUUID(), day);
			Ombre.salva(p, Ombre.di(p).aiuta(l.passo() == 1 ? 14 : 9, l.passo() == 1 ? 3 : 2));
		}
		if (l.passo() == 0 && !l.altro()) {
			Percorsi.chiede(p);
		}
	}
}
