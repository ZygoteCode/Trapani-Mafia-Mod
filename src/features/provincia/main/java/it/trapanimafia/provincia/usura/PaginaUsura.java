package it.trapanimafia.provincia.usura;

import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheet of a debt without papers, and of the loan of the Fund (phase 25 [IT-49]). Pure. */
public final class PaginaUsura {
	static final String K = "trapani_mafia.usura.";

	private PaginaUsura() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina di(Debito d, long day) {
		Pagina.Penna w = new Pagina.Penna();
		if (d.aperto()) {
			w.titolo(t("titolo")).testo(t("come", Money.format(d.preso)));
			w.dato(t("preso"), Component.literal(Money.format(d.preso)), 0x5C8A4A).dato(t("dato"), Component.literal(Money.format(d.dato)), 0xC07A2A).dato(t("chiede"), Component.literal(Money.format(d.debito)), 0xB3402A);
			long most = Math.max(d.preso, Math.max(d.dato, d.debito));
			w.disegno(new Disegno(34).pieno(0, 2, Math.round(180f * d.preso / most), 10, 0x5C8A4A).pieno(0, 13, Math.round(180f * d.dato / most), 21, 0xC07A2A).pieno(0, 24, Math.round(180f * d.debito / most), 32, 0xB3402A));
			w.male(t("tasso", Debito.tassoAnnuo(), Tabella.intero("usura.soglia_annua")));
			w.testo(t("uscita", Tabella.intero("usura.mutuo_anni")));
			w.tasto(t("tasto.denuncia"), "usura:denuncia");
			return w.riga().piccolo(t("paga_come")).tasto(t("tasto.paga", Money.format(PAGA)), "usura:paga").pagina("usura");
		}
		w.titolo(t("mutuo"));
		if (d.mutuo > 0) {
			w.testo(t("mutuo_come")).dato(t("mutuo_resta"), Component.literal(Money.format(d.mutuo))).dato(t("mutuo_rata"), Component.literal(Money.format(d.rata)));
			long begins = d.mutuoDal + it.trapanimafia.core.CityCalendar.CYCLE - day;
			w.piccolo(begins > 0 ? t("mutuo_dopo", PaginaTerre.giorni(begins)) : t("mutuo_ora"));
			w.disegno(new Disegno(14).pieno(0, 3, 180, 11, 0xD8CDB4).pieno(0, 3, Math.round(180f * (d.mutuoTutto - d.mutuo) / Math.max(1, d.mutuoTutto)), 11, 0x5C8A4A));
		} else {
			w.testo(t("niente"));
		}
		return w.pagina("usura");
	}

	/** What one gives him at a time. */
	static final long PAGA = 10_000;
}
