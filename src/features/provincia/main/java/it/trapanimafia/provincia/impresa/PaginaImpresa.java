package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The page of the enterprise (phase 25 [IT-34 to IT-41]): the shapes one can choose, the papers, the till and the workshop, the taxes, the bank, the end. Pure. */
public final class PaginaImpresa {
	static final String K = "trapani_mafia.impresa.";

	private PaginaImpresa() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component euro(long cents) {
		return Component.literal(Money.format(cents));
	}

	private static Component giorni(long n) {
		return n == 1 ? t("giorno") : t("giorni", n);
	}

	/** @param bag how many vegetables who reads has with them; {@code occasional} what they have sold this year without an enterprise */
	static Pagina di(Impresa i, long occasional, int bag, long day) {
		Pagina.Penna w = new Pagina.Penna();
		if (i == null || i.cessata >= 0 && day >= i.cessata + Impresa.RIPARTE) {
			w.titolo(t("titolo_nuova"));
			w.testo(t("a_che_serve", Money.format(Forma.cents("vendite_occasionali"))));
			if (occasional > 0) {
				w.dato(t("occasionali"), euro(occasional));
			}
			for (Forma f : Forma.values()) {
				w.riga();
				w.testo(t("forma." + f.id()));
				w.piccolo(t("spiega." + f.id()));
				w.tasto(t("tasto.apri", Money.format(f.capitale() + f.apertura())), "impresa:apri:" + f.id());
			}
			return w.pagina("impresa");
		}
		w.titolo(t("titolo", i.nome));
		w.piccolo(t("sotto", t("forma." + i.forma), Comuni.of(i.comune).nome()));
		if (i.cessata >= 0) {
			w.testo(t("cessata", giorni(i.cessata + Impresa.RIPARTE - day)));
			w.piccolo(t("cessata_nota"));
			return w.pagina("impresa");
		}
		if (i.aperta < 0) {
			pratica(w, i);
			return w.pagina("impresa");
		}
		w.dato(t("cassa"), euro(i.cassa));
		if (i.debito() > 0) {
			w.male(t("rosso", Money.format(i.debito()), giorni(Math.max(1, Impresa.FINE - i.rosso))));
			if (i.sospesa()) {
				w.male(t("ferma"));
			}
		}
		w.tasto(t("tasto.versa", Money.format(VERSA)), "impresa:versa");
		if (i.prelevabile() >= 1_000) {
			w.tasto(t("tasto.preleva", Money.format(i.prelevabile())), "impresa:preleva");
		}
		laboratorio(w, i, bag);
		libri(w, i, day);
		w.riga();
		w.titolo(t("banca"));
		if (i.prestito > 0) {
			w.dato(t("prestito"), euro(i.prestito));
			w.piccolo(t("rata", Money.format(i.rata)));
		} else if (i.fido() > 0) {
			w.testo(t("fido", (int) Forma.numero("prestito_interesse_percento"), giorni((long) Forma.numero("prestito_giorni"))));
			w.tasto(t("tasto.prestito", Money.format(i.fido())), "impresa:prestito");
		} else {
			w.testo(t("niente_fido"));
		}
		w.riga();
		w.tasto(t("tasto.chiudi"), "impresa:chiudi");
		return w.pagina("impresa");
	}

	/** What one puts in the till at a time. */
	static final long VERSA = 50_000;
	/** How many vegetables are bought from the farmers at a time. */
	static final int COMPRA = 300;

	private static void pratica(Pagina.Penna w, Impresa i) {
		w.testo(t("pratica"));
		for (int k = 0; k < Impresa.PASSI.length; k++) {
			Component step = t("passo." + Impresa.PASSI[k]);
			if (k < i.passi) {
				w.buono(t("fatto", step));
			} else if (k == i.passi && i.inCorso >= 0) {
				w.avviso(t("in_corso", step));
			} else {
				w.testo(step);
			}
		}
		if (i.inCorso < 0) {
			w.tasto(t("tasto.presenta", t("passo." + Impresa.PASSI[i.passi])), "impresa:presenta");
		}
	}

	private static void laboratorio(Pagina.Penna w, Impresa i, int bag) {
		w.riga();
		w.titolo(t("laboratorio"));
		if (!i.laboratorio) {
			w.testo(t("laboratorio_come", Money.format(Forma.cents("laboratorio_al_giorno"))));
			w.tasto(t("tasto.laboratorio", Money.format(Forma.cents("laboratorio_apertura"))), "impresa:laboratorio");
			return;
		}
		w.dato(t("ortaggi"), Component.literal(i.ortaggi + " / " + Impresa.MAGAZZINO));
		w.dato(t("barattoli"), Component.literal(String.valueOf(i.barattoli)));
		w.dato(t("pulizia"), Component.literal(i.pulizia + "%"));
		w.dato(t("fama"), Component.literal(i.fama + "%"));
		if (i.pulizia < 70) {
			w.avviso(t("sporco"));
			w.tasto(t("tasto.pulisci", Money.format(Forma.cents("pulizia"))), "impresa:pulisci");
		}
		if (bag > 0 && i.ortaggi < Impresa.MAGAZZINO) {
			w.tasto(t("tasto.porta", Math.min(bag, Impresa.MAGAZZINO - i.ortaggi)), "impresa:porta");
		}
		if (i.ortaggi + COMPRA <= Impresa.MAGAZZINO) {
			w.tasto(t("tasto.compra", COMPRA, Money.format(COMPRA * Forma.cents("ortaggio"))), "impresa:compra");
		}
		w.dato(t("dipendenti"), Component.literal(i.dipendenti + " / " + Impresa.DIPENDENTI));
		w.piccolo(t("dipendenti_come", (int) Forma.numero("ortaggi_a_persona"), Money.format(Forma.cents("giornata"))));
		if (i.dipendenti < Impresa.DIPENDENTI) {
			w.tasto(t("tasto.assumi"), "impresa:assumi");
		}
		if (i.dipendenti > 0) {
			w.tasto(t("tasto.preavviso"), "impresa:preavviso");
		}
	}

	private static void libri(Pagina.Penna w, Impresa i, long day) {
		w.riga();
		w.titolo(t("libri"));
		w.dato(t("ricavi"), euro(i.ricavi));
		w.dato(t("costi"), euro(i.costi));
		w.piccolo(i.ordinario || i.forma() != Forma.INDIVIDUALE ? t("regime.ordinario") : t("regime.forfettario", (int) Forma.numero(i.anni(day) < Forma.numero("forfettario_anni_nuove") ? "forfettario_percento_nuove" : "forfettario_percento")));
		w.dato(t("fine_anno"), giorni(Math.max(1, i.annoDal + Impresa.ANNO - day)));
		for (Impresa.Scadenza s : i.scadenze) {
			w.avviso(t("scadenza." + s.cosa, Money.format(s.importo), giorni(Math.max(1, s.giorno - day))));
		}
		w.testo(t(i.studio ? "studio_si" : "studio_no", Money.format(Forma.cents("studio_al_giorno"))));
		w.tasto(t(i.studio ? "tasto.studio_no" : "tasto.studio_si"), "impresa:studio");
	}
}
