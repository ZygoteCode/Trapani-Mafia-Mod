package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.provincia.vendita.Domanda.Genere;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** The sheets of who sells what they grow (phase 25 [IT-28, IT-29, IT-30, IT-53]): the stall at the market, the notebook, the stand at the gate, how much one counts in a town. Pure. */
public final class PaginaVendita {
	public static final String K = "trapani_mafia.vendita.";

	private PaginaVendita() {
	}

	public static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** The name of a thing. */
	static Component cosa(String item) {
		int k = item.indexOf(':');
		return Component.translatable("item." + item.substring(0, k) + "." + item.substring(k + 1));
	}

	/** One thing on a stall: how many are left, how many are gone, the price one asks now and the hundredths of the usual one, how much people want it at that price. */
	public record Riga(String item, int resta, int venduti, int propri, long prezzo, int pct, double voglia) {
	}

	private static Component voglia(double w) {
		return t("voglia." + (w >= 1.35 ? "molta" : w >= 0.95 ? "giusta" : w >= 0.65 ? "poca" : "quasi_niente"));
	}

	private static Component prezzo(long cents, int pct) {
		return pct == 100 ? Component.literal(Money.format(cents)) : t("prezzo_pct", Money.format(cents), (pct > 100 ? "+" : "−") + Math.abs(pct - 100));
	}

	/** The buttons of the price of a thing, those that still do something. */
	private static void tasti(Pagina.Penna w, String prefix, int k, int pct) {
		int step = Tabella.intero("vendita.passo");
		if (Domanda.passo(pct, false) < pct) {
			w.tasto(t("tasto.meno", step), prefix + "meno:" + k);
		}
		if (Domanda.passo(pct, true) > pct) {
			w.tasto(t("tasto.piu", step), prefix + "piu:" + k);
		}
	}

