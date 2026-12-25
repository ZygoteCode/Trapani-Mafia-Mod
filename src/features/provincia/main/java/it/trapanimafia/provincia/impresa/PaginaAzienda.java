package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheets of an enterprise that has grown (phase 25 [IT-37, IT-38, IT-39]): who works there and who would like to, the orders and the invoices one by one, the office. Pure. */
final class PaginaAzienda {
	private PaginaAzienda() {
	}

	private static Component t(String key, Object... args) {
		return PaginaImpresa.t(key, args);
	}

	private static Component giorni(long n) {
		return n == 1 ? t("giorno") : t("giorni", n);
	}

	private static Component nome(Addetto a) {
		return a.nome.isEmpty() ? t("senza_nome") : Component.literal(a.nome);
	}

	/** What has happened to somebody who works there, to an order, to an invoice, in words. */
	static Component racconto(String[] w) {
		return switch (w[0]) {
			case "commessa", "commessa_mancata" -> t("sms." + w[0], t("cliente." + w[1], Comuni.of(w[2]).nome()));
			case "fattura_pagata", "fattura_persa", "fattura_scaduta" -> t("sms." + w[0], w[1], Money.format(Long.parseLong(w[2])));
			case "gente_malato", "gente_ferie" -> t("sms." + w[0], w[1], w[2].equals("1") ? t("giorno") : t("giorni", w[2]));
			default -> t("sms." + w[0], w.length > 1 ? w[1] : "");
		};
	}

	// ------------------------------------------------------------------ the people

