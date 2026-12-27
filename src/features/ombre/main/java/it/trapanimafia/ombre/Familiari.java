package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Serd;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The afternoon of those at home (phase 30 [DD-25]): Fridays from three to five (in the town's short calendar every other Wednesday is a holiday), in the large house. Four small stories in which one may cover, stay, or lose one's temper, and four lines to put on the fridge. Server thread. */
final class Familiari implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.familiari.";

	static void register() {
		DialogueOptions.register(new Familiari());
		Pagine.register("familiari", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Familiari.pagina(Taccuino.vicino(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Vicino v = Taccuino.vicino(p);
				if (action.equals("avanti")) {
					Vicino next = v.avanti();
					Taccuino.salva(p, next);
					if (next.finito() && next.volte() != v.volte() && next.volte() == 1) {
						Taccuino.salva(p, Taccuino.amico(p).consigliato());
					}
				} else if (action.equals("ancora")) {
					Taccuino.salva(p, v.daCapo());
				} else if (action.length() == 1 && Character.isDigit(action.charAt(0))) {
					Taccuino.salva(p, v.dice(action.charAt(0) - '0'));
				}
				Pagine.apri(p, "familiari:");
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static Pagina pagina(Vicino v) {
		Pagina.Penna w = new Pagina.Penna();
		if (v.finito()) {
			w.titolo(t("fine.titolo")).disegno(frigo()).testo(t("fine.testo")).riga();
			for (int k = 0; k < 4; k++) {
				w.buono(t("riga." + k));
			}
			return w.riga().tasto(t("ancora"), "familiari:ancora").pagina("familiari/fine");
		}
		w.titolo(t("titolo", v.scena() + 1, Vicino.SCENE)).disegno(scena(v.scena(), v.risposta()));
		if (v.risposta() < 0) {
			w.testo(t("scena." + v.scena()));
			for (int k = 0; k < 3; k++) {
				w.tasto(t("scena." + v.scena() + ".r" + k), "familiari:" + k);
			}
			return w.pagina("familiari");
		}
		return w.testo(t("scena." + v.scena() + ".e" + v.risposta())).tasto(t(v.scena() + 1 == Vicino.SCENE ? "ultima" : "avanti"), "familiari:avanti").pagina("familiari");
	}

	// ------------------------------------------------------------------ the drawings

	/** Two people and what is between them: a wallet, a telephone, a clock, a calendar. How far they are says how it went. */
	private static Disegno scena(int n, int answer) {
		int w = Disegno.LARGO, near = answer == Vicino.RESTA ? 16 : answer == 2 ? -14 : 0;
		Disegno d = new Disegno(70).pieno(0, 0, w, 70, n == 2 ? 0x3A4256 : 0xE9E0CC).pieno(0, 52, w, 70, n == 2 ? 0x2C3344 : 0xC2AE8A).pieno(0, 50, w, 53, n == 2 ? 0x222838 : 0x9A8460);
		int a = 52 + near, b = 128 - near;
		PaginaPercorso.busto(d, a, 34, 0x3F7F86, 0xD6A07A, 0x5A3320, true);
		PaginaPercorso.busto(d, b, 34, answer == 0 ? 0x6E6A62 : 0xC8663A, 0xC98F6A, 0x2A1C14, false);
		int x = 90;
		switch (n) {
			case 0 -> d.pieno(x - 9, 40, x + 9, 52, 0x6B4A30).pieno(x - 9, 43, x + 9, 45, 0x8A6A44).pieno(x - 6, 36, x + 5, 41, 0x7FB88A).pieno(x - 4, 34, x + 7, 39, 0x93C99C);
			case 1 -> d.pieno(x - 6, 32, x + 6, 54, 0x1E2024).pieno(x - 5, 34, x + 5, 50, 0x7FB8C8).pieno(x - 2, 51, x + 2, 53, 0x8E969B).linea(0xF2C96A, x - 12, 34, x - 9, 38).linea(0xF2C96A, x + 12, 34, x + 9, 38);
			case 2 -> d.pieno(x - 9, 12, x + 10, 31, 0xF6F2E6).cornice(x - 10, 11, x + 10, 31, 0x8A6A44).linea(0x2A2A2E, x, 21, x, 14).linea(0x2A2A2E, x, 21, x + 1, 15).pieno(152, 6, 174, 28, 0x141A2A).cornice(151, 5, 174, 28, 0x8A6A44).pieno(158, 11, 160, 13, 0xF6F0D8).pieno(167, 19, 168, 20, 0xF6F0D8);
			default -> {
				d.pieno(x - 12, 10, x + 13, 34, 0xFDFBF4).pieno(x - 12, 10, x + 13, 16, 0xC2392E);
				for (int k = 0; k < 12; k++) {
					d.pieno(x - 9 + 6 * (k % 4), 19 + 5 * (k / 4), x - 6 + 6 * (k % 4), 22 + 5 * (k / 4), k == 0 ? 0xE8A33A : 0xCFC8B4);
				}
			}
		}
		if (answer == Vicino.RESTA) {
			d.pieno(a + 10, 50, b - 9, 54, 0xD6A07A); // a hand on a hand
		}
		return d;
	}

	/** Four lines held by four magnets. */
	private static Disegno frigo() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0xE9E0CC).pieno(46, 0, 134, 64, 0xF3F4F2).pieno(46, 18, 134, 20, 0xC5CACD).pieno(126, 4, 129, 14, 0x9AA2A6).pieno(126, 26, 129, 50, 0x9AA2A6).pieno(66, 24, 108, 60, 0xFFF9E8);
		for (int k = 0; k < 4; k++) {
			d.pieno(71, 30 + 7 * k, 100 - 4 * (k % 3), 32 + 7 * k, 0x5A7A80);
		}
		return d.pieno(64, 22, 70, 28, 0xC2392E).pieno(104, 22, 110, 28, 0x3A6FB4).pieno(54, 5, 64, 13, 0xF0C93A).pieno(74, 4, 92, 15, 0xFFFFFF).pieno(77, 10, 89, 13, 0x7FB86A).poligono(0xD9663F, 80, 10, 80, 7, 83, 5, 86, 7, 86, 10);
	}

	// ------------------------------------------------------------------ at the door

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if ("serd/ascolto/trapani".equals(Custodi.chiave(r.id())) && Serd.familiari(Ombre.giorno(p), Taccuino.ora(p))) {
			out.add(new DialogueOptions.Option("ombre_familiari", t("opzione"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_familiari") || !"serd/ascolto/trapani".equals(Custodi.chiave(r.id()))) {
			return null;
		}
		if (Taccuino.vicino(p).finito()) {
			Taccuino.salva(p, Taccuino.vicino(p).daCapo());
		}
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "familiari:"));
		return new DialogueOptions.Reply(Spoken.key(T + "dice"), true);
	}
}
