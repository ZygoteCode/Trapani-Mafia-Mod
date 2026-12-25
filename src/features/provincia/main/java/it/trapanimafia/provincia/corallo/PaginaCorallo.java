package it.trapanimafia.provincia.corallo;

import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The order book of the coral worker, for one client (phase 25 [IT-45]). Pure. */
final class PaginaCorallo {
	static final String K = "trapani_mafia.corallo_ordini.";
	private static final int ORO = 0xD6AA42, ORO_SCURO = 0x96702A, ROSSO = 0xCE2C32, CHIARO = 0xF07A6E;

	private PaginaCorallo() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component cosa(String thing) {
		return Component.translatable("item.trapani_mafia." + thing);
	}

	private static int[] tondo(double x, double y, double rx, double ry, int n) {
		int[] out = new int[2 * n];
		for (int k = 0; k < n; k++) {
			out[2 * k] = (int) Math.round(x + rx * Math.cos(Math.TAU * k / n));
			out[2 * k + 1] = (int) Math.round(y + ry * Math.sin(Math.TAU * k / n));
		}
		return out;
	}

	private static Disegno perla(Disegno d, double x, double y, double r) {
		return d.poligono(ROSSO, tondo(x, y, r, r, 8)).pieno((int) Math.round(x - r / 2), (int) Math.round(y - r / 2), (int) Math.round(x - r / 2) + 1, (int) Math.round(y - r / 2) + 1, CHIARO);
	}

	/** The jewel on its sheet of paper, as he sketches it for who orders. */
	static Disegno disegno(String thing) {
		Disegno d = new Disegno(66).pieno(30, 0, 150, 66, 0xEFE4CC).cornice(30, 0, 150, 66, 0xC8B48A);
		switch (thing) {
			case "orecchini_corallo" -> {
				for (int x : new int[] {68, 112}) {
					d.linea(ORO_SCURO, x, 14, x + 3, 9, x, 5, x - 3, 9).poligono(ORO, tondo(x, 20, 8, 7, 8));
					perla(d, x, 20, 3);
					d.poligono(ROSSO, tondo(x, 41, 7, 13, 12)).pieno(x - 3, 33, x - 2, 38, CHIARO).pieno(x - 1, 54, x + 2, 57, ORO);
				}
			}
			case "spilla_corallo" -> {
				d.poligono(ORO, tondo(90, 33, 36, 25, 16)).poligono(0xF6EED8, tondo(90, 33, 28, 18, 16));
				for (int k = 0; k < 12; k++) {
					perla(d, 90 + 32 * Math.cos(Math.TAU * (k + 0.5) / 12), 33 + 21.5 * Math.sin(Math.TAU * (k + 0.5) / 12), 2);
				}
				d.poligono(ROSSO, 72, 44, 88, 32, 100, 20, 103, 22, 92, 34, 75, 46).poligono(ROSSO, 88, 32, 78, 22, 81, 21, 91, 31).poligono(ROSSO, 92, 34, 108, 34, 108, 37, 91, 37).linea(CHIARO, 76, 42, 90, 31);
			}
			case "specchietto_corallo" -> {
				d.pieno(87, 44, 93, 63, ORO).pieno(85, 60, 95, 64, ORO_SCURO).poligono(ORO, tondo(90, 25, 23, 22, 16)).poligono(0xBFD8E2, tondo(90, 25, 16, 15, 16)).poligono(0xEAF6FA, 80, 20, 86, 14, 89, 14, 81, 24);
				for (int k = 0; k < 10; k++) {
					perla(d, 90 + 19.5 * Math.cos(Math.TAU * k / 10), 25 + 18.5 * Math.sin(Math.TAU * k / 10), 2);
				}
				perla(d, 90, 52, 2);
			}
			default -> {
				d.linea(0xB8282E, 62, 2, 90, 12, 118, 2).poligono(ORO, tondo(90, 37, 25, 25, 16)).poligono(ORO_SCURO, tondo(90, 12, 4, 4, 8));
				perla(d, 90, 37, 5);
				for (int k = 0; k < 6; k++) {
					perla(d, 90 + 15 * Math.cos(Math.TAU * k / 6), 37 + 15 * Math.sin(Math.TAU * k / 6), 5);
				}
			}
		}
		return d;
	}

	/** @param thing what one is thinking of, {@code whom} for whom, by name; "" for oneself */
	static Pagina di(Ordine o, String thing, String whom, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		if (!o.cosa.isEmpty()) {
			w.disegno(disegno(o.cosa)).dato(t("ordinato"), cosa(o.cosa)).dato(t("per"), o.nome.isEmpty() ? t("per_me") : Component.literal(o.nome)).dato(t("saldo"), Component.literal(Money.format(o.saldo())));
			if (day >= o.pronto) {
				w.buono(t("pronto")).tasto(t("tasto.ritira", Money.format(o.saldo())), "corallo:ritira");
			} else {
				w.testo(t("pronto_tra", PaginaTerre.giorni(o.pronto - day)));
			}
		} else {
			w.testo(t("come")).disegno(disegno(thing)).tasto(t("tasto.cosa", cosa(thing)), "corallo:cosa").tasto(t("tasto.per", whom.isEmpty() ? t("per_me") : Component.literal(whom)), "corallo:per");
			w.dato(t("prezzo"), Component.literal(Money.format(Ordine.prezzo(thing)))).piccolo(t("dietro")).tasto(t("tasto.ordina", Money.format(Ordine.prezzo(thing) / 2)), "corallo:ordina");
		}
		if (!o.cliente.isEmpty()) {
			w.riga().titolo(t("lavoro")).testo(t("lavoro_per", o.cliente, t("occasione." + o.occasione))).dato(t("lavoro_come"), Component.translatable("trapani_mafia.corallo.grado." + o.grado)).dato(t("lavoro_entro"), PaginaTerre.giorni(Math.max(0, o.scade - day)))
					.dato(t("lavoro_paga"), Component.literal(Money.format(Ordine.paga(o.grado))));
		}
		if (o.consegnati > 0) {
			w.riga().piccolo(t(o.consegnati == 1 ? "consegnato" : "consegnati", o.consegnati));
		}
		return w.pagina("corallo");
	}
}
