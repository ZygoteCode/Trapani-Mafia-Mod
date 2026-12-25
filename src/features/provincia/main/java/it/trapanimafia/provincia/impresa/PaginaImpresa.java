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
		if (i.richiesta >= 0) {
			w.male(t(i.danno > 0 ? "danno" : "richiesta"));
			w.piccolo(t("nessuno_paga"));
			w.tasto(t("tasto.denuncia"), "impresa:denuncia");
		} else if (day < i.protetta) {
			w.buono(t("protetta"));
		}
		w.tasto(t("tasto.versa", Money.format(VERSA)), "impresa:versa");
		if (i.prelevabile() >= 1_000) {
			w.tasto(t("tasto.preleva", Money.format(i.prelevabile())), "impresa:preleva");
		}
		laboratorio(w, i, bag);
		libri(w, i, day);
		comune(w, i, day);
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
		if (i.forma() != Forma.INDIVIDUALE) {
			w.tasto(t("tasto.soci", i.societa.altri.size() + 1), "impresa:soci");
		}
		w.tasto(t("tasto.chiudi"), "impresa:chiudi");
		return w.pagina("impresa");
	}

	/** What one puts in the till at a time. */
	static final long VERSA = 50_000;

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
		Settore s = i.settore();
		if (!i.laboratorio) {
			w.testo(t("laboratorio_come"));
			for (Settore one : Settore.del(i.comune)) {
				w.testo(t("settore." + one.id()));
				w.piccolo(t("settore_spiega." + one.id()));
				w.tasto(t("tasto.laboratorio", Money.format(one.apertura()), Money.format(one.affitto())), "impresa:laboratorio:" + one.id());
			}
			return;
		}
		w.piccolo(t("settore." + s.id()));
		w.dato(t("materia." + s.id()), Component.literal(i.ortaggi + " / " + s.magazzino()));
		w.dato(t("pezzi." + s.id()), Component.literal(String.valueOf(i.barattoli)));
		w.dato(t("pulizia"), Component.literal(i.pulizia + "%"));
		w.dato(t("fama"), Component.literal(i.fama + "%"));
		if (i.pulizia < 70) {
			w.avviso(t("sporco"));
			w.tasto(t("tasto.pulisci", Money.format(Forma.cents("pulizia"))), "impresa:pulisci");
		}
		if (s.scarto() > 0) {
			w.piccolo(t("deperisce"));
		}
		if ((s == Settore.CONSERVE || s == Settore.PESCE) && bag > 0 && i.ortaggi < s.magazzino()) {
			w.tasto(t(s == Settore.PESCE ? "tasto.porta_asta" : "tasto.porta", Math.min(bag, s.magazzino() - i.ortaggi)), "impresa:porta");
		}
		if (i.pregio > 0) {
			w.piccolo(t("pregio", Money.format(i.pregio)));
		}
		if (i.ortaggi + s.lotto() <= s.magazzino()) {
			w.tasto(t("tasto.compra", s.lotto(), Money.format(s.lotto() * s.materia())), "impresa:compra");
		}
		w.dato(t("dipendenti"), Component.literal(i.dipendenti + " / " + i.posti(Addetto.OPERAIO)));
		w.piccolo(t("dipendenti_come", s.aPersona(), Money.format(Forma.cents("giornata"))));
		long asks = i.addetti.stream().filter(a -> a.vuole >= 0).count();
		if (asks > 0) {
			w.avviso(t(asks == 1 ? "uno_chiede" : "alcuni_chiedono", asks));
		}
		w.tasto(t("tasto.gente", i.addetti.size()), "impresa:gente");
		w.tasto(t(i.ufficio == null ? "tasto.cerca_ufficio" : "tasto.vedi_ufficio"), "impresa:ufficio");
		if (i.ufficio != null || i.inMano(i.giorno) > 0) {
			w.tasto(t("tasto.clienti", i.inMano(i.giorno)), "impresa:clienti");
		}
	}

	/** What the Comune is looking for: only for who is in the white list. */
	private static void comune(Pagina.Penna w, Impresa i, long day) {
		w.riga();
		w.titolo(t("gare", Comuni.of(i.comune).nome()));
		if (i.proposta >= 0) {
			w.male(t("cartello", i.cartello));
			w.piccolo(t("cartello_nota"));
			w.tasto(t("tasto.riferisce"), "impresa:riferisce");
			w.tasto(t("tasto.patto"), "impresa:patto");
		}
		if (i.subappalto >= 0 && i.gara == null) {
			w.avviso(t("subappalto", i.vincitrice, t("gara." + i.subOggetto), Impresa.SUBAPPALTO, Money.format(i.subCents)));
			w.tasto(t("tasto.subappalto"), "impresa:subappalto");
		}
		if (!i.vincitrice.isEmpty()) {
			w.piccolo(t("ultima_gara", i.vincitrice, i.vincitriceRibasso));
		}
		if (i.tutoraggio >= 0) {
			w.avviso(t("tutoraggio", giorni(Math.max(0, i.tutoraggio - day))));
		}
		if (!Ditte.tutte().isEmpty()) {
			w.tasto(t("tasto.ditte"), "impresa:ditte");
		}
		if (i.gara != null) {
			Component what = t("gara." + i.gara.oggetto);
			w.testo(i.gara.vinta && i.gara.verifica >= 0 ? t("gara_verifica", what) : i.gara.vinta ? t("gara_lavora", what, giorni(i.gara.restano), Money.format(i.gara.alGiorno())) : t("gara_buste", what, i.gara.ribasso()));
			if (i.gara.vinta && i.dipendenti < Gara.SERVONO) {
				w.male(t("gara_mani", Gara.SERVONO));
			}
			return;
		}
		Gara g = Gara.aperta(i.comune, day);
		if (g == null) {
			w.testo(t("gara_niente"));
			return;
		}
		w.testo(t("gara_c_e", t("gara." + g.oggetto), Money.format(g.base), Gara.SERVONO, giorni((long) Forma.numero("gara_giorni"))));
		if (!i.lista) {
			w.avviso(t("gara_lista"));
			return;
		}
		if (i.gareTurno == Math.floorDiv(day, (long) Gara.OGNI)) {
			w.testo(t("gara_fatta"));
			return;
		}
		if (i.dipendenti < Gara.SERVONO) {
			w.avviso(t("gara_servono", Gara.SERVONO));
			return;
		}
		for (int off : new int[] {5, 12, 20, 30}) {
			w.tasto(t("tasto.gara", off, Money.format(g.offre(off, day).offerta)), "impresa:gara:" + off);
		}
	}

	/** The others: who usually puts in an envelope in a town, trade by trade. Pure. */
	static Pagina ditte(java.util.List<Ditte.Ditta> all, String town, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("ditte", Comuni.of(town).nome())).piccolo(t("ditte_nota"));
		long turn = Math.floorDiv(day, (long) Gara.OGNI);
		for (String trade : Gara.OGGETTI) {
			w.riga().testo(t("gara." + trade));
			for (Ditte.Offerta o : Ditte.offerte(all, town, trade, turn)) {
				Ditte.Ditta d = o.ditta();
				w.dato(Component.literal(d.nome), t(d.mani == 1 ? "una_persona" : "persone", d.mani));
				w.piccolo(d.ombra ? t("ditta_ombra") : t("ditta_di", d.titolare, Comuni.of(d.comune).nome(), t("ditta." + Ditte.come(d))));
			}
		}
		java.util.List<String> stopped = all.stream().filter(d -> d.fermata >= 0).map(d -> d.nome).toList();
		if (!stopped.isEmpty()) {
			w.riga().male(t("ditte_ferme", String.join(", ", stopped)));
		}
		return w.riga().tasto(t("tasto.torna"), "ditte:torna").pagina("ditte");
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