	/**
	 * The stall one has let for the morning.
	 *
	 * @param voice whether one can cry one's wares now
	 * @param kinds how many kinds of things there is room for: fewer where the Comune has asked to leave some to the others
	 */
	public static Pagina banco(String town, List<Riga> goods, long till, int sold, Registro book, boolean trader, boolean voice, int kinds, long invited) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("banco", Comuni.of(town).nome()));
		w.dato(t("incasso"), Component.literal(Money.format(till)));
		w.dato(t("venduti"), Component.literal(String.valueOf(sold)));
		if (goods.isEmpty()) {
			w.testo(t("banco_vuoto", kinds));
		}
		for (int k = 0; k < goods.size(); k++) {
			Riga r = goods.get(k);
			w.riga().testo(t("riga", r.resta, cosa(r.item)));
			w.dato(t("prezzo"), prezzo(r.prezzo, r.pct));
			w.piccolo(voglia(r.voglia));
			if (r.propri < r.resta) {
				w.piccolo(t("propri", r.propri, r.resta));
			}
			tasti(w, "banco_mio:", k, r.pct);
		}
		w.riga();
		if (voice && !goods.isEmpty()) {
			w.tasto(t("tasto.voce"), "banco_mio:voce");
		}
		tesserino(w, book, trader);
		if (invited >= 0) {
			w.avviso(t("invito", kinds, PaginaTerre.giorni(invited)));
		}
		w.piccolo(t("commissione", Tabella.intero("vendita.commissione")));
		if (!goods.isEmpty()) {
			w.tasto(t("tasto.riprendi"), "banco_mio:riprendi");
		}
		return w.pagina("banco_mio");
	}

	/** What the market police will say. */
	private static void tesserino(Pagina.Penna w, Registro book, boolean trader) {
		if (trader) {
			w.buono(t("tesserino.commercio"));
		} else if (book.prevale()) {
			w.buono(t("tesserino.produttore", book.quota()));
		} else {
			w.avviso(t("tesserino.niente", book.quota(), Tabella.intero("vendita.prevalenza")));
		}
	}

	public static Pagina quaderno(Registro r, boolean trader, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("quaderno")).piccolo(t("quaderno_come", Tabella.intero("vendita.prevalenza")));
		w.dato(t("anno_propri"), Component.literal(Money.format(r.propri)));
		w.dato(t("anno_altrui"), Component.literal(Money.format(r.altrui)));
		if (r.propri + r.altrui > 0) {
			w.disegno(barra(r.quota()));
		}
		tesserino(w, r, trader);
		if (r.fermo(day)) {
			w.male(t("fermo", PaginaTerre.giorni(r.fermo - day)));
		} else if (r.richiami > 0) {
			w.avviso(t(r.richiami == 1 ? "un_richiamo" : "due_richiami"));
		}
		if (r.scorsoPropri + r.scorsoAltrui > 0) {
			w.piccolo(t("anno_scorso", Money.format(r.scorsoPropri + r.scorsoAltrui), r.scorsoPropri * 100 / (r.scorsoPropri + r.scorsoAltrui)));
		}
		w.riga().titolo(t("miei"));
		if (r.miei.isEmpty()) {
			w.testo(t("miei_niente"));
		}
		r.miei.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(24).forEach(e -> w.dato(cosa(e.getKey()), Component.literal("× " + e.getValue())));
		return w.pagina("quaderno");
	}

	/** How much is of one's own, as a bar with the line of the law. */
	private static Disegno barra(int own) {
		int line = Tabella.intero("vendita.prevalenza");
		return new Disegno(26).pieno(0, 6, 180, 20, 0xD8CDB4).pieno(0, 6, Math.round(180 * own / 100f), 20, own >= line ? 0x5C8A4A : 0xC05A32).pieno(Math.round(180 * line / 100f), 2, Math.round(180 * line / 100f) + 1, 24, 0x2B2B2B).parola(5, 13, own + "%", own >= 15 ? 0xFFFFFF : 0x2B2B2B);
	}

	/** The stand at the gate, for whom it is of. */
	public static Pagina banchetto(Banchetto b, List<Riga> goods, int inBag, Component where, boolean near) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("banchetto", where));
		w.dato(t("cassetta"), Component.literal(Money.format(b.cassetta)));
		w.dato(t("presi"), Component.literal(String.valueOf(b.presi)));
		if (b.nonPagati > 0) {
			w.piccolo(t(b.nonPagati == 1 ? "non_pagato" : "non_pagati", b.nonPagati));
		}
		if (b.cassetta > 0 && near) {
			w.tasto(t("tasto.svuota"), "banchetto:svuota");
		}
		w.piccolo(t(b.noto < 25 ? "noto.poco" : b.noto < 70 ? "noto.un_po" : "noto.molto"));
		w.riga();
		if (b.cassette) {
			w.dato(t("cassette"), t("famiglie", b.famiglie));
			w.piccolo(t("cassette_come", Banchetto.IN_CASSETTA, Banchetto.GENERI, Money.format(Tabella.cents("vendita.cassetta"))));
			if (b.deluse > 0) {
				w.avviso(t("deluse", b.deluse));
			} else if (b.consegnate > 0) {
				w.buono(t("consegnate", b.consegnate));
			}
		} else {
			w.piccolo(t("cassette_cosa"));
		}
		w.tasto(t(b.cassette ? "tasto.cassette_no" : "tasto.cassette_si"), "banchetto:cassette");
		if (goods.isEmpty()) {
			w.testo(t("banchetto_vuoto"));
		}
		for (int k = 0; k < goods.size(); k++) {
			Riga r = goods.get(k);
			w.riga().testo(t("riga", r.resta, cosa(r.item)));
			w.dato(t("prezzo"), prezzo(r.prezzo, r.pct));
			w.piccolo(voglia(r.voglia));
			tasti(w, "banchetto:", k, r.pct);
			if (near) {
				w.tasto(t("tasto.togli"), "banchetto:togli:" + k);
			}
		}
		w.riga();
		if (!near) {
			w.piccolo(t("vieni"));
		} else if (inBag > 0) {
			w.tasto(t("tasto.metti", inBag), "banchetto:metti");
		} else {
			w.piccolo(t("solo_tuo"));
		}
		return w.pagina("banchetto");
	}

	/** The same stand, for who passes. */
	public static Pagina passante(Banchetto b, List<Riga> goods) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("banchetto_di", b.nome)).testo(t("onesta"));
		if (goods.isEmpty()) {
			w.piccolo(t("finito"));
		}
		for (int k = 0; k < goods.size(); k++) {
			w.riga().testo(t("riga", goods.get(k).resta, cosa(goods.get(k).item)));
			w.tasto(t("tasto.prendi", Money.format(goods.get(k).prezzo)), "banchetto:compra:" + k);
		}
		return w.pagina("banchetto");
	}

	/** Some generic drawings for a label: a sun, a boat, an olive branch, a gecko. */
	private static Disegno etichetta(int k, String who) {
		Disegno d = new Disegno(58).pieno(40, 2, 140, 56, 0xF4EAD0).cornice(40, 2, 139, 55, 0x7A5A32).cornice(43, 5, 136, 52, 0xB9983E);
		switch (k) {
			case 0 -> {
				d.poligono(0xE0A02E, 78, 24, 82, 14, 90, 10, 98, 14, 102, 24, 98, 32, 82, 32);
				for (int[] r : new int[][] {{90, 6, 90, 9}, {72, 14, 76, 17}, {104, 17, 108, 14}, {68, 26, 74, 26}, {106, 26, 112, 26}}) {
					d.linea(0xE0A02E, r);
				}
				d.pieno(66, 32, 114, 34, 0x3E7A9A);
			}
			case 1 -> d.poligono(0x8A4A2A, 68, 28, 112, 28, 104, 35, 76, 35).poligono(0xF9F6EC, 88, 9, 88, 26, 72, 26).poligono(0xC0432E, 91, 12, 91, 26, 104, 26).pieno(89, 8, 90, 28, 0x5A3B24).pieno(62, 35, 118, 37, 0x3E7A9A);
			case 2 -> {
				d.linea(0x6A5A2E, 68, 30, 90, 22, 112, 12);
				for (int j = 0; j < 5; j++) {
					d.poligono(0x5E7E34, 72 + j * 8, 28 - j * 4, 76 + j * 8, 21 - j * 4, 80 + j * 8, 25 - j * 4).pieno(75 + j * 8, 29 - j * 4, 78 + j * 8, 33 - j * 4, 0x38301E);
				}
			}
			default -> d.poligono(0x6A8A4A, 74, 24, 82, 19, 98, 19, 104, 22, 98, 26, 82, 28).linea(0x6A8A4A, 104, 22, 112, 27, 108, 33).linea(0x6A8A4A, 80, 19, 76, 13).linea(0x6A8A4A, 80, 28, 77, 34).linea(0x6A8A4A, 96, 19, 99, 12).linea(0x6A8A4A, 96, 26, 100, 33).pieno(77, 21, 79, 23, 0x1E1E1E);
		}
		return d.scritta(90, 45, who, 0x5A3B24);
	}

	/**
	 * The whole farm: what there is, the books, the label, the order from far away.
	 *
	 * @param has  farms, barrels, olive groves, mills, square metres
	 * @param tins how many tins of one's own oil one has in the bag, {@code jars} how many jars
	 */
	public static Pagina azienda(Registro r, String who, int[] has, int tins, int jars, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("azienda_di", who));
		w.piccolo(t("azienda_ha", has[0], PaginaTerre.numero(has[4]), has[1], has[3]));
		Estero e = r.estero;
		if (e != null && e.aperto(day)) {
			w.riga().titolo(t("estero", t("citta." + e.citta))).testo(t("estero_come", Tabella.intero("azienda.estero_piu"), PaginaTerre.giorni(Tabella.intero("azienda.estero_entro") - it.trapanimafia.core.CityCalendar.cycleDay(day) + 1)));
			if (e.botte) {
				w.tasto(t("tasto.parte_botte", Tabella.intero("azienda.estero_vino")), "azienda:parte:botte");
			}
			if (e.latte > 0) {
				w.dato(t("mancano_latte"), Component.literal(String.valueOf(e.latte)));
				if (tins > 0) {
					w.tasto(t("tasto.parte", Math.min(tins, e.latte)), "azienda:parte:latte");
				}
			}
			if (e.vasi > 0) {
				w.dato(t("mancano_vasi"), Component.literal(String.valueOf(e.vasi)));
				if (jars > 0) {
					w.tasto(t("tasto.parte", Math.min(jars, e.vasi)), "azienda:parte:vasi");
				}
			}
			if (e.pagato > 0) {
				w.dato(t("pagato"), Component.literal(Money.format(e.pagato)));
			}
		} else if (e != null && e.finito) {
			w.buono(t("estero_fatto", t("citta." + e.citta), Money.format(e.pagato)));
		}
		w.riga().titolo(t("conti"));
		boolean begun = !r.conto.entrate.isEmpty() || !r.conto.uscite.isEmpty();
		long most = Math.max(1, Math.max(Conto.somma(r.conto.entrate), Conto.somma(r.conto.uscite)));
		w.dato(t("entrate"), Component.literal(Money.format(Conto.somma(r.conto.entrate))), 0x5C8A4A).dato(t("uscite"), Component.literal(Money.format(Conto.somma(r.conto.uscite))), 0xB3402A);
		if (begun) {
			w.disegno(new Disegno(22).pieno(0, 2, Math.round(180f * Conto.somma(r.conto.entrate) / most), 10, 0x5C8A4A).pieno(0, 12, Math.round(180f * Conto.somma(r.conto.uscite) / most), 20, 0xB3402A));
		}
		for (String item : Conto.ENTRATE) {
			if (r.conto.entrate.getOrDefault(item, 0L) > 0) {
				w.dato(t("voce_in." + item), Component.literal("+" + Money.format(r.conto.entrate.get(item))));
			}
		}
		for (String item : Conto.USCITE) {
			if (r.conto.uscite.getOrDefault(item, 0L) > 0) {
				w.dato(t("voce_out." + item), Component.literal("−" + Money.format(r.conto.uscite.get(item))));
			}
		}
		long left = r.conto.risultato();
		if (!begun) {
			w.testo(t("conti_niente"));
		} else if (left >= 0) {
			w.buono(t("risultato_bene", Money.format(left)));
		} else {
			w.male(t("risultato_male", Money.format(-left)));
		}
		if (r.conto.scorsoEntrate + r.conto.scorsoUscite > 0) {
			w.piccolo(t("conti_scorso", Money.format(r.conto.scorsoEntrate), Money.format(r.conto.scorsoUscite)));
		}
		w.riga().titolo(t("etichetta"));
		if (r.etichetta >= 0) {
			w.disegno(etichetta(r.etichetta, who));
		}
		w.piccolo(t(r.etichetta < 0 ? "etichetta_come" : "etichetta_c_e", Tabella.intero("azienda.etichetta_piu"), Money.format(Tabella.cents("azienda.etichetta"))));
		for (int k = 0; k < 4; k++) {
			if (k != r.etichetta) {
				w.tasto(t("tasto.etichetta." + k), "azienda:etichetta:" + k);
			}
		}
		return w.pagina("azienda");
	}

	private static final int[] TINTE = {0x6E9A3E, 0xE08A2E, 0xA9793F, 0x8A2E4A, 0x3E7A9A, 0xC46A9A, 0x7A7A7A};

	/** How much one counts in the markets: the towns where one sells, then one of them kind by kind. */
	public static Pagina quote(MercatoLocale m, String who, String town, long day) {
		Pagina.Penna w = new Pagina.Penna();
		if (town.isEmpty() || !Comuni.IDS.contains(town)) {
			w.titolo(t("quote")).piccolo(t("quote_come"));
			List<String> towns = new ArrayList<>(m.quote.entrySet().stream().filter(e -> e.getValue().chi.containsKey(who)).map(e -> e.getKey().substring(0, e.getKey().indexOf('/'))).distinct().toList());
			if (towns.isEmpty()) {
				w.testo(t("quote_niente"));
			}
			for (String one : towns) {
				Genere best = java.util.Arrays.stream(Genere.values()).max(Comparator.comparingDouble(g -> m.quota(one, g, who))).orElseThrow();
				w.tasto(t("quota_paese", Comuni.of(one).nome(), t("genere." + best.id()), Math.round(m.quota(one, best, who) * 100)), "quote:paese:" + one);
			}
			return w.pagina("quote");
		}
		w.titolo(t("quote_di", Comuni.of(town).nome()));
		Disegno d = new Disegno(16 * Genere.values().length + 4);
		int y = 2, line = Tabella.intero("mercato_locale.soglia");
		for (Genere g : Genere.values()) {
			int mine = (int) Math.round(m.quota(town, g, who) * 180), all = (int) Math.round(m.quota(town, g) * 180);
			d.pieno(0, y, 180, y + 12, 0xE4DAC3);
			if (all > mine) {
				d.pieno(0, y, all, y + 12, 0xBFB49A);
			}
			if (mine > 0) {
				d.pieno(0, y, Math.max(1, mine), y + 12, TINTE[g.ordinal()]);
			}
			y += 16;
		}
		d.pieno(180 * line / 100, 0, 180 * line / 100 + 1, y, 0xB3271E);
		w.disegno(d);
		for (Genere g : Genere.values()) {
			w.dato(t("genere." + g.id()), Component.literal(Math.round(m.quota(town, g, who) * 100) + "%"), TINTE[g.ordinal()]);
			double shops = m.negozi(town, g);
			if (Math.abs(shops - 1) >= 0.02) {
				w.piccolo(t(shops < 1 ? "negozi_giu" : "negozi_su", Math.round(Math.abs(shops - 1) * 100)));
			}
		}
		w.piccolo(t("quote_linea", line));
		long until = m.invito(town, day);
		if (until > day) {
			w.avviso(t("invito_paese", PaginaTerre.giorni(until - day)));
		}
		return w.pagina("quote/paese");
	}

	/** How much people want a thing on a day at a price. */
	public static double voglia(String item, int pct, long day) {
		Genere g = Domanda.di(item);
		return Domanda.voglia(g, Tempo.mese(day), Tempo.di(day).pioggia(), it.trapanimafia.core.CityCalendar.holiday(day)) * Domanda.prezzo(g, pct);
	}
}