	static Pagina gente(Impresa i, List<Addetto> asking, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("gente")).dato(t("paghe"), Component.literal(Money.format(i.paga())));
		if (i.addetti.isEmpty()) {
			w.testo(t("gente_niente"));
		}
		for (int k = 0; k < i.addetti.size(); k++) {
			Addetto a = i.addetti.get(k);
			w.riga().dato(nome(a), t("ruolo." + a.ruolo));
			w.piccolo(t("e_fatto", t("indole." + a.indole), a.scade < 0 ? t("tempo." + a.tempo) : t("fino_a", t("tempo." + a.tempo), giorni(Math.max(1, a.scade - day)))));
			if (day <= a.malatoA) {
				w.avviso(t("sta_male", giorni(a.malatoA - day + 1)));
			} else if (!a.presente(day)) {
				w.piccolo(t("in_ferie", giorni(Math.max(1, a.viaA - day))));
			}
			w.piccolo(t(a.umore >= 66 ? "umore.bene" : a.umore >= 42 ? "umore.cosi" : "umore.male"));
			if (a.vuole >= 0) {
				w.avviso(t("vuole_ferie", giorni(a.spettano()), giorni(Math.max(1, a.vuole - day))));
				w.tasto(t("tasto.ferie_si"), "impresa_gente:ferie:" + k).tasto(t("tasto.ferie_no"), "impresa_gente:rimanda:" + k);
			}
			if (a.scade >= 0 && a.scade - day <= 6) {
				w.tasto(t("tasto.rinnova"), "impresa_gente:rinnova:" + k);
			}
			if (a.umore < 66 && a.aumenti < 3) {
				w.tasto(t("tasto.aumento", (int) Forma.numero("aumento_percento")), "impresa_gente:aumento:" + k);
			}
			w.tasto(t("tasto.congeda", Money.format(i.preavviso(a, day))), "impresa_gente:congeda:" + k);
		}
		w.riga().titolo(t("candidati"));
		w.piccolo(t("candidati_come"));
		if (asking.isEmpty()) {
			w.testo(t("candidati_niente"));
		}
		for (int k = 0; k < asking.size(); k++) {
			Addetto a = asking.get(k);
			w.testo(t("candidato", a.nome, a.eta, t("ruolo." + a.ruolo)));
			w.piccolo(t("e_fatto", t("indole." + a.indole), t("tempo." + a.tempo)));
			if (i.quanti(a.ruolo) < i.posti(a.ruolo)) {
				w.tasto(t("tasto.assume", Money.format(a.paga())), "impresa_gente:assume:" + k);
			} else {
				w.piccolo(t("posto_manca." + a.ruolo));
			}
		}
		return w.riga().tasto(t("tasto.torna"), "impresa_gente:torna").pagina("impresa_gente");
	}

	// ------------------------------------------------------------------ the clients

	private static Component cliente(String client, String town) {
		return t("cliente." + client, Comuni.of(town).nome());
	}

	static Pagina clienti(Impresa i, long day) {
		int clerks = i.ufficio == null ? 0 : i.presenti(Addetto.UFFICIO, day);
		Pagina.Penna w = new Pagina.Penna().titolo(t("clienti"));
		if (i.ufficio == null) {
			w.testo(t("clienti_ufficio"));
		} else {
			w.dato(t("in_mano"), Component.literal(i.inMano(day) + " / " + Ufficio.clienti(clerks)));
			w.piccolo(t(clerks > 0 ? "clienti_da_soli" : "clienti_da_te"));
		}
		w.riga().titolo(t("commesse"));
		if (i.commesse.isEmpty()) {
			w.testo(t("commesse_niente"));
		}
		for (int k = 0; k < i.commesse.size(); k++) {
			Commessa c = i.commesse.get(k);
			w.testo(cliente(c.cliente, c.comune));
			w.dato(t("ordina", c.pezzi, t("pezzi." + i.settore)), Component.literal(Money.format(c.cents)));
			w.piccolo(t("entro", giorni(Math.max(1, c.entro - day + 1))));
			if (!c.accettata) {
				w.tasto(t("tasto.accetta"), "impresa_clienti:accetta:" + k).tasto(t("tasto.rifiuta"), "impresa_clienti:rifiuta:" + k);
			} else if (i.barattoli >= c.pezzi) {
				w.tasto(t("tasto.spedisce"), "impresa_clienti:spedisce:" + k);
			} else {
				w.piccolo(t("mancano", c.pezzi - i.barattoli));
			}
		}
		w.riga().titolo(t("fatture"));
		w.dato(t("crediti"), Component.literal(Money.format(i.crediti())));
		if (i.fatture.isEmpty()) {
			w.testo(t("fatture_niente"));
		}
		for (int k = 0; k < i.fatture.size(); k++) {
			Fattura f = i.fatture.get(k);
			w.dato(t("fattura", f.numero), Component.literal(Money.format(f.dovuto(day))));
			w.piccolo(cliente(f.cliente, f.comune));
			if (f.legale >= 0) {
				w.avviso(t("dal_legale"));
			} else if (!f.scaduta(day)) {
				w.piccolo(t("scade_tra", giorni(Math.max(1, f.scade - day))));
			} else {
				w.male(t("scaduta_da", giorni(day - f.scade)));
				w.tasto(f.solleciti < 2 ? t("tasto.sollecita." + f.solleciti) : t("tasto.legale", Money.format(Forma.cents("fattura_legale"))), "impresa_clienti:sollecita:" + k);
			}
		}
		return w.riga().tasto(t("tasto.torna"), "impresa_clienti:torna").pagina("impresa_clienti");
	}

	// ------------------------------------------------------------------ the office

	/** An address that is free: the street, the metres, the rent of a day. */
	record Libero(String via, int metri, long canone, long deposito) {
	}

	static Pagina ufficio(Impresa i, List<Libero> free, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("ufficio"));
		Ufficio u = i.ufficio;
		if (u == null) {
			w.testo(t("ufficio_come", Comuni.of(i.comune).nome()));
			if (free.isEmpty()) {
				w.avviso(t("ufficio_niente"));
			}
			for (int k = 0; k < free.size(); k++) {
				Libero o = free.get(k);
				w.riga().testo(Component.literal(o.via)).dato(t("metri"), Component.literal(o.metri + " m²")).dato(t("canone"), t("al_giorno", Money.format(o.canone)));
				w.tasto(t("tasto.ufficio", Money.format(o.deposito + Forma.cents("scrivania"))), "impresa_ufficio:prende:" + k);
			}
			return w.riga().tasto(t("tasto.torna"), "impresa_ufficio:torna").pagina("impresa_ufficio");
		}
		w.testo(Component.literal(u.via)).dato(t("metri"), Component.literal(u.metri + " m²")).dato(t("canone"), t("al_giorno", Money.format(u.canone)));
		w.dato(t("scrivanie"), Component.literal(u.scrivanie + " / " + u.posto()));
		w.piccolo(t("scrivanie_come", Ufficio.clienti(i.quanti(Addetto.UFFICIO))));
		if (u.disdetta >= 0) {
			w.avviso(t("te_ne_vai", giorni(Math.max(1, u.disdetta - day)), Money.format(u.deposito)));
		} else {
			if (u.scrivanie < u.posto()) {
				w.tasto(t("tasto.scrivania", Money.format(Forma.cents("scrivania"))), "impresa_ufficio:scrivania");
			}
			w.piccolo(t("disdetta_come", giorni(it.trapanimafia.realestate.bottega.Contratto.SEI_MESI))).tasto(t("tasto.disdetta"), "impresa_ufficio:disdetta");
		}
		return w.tasto(t("tasto.portami"), "impresa_ufficio:portami").riga().tasto(t("tasto.torna"), "impresa_ufficio:torna").pagina("impresa_ufficio");
	}
}
