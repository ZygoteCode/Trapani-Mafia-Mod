package it.trapanimafia.provincia.ritrovata;

import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The public books of «Terra Ritrovata», year by year (phase 25 [IT-51]). Pure. */
final class PaginaRitrovata {
	static final String K = "trapani_mafia.ritrovata.";

	private PaginaRitrovata() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina di(Ritrovata r, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("che"));
		w.dato(t("ettari"), Component.literal(String.valueOf(r.ettari))).dato(t("turni"), t("turni_su", r.turni, Tabella.intero("ritrovata.bando")));
		if (r.ettari < Tabella.intero("ritrovata.massimo")) {
			w.piccolo(t(r.turni >= Tabella.intero("ritrovata.bando") ? "bando_si" : "bando_come", Tabella.intero("ritrovata.bando"), Tabella.intero("ritrovata.bando_ettari")));
		}
		if (r.daRipiantare(day)) {
			w.male(t("bruciato")).testo(t("ripiantiamo"));
		} else if (r.ripiantato && day - r.fuoco < 28) {
			w.buono(t("ripiantato"));
		}
		w.piccolo(t("paga", Money.format(Tabella.cents("ritrovata.paga"))));
		for (Ritrovata.Anno a : r.anni) {
			w.riga().titolo(t("anno", a.anno + 1));
			w.dato(t("entrate"), Component.literal(Money.format(a.entrate)), 0x5C8A4A).dato(t("paghe"), Component.literal(Money.format(a.paghe)), 0x3E6A8A).dato(t("terra"), Component.literal(Money.format(a.terra)), 0xC07A2A);
			int pay = a.entrate == 0 ? 0 : (int) Math.round(180.0 * a.paghe / a.entrate);
			w.disegno(new Disegno(14).pieno(0, 2, 180, 12, 0xC07A2A).pieno(0, 2, pay, 12, 0x3E6A8A));
			if (a.fuoco) {
				w.piccolo(t(a.ripiantato ? "anno_fuoco_si" : "anno_fuoco_no"));
			}
			if (a.bando) {
				w.buono(t("anno_bando", Tabella.intero("ritrovata.bando_ettari")));
			}
		}
		if (r.anni.isEmpty()) {
			w.riga().piccolo(t("primo_anno"));
		}
		return w.pagina("ritrovata");
	}
}
