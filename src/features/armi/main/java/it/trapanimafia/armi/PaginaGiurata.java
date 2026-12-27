package it.trapanimafia.armi;

import it.trapanimafia.armi.Porta.Caso;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheets of who stands at the door of a bank (phase 29 [AR-41]): the agency, somebody who comes up, what came of it, the report. Pure. */
final class PaginaGiurata {
	private PaginaGiurata() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(Porta.K + key, args);
	}

	/**
	 * The first sheet.
	 *
	 * @param missing whether something on the record is in the way; {@code here} whether one stands before a door, {@code open} whether it is the hour
	 * @param done    how many have gone by, when a shift is under way; -1 otherwise
	 */
	static Pagina prima(Giurato g, Documenti d, long day, boolean missing, boolean here, boolean open, int done) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("testo", Porta.istituto()));
		if (done >= 0) {
			w.avviso(t("in_corso", done, Porta.n("persone")));
		} else if (d.ha(Documento.DECRETO_GUARDIA, day)) {
			w.dato(t("paga"), Component.literal(Money.format(Porta.paga(g.turni(), Porta.Esito.COSI))));
			if (g.ultimo() == day) {
				w.piccolo(t("fatto"));
			} else {
				if (here && open) {
					w.tasto(t("turno"), "giurata:turno");
				} else {
					w.tasto(t("portami"), "giurata:portami");
				}
				w.piccolo(t("quando"));
			}
		} else if (g.domanda() >= 0) {
			w.avviso(t("attesa", Math.max(1, g.domanda() + Porta.n("attesa") - day)));
		} else if (missing) {
			w.male(t("manca"));
		} else {
			w.tasto(t("chiedi"), "giurata:chiedi");
		}
		if (g.turni() > 0) {
			int most = 2 * Porta.n("persone") * g.turni();
			w.riga().dato(t("turni"), Component.literal(String.valueOf(g.turni()))).dato(t("cortesia"), Component.literal(100 * g.cortesia() / most + "%")).dato(t("controllo"), Component.literal(100 * g.controllo() / most + "%"))
					.dato(t("reclami"), Component.literal(String.valueOf(g.reclami())));
		}
		return w.piccolo(t("nota")).pagina("giurata");
	}

	/** Somebody at the door, and three things one may do. */
	static Pagina porta(Caso c, long seed) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("porta")).testo(Component.translatable(c.key()));
		int[] order = Porta.ordine(c, seed);
		for (int k = 0; k < order.length; k++) {
			w.tasto(Component.translatable(c.key() + "." + order[k]), "giurata:fai/" + order[k]);
		}
		return w.pagina("giurata");
	}

	/** What came of it. */
	static Pagina dopo(Caso c, int answer) {
		int[] v = c.voti()[answer];
		Pagina.Penna w = new Pagina.Penna().titolo(t("porta")).testo(Component.translatable(c.key() + "." + answer + ".dopo"));
		return w.dato(t("cortesia"), Component.literal("+" + v[0])).dato(t("controllo"), Component.literal("+" + v[1])).tasto(t("avanti"), "giurata:avanti").pagina("giurata");
	}

	static Pagina rapporto(int courtesy, int watch) {
		int most = 2 * Porta.n("persone");
		Pagina.Penna w = new Pagina.Penna().titolo(t("rapporto")).dato(t("cortesia"), Component.literal(courtesy + "/" + most)).dato(t("controllo"), Component.literal(watch + "/" + most)).testo(t("rapporto.testo"));
		for (int k = 0; k < 3; k++) {
			w.tasto(t("rapporto." + k), "giurata:scrivi/" + k);
		}
		return w.pagina("giurata");
	}
}
