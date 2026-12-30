package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * An enterprise (phase 25 [IT-27, IT-34 to IT-41]): its papers, its till, its books, the taxes with their two dates, who works there one by one, the workshop where the preserves are made as the rules want,
 * the office with its clients and its invoices, the loan, and what happens when it does not hold. It has its own till, so it lives a day at a time also when nobody is there. Saved as its fields; money in cents. Pure.
 */
public final class Impresa {
	/** The papers, in order; a day each. */
	public static final String[] PASSI = {"firma", "comunica", "scia", "previdenza"};
	public static final int ANNO = CityCalendar.CYCLE, DIPENDENTI = 3;
	/** After how many days in the red there is the warning, the stop, the end; how long before one can begin again. */
	public static final int DIFFIDA = 3, SOSPESA = 8, FINE = 15, RIPARTE = 7;

	/** Something to pay by a day. */
	public static final class Scadenza {
		public String cosa = "";
		public long importo, giorno;

		static Scadenza di(String what, long cents, long day) {
			Scadenza s = new Scadenza();
			s.cosa = what;
			s.importo = cents;
			s.giorno = day;
			return s;
		}
	}

	public String chi = "", nome = "", forma = "", comune = "", settore = "conserve";
	/** How many papers are done; the day the next was handed in, or -1; since when it is open, or -1. */
	public int passi;
	public long inCorso = -1, aperta = -1, giorno, annoDal;
	public boolean ordinario, studio;
	public long cassa, ricavi, costi, scorso;
	public List<Scadenza> scadenze = new ArrayList<>();
	/** What it could not pay: wages, taxes, the bank, everything else. In this order they are paid when it ends. */
	public long[] debiti = new long[4];
	public int rosso;
	/** The workshop: what is to be worked in store, what is ready on the shelf, how clean it is, how well known what it makes is; how many times an inspector has found it dirty. */
	public boolean laboratorio;
	public int ortaggi, barattoli, pulizia = 100, fama = 30, richiami, dipendenti;
	/** How much more than the usual is worth what is in the workshop, raw and ready, because it was bought at the auction of dawn (phase 25 [IT-44]). */
	public long pregio;
	public long prestito, rata;
	/** The tender it has an offer in, or is working on; null for none. */
	public Gara gara;
	/** The last tender one has lost: who has it, how much under the price. */
	public String vincitrice = "";
	public int vincitriceRibasso;
	/** Three days of work offered by who has won and has too few hands: since when, what, how much a day. */
	public long subappalto = -1, subCents;
	public String subOggetto = "";
	/** A rival who proposes to win a turn each: since when and who; the fortnight the others stay out because of it, or because they have been stopped; the day it comes out, or -1. */
	public long proposta = -1, soli = -1, scoperto = -1;
	public String cartello = "";
	/** The turn of the last tender one has put an offer in: one envelope each [NC3-314]. */
	public long gareTurno = -1;
	/** Somebody has asked for money, since a day, or -1; until when it has the town and the police beside it, for having reported it; what it has lost, that the Fund gives back. */
	public long richiesta = -1, protetta = -1, danno;
	/** Until when the firm is helped and watched by the Prefecture (the «prevenzione collaborativa»); -1 when it is not. */
	public long tutoraggio = -1;
	/** Entered in the white list of the Prefecture: nobody tries there. */
	public boolean lista;
	/** When it was closed, or -1. */
	public long cessata = -1;
	/** Who works there, one by one; those of the workshop are as many as {@code dipendenti}, whoever counts them. */
	public List<Addetto> addetti = new ArrayList<>();
	/** The office, or null; what has been ordered, what is still to be paid; the number of the last invoice. */
	public Ufficio ufficio;
	public List<Commessa> commesse = new ArrayList<>();
	public List<Fattura> fatture = new ArrayList<>();
	public int numeroFattura;
	/** Who else owns a part of it, and what they vote. */
	public Societa societa = new Societa();
	/** What has happened and has still to be told, as "key" or "key|number". */
	public List<String> notizie = new ArrayList<>();

	public static Impresa nuova(String who, String name, Forma shape, String town, long day) {
		Impresa i = new Impresa();
		i.chi = who;
		i.nome = name;
		i.forma = shape.id();
		i.comune = town;
		i.giorno = day;
		i.cassa = shape.capitale();
		return i;
	}

	public Forma forma() {
		return Forma.di(forma);
	}

	public Settore settore() {
		return Settore.di(settore);
	}

	/** Whether somebody owns it, all or in part. */
	public boolean di(String who) {
		return chi.equals(who) || societa.di(who) != null;
	}

	/** The name of one of those who own it. */
	public String nomeDi(String who) {
		return societa.di(who) != null ? societa.di(who).nome : nome.startsWith("Ditta ") ? nome.substring(6) : nome;
	}

	/** Whether somebody runs it: they decide what is done every day. */
	public boolean guida(String who) {
		return societa.guida.isEmpty() ? chi.equals(who) : societa.guida.equals(who);
	}

	/** In a cooperative every head counts one. */
	public boolean teste() {
		return forma() == Forma.COOPERATIVA;
	}

	/** What it is worth, more or less: what is in the till and on the shelves, less what it owes. */
	public long valore() {
		return Math.max(0, cassa + crediti() / 2 + barattoli * settore().prezzo() / 3 - debito() - prestito);
	}

	/** What who comes in puts in the till for a part of it: never less than a hundred euros. */
	public long ingresso() {
		return teste() ? Math.max(10_000, forma().capitale() / 4) : Math.max(10_000, Math.round(valore() * Societa.PARTE / (100.0 - Societa.PARTE) / 100) * 100);
	}

	/** Somebody comes in with their money. */
	public boolean entra(String who, String name, long day) {
		return entra(who, name, day, ingresso());
	}

	/** @param paid what they have really paid: between the asking and the answer the till may have grown */
	public boolean entra(String who, String name, long day, long paid) {
		if (!attiva() || forma() == Forma.INDIVIDUALE || di(who) || societa.altri.size() >= Societa.SOCI - 1 || !teste() && societa.quota(chi, chi, false) <= Societa.PARTE) {
			return false;
		}
		Societa.Socio s = new Societa.Socio();
		s.chi = who;
		s.nome = name;
		s.dal = day;
		cassa += paid;
		if (!teste()) { // everybody gives up a little of theirs
			societa.altri.forEach(o -> o.quota = o.quota * (100 - Societa.PARTE) / 100);
			s.quota = Societa.PARTE;
		}
		societa.altri.add(s);
		return true;
	}

	/** Somebody goes away with their part of what it is worth, a tenth less, as far as there is money in the till. @return what they have; -1 when they own no part */
	public long recede(String who) {
		Societa.Socio s = societa.di(who);
		if (s == null) {
			return -1;
		}
		long worth = Math.max(0, valore() * societa.quota(who, chi, teste()) / 100 * 9 / 10), now = Math.min(worth, Math.max(0, cassa - debito()));
		cassa -= now;
		long all = now + s.daDare;
		societa.altri.remove(s);
		if (societa.guida.equals(who)) {
			societa.guida = "";
		}
		if (societa.mozione != null && (societa.mozione.da.equals(who) || societa.mozione.su.equals(who))) {
			societa.mozione = null;
		}
		if (societa.mozione != null) {
			societa.mozione.voti.remove(who);
		}
		return all;
	}

	/** Those who work there hear when who owns it does not agree. */
	public void litigio() {
		addetti.forEach(a -> a.umore -= 4);
	}

	public boolean attiva() {
		return aperta >= 0 && cessata < 0;
	}

	public boolean sospesa() {
		return rosso >= SOSPESA;
	}

	private long tiro(long day, int salt) {
		return Math.floorMod(CityHash.mix(chi.hashCode() * 31L + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), 100L);
	}

	// ------------------------------------------------------------------ the papers

	/** Hands in the next paper. @return whether it could be: one at a time */
	public boolean presenta(long day) {
		if (aperta >= 0 || inCorso >= 0 || passi >= PASSI.length) {
			return false;
		}
		inCorso = day;
		return true;
	}

	/** A paper is done, by the net or at the window; with the last one it is open. */
	void passo(long day) {
		if (aperta >= 0 || passi >= PASSI.length) {
			return;
		}
		passi++;
		inCorso = -1;
		if (passi == PASSI.length) {
			aperta = annoDal = day;
			notizie.add("aperta");
		} else {
			notizie.add("passo");
		}
	}

	// ------------------------------------------------------------------ the days

	public void fino(long day) {
		for (long d = Math.max(giorno + 1, day - 2L * ANNO); d <= day; d++) {
			avanza(d);
		}
		giorno = Math.max(giorno, day);
	}

	void avanza(long day) {
		if (cessata >= 0) {
			return;
		}
		if (inCorso >= 0 && day > inCorso) {
			passo(day);
		}
		if (aperta < 0) {
			return;
		}
		boolean works = CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day);
		registro(day);
		boolean begun = laboratorio || ricavi > 0 || scorso > 0; // papers in a drawer cost nothing
		paga(3, (begun ? forma().alGiorno() : 0) + (studio ? Forma.cents("studio_al_giorno") : 0) + (laboratorio ? settore().affitto() : 0) + (ufficio != null ? ufficio.canone : 0));
		boolean paid = true;
		if (works && !addetti.isEmpty()) {
			paid = paga(0, paga());
			if (!paid && debiti[0] > 3 * paga()) { // nobody works for nothing
				va(addetti.stream().filter(a -> a.ruolo.equals(Addetto.OPERAIO)).findFirst().orElse(addetti.getLast()));
				fama = Math.max(0, fama - 6);
				notizie.add("dimissioni");
			}
		}
		for (Addetto a : List.copyOf(addetti)) {
			racconta(a, a.avanza(day, works, paid), day);
		}
		if (ufficio != null && ufficio.disdetta >= 0 && day >= ufficio.disdetta) {
			cassa += ufficio.deposito;
			ufficio = null;
			for (Addetto a : List.copyOf(addetti)) {
				if (a.ruolo.equals(Addetto.UFFICIO)) {
					va(a);
				}
			}
			notizie.add("ufficio_reso");
		}
		clienti(day, works);
		if (gara != null) {
			lavoraGara(day, works);
		}
		cartello(day);
		legge(day);
		if (laboratorio && !sospesa()) {
			produce(day, works);
		}
		if (prestito > 0) {
			long now = Math.min(prestito, rata);
			prestito -= now;
			paga(2, now);
		}
		for (Scadenza s : List.copyOf(scadenze)) {
			if (day >= s.giorno) {
				scadenze.remove(s);
				paga(1, s.importo);
			}
		}
		if (day - annoDal >= ANNO) {
			chiudeAnno(day);
		}
		salda(day);
	}

	/** What a day of all who work there costs, contributions and all; in a cooperative they are its members and take a little less, but part of the profit. */
	public long paga() {
		long sum = 0;
		int hands = 0;
		for (Addetto a : addetti) {
			if (!a.ruolo.equals(Addetto.OPERAIO) || hands++ < dipendenti) {
				sum += a.paga();
			}
		}
		return Math.round((sum + Math.max(0, dipendenti - hands) * Forma.cents("giornata")) * (forma() == Forma.COOPERATIVA ? 0.88 : 1));
	}

	// ------------------------------------------------------------------ who works there

	/** The register and the count say the same: an enterprise that only counted its hands gets somebody without a name for each. */
	void registro(long day) {
		int hands = quanti(Addetto.OPERAIO);
		for (; hands < dipendenti; hands++) {
			addetti.add(Addetto.qualunque(day));
		}
		for (int k = addetti.size() - 1; k >= 0 && hands > dipendenti; k--) {
			if (addetti.get(k).ruolo.equals(Addetto.OPERAIO)) {
				addetti.remove(k);
				hands--;
			}
		}
	}

	public int quanti(String role) {
		return (int) addetti.stream().filter(a -> a.ruolo.equals(role)).count();
	}

	/** Those of a role who are there on a day. */
	public int presenti(String role, long day) {
		return (int) addetti.stream().filter(a -> a.ruolo.equals(role) && a.presente(day)).count();
	}

	/** How many of a role there can be: the workshop holds three, five when an office finds it clients, the counter and the wheel one, the office one for each desk. */
	public int posti(String role) {
		return switch (role) {
			case Addetto.OPERAIO -> !laboratorio ? 0 : ufficio == null ? DIPENDENTI : DIPENDENTI + 2; // with an office there is work for more
			case Addetto.UFFICIO -> ufficio == null ? 0 : ufficio.scrivanie;
			default -> laboratorio ? 1 : 0;
		};
	}

	/** Takes somebody on. @return whether there was a place for them */
	public boolean assume(Addetto a, long day) {
		if (sospesa() || quanti(a.ruolo) >= posti(a.ruolo)) {
			return false;
		}
		a.comincia(day);
		addetti.add(a);
		dipendenti = quanti(Addetto.OPERAIO);
		return true;
	}

	/** Somebody goes away. */
	void va(Addetto a) {
		addetti.remove(a);
		dipendenti = quanti(Addetto.OPERAIO);
	}

	/** What it costs to send somebody away: the days of notice; or what is left of a contract with a day on it. */
	public long preavviso(Addetto a, long day) {
		long days = a.scade < 0 ? (long) Forma.numero("preavviso_giorni") : Math.max(0, a.scade - day) * 5 / 7;
		return days * a.paga();
	}

	private void racconta(Addetto a, String what, long day) {
		if (what == null) {
			return;
		}
		if (what.equals("finito") || what.equals("lascia")) {
			va(a);
			fama = what.equals("lascia") ? Math.max(0, fama - 3) : fama;
		}
		if (!a.nome.isEmpty()) {
			notizie.add("gente_" + what + "|" + a.nome + "|" + switch (what) {
				case "malato" -> a.malatoA - day + 1;
				case "ferie" -> a.spettano();
				default -> 1;
			});
		} else if (what.equals("ferie")) { // nobody one knows: they arrange it among themselves
			a.concede(day);
		}
	}

	// ------------------------------------------------------------------ the clients, the invoices

	/** How many things of the clients there are to look after: the orders, and who has not paid in time. */
	public int inMano(long day) {
		return commesse.size() + (int) fatture.stream().filter(f -> f.scaduta(day)).count();
	}

	/** What is still to come in. */
	public long crediti() {
		return fatture.stream().mapToLong(f -> f.cents).sum();
	}

	private void clienti(long day, boolean works) {
		int clerks = ufficio == null ? 0 : presenti(Addetto.UFFICIO, day);
		for (Fattura f : List.copyOf(fatture)) {
			Fattura.Esito how = f.giorno(day);
			if (how == Fattura.Esito.PAGATA) {
				fatture.remove(f);
				incassa(f.dovuto(day));
				if (f.scaduta(day)) {
					notizie.add("fattura_pagata|" + f.numero + "|" + f.dovuto(day));
				}
			} else if (how == Fattura.Esito.PERSA) {
				fatture.remove(f);
				notizie.add("fattura_persa|" + f.numero + "|" + f.cents);
			} else if (day == f.scade + 2 && f.legale < 0) {
				if (clerks > 0) {
					f.solleciti++; // the office does it by itself, with all the courtesy there is
				} else {
					notizie.add("fattura_scaduta|" + f.numero + "|" + f.cents);
				}
			}
		}
		for (Commessa c : List.copyOf(commesse)) {
			if (clerks > 0) {
				c.accettata = true;
			}
			if (c.accettata && barattoli >= c.pezzi && works && clerks > 0) {
				spedisce(c, day);
			} else if (day > c.entro) {
				commesse.remove(c);
				if (c.accettata) { // promised, and not kept
					paga(3, Math.round(c.cents * Forma.numero("commessa_penale_percento") / 100));
					fama = Math.max(0, fama - 6);
					notizie.add("commessa_mancata|" + c.cliente + "|" + c.comune);
				}
			}
		}
		if (ufficio == null || !laboratorio || sospesa() || !works || inMano(day) >= Ufficio.clienti(clerks) || tiro(day, 21) >= 45 + fama / 3) {
			return;
		}
		boolean far = presenti(Addetto.GUIDA, day) > 0;
		List<String> towns = it.trapanimafia.core.provincia.Comuni.IDS;
		Commessa c = new Commessa();
		long h = CityHash.mix(chi.hashCode() * 77L ^ day * 0x9E3779B97F4A7C15L);
		List<String> who = Commessa.clienti(settore());
		c.cliente = who.get((int) Math.floorMod(h, (long) who.size()));
		c.comune = far && Math.floorMod(h >>> 8, 3L) != 0 ? towns.get((int) Math.floorMod(h >>> 16, (long) towns.size())) : comune;
		if (c.cliente.equals("fuori") && !far) {
			c.cliente = who.getFirst();
		}
		int day1 = Math.max(1, dipendenti) * settore().aPersona() / settore().perPezzo(); // who buys looks at how large one is
		c.pezzi = Math.max(2, (int) Math.round(day1 * (0.4 + Math.floorMod(h >>> 24, 100L) / 100.0)));
		c.cents = Math.round(c.pezzi * settore().prezzo() * Forma.numero("commessa_sconto") / 100 * (c.comune.equals(comune) ? 1 : 1.08));
		c.dal = day;
		c.entro = day + 5 + Math.floorMod(h >>> 32, 4L);
		c.accettata = clerks > 0;
		commesse.add(c);
		if (clerks == 0) {
			notizie.add("commessa|" + c.cliente + "|" + c.comune);
		}
	}

	/** The cases go out, the invoice with them. */
	public boolean spedisce(Commessa c, long day) {
		if (!commesse.contains(c) || !c.accettata || barattoli < c.pezzi) {
			return false;
		}
		commesse.remove(c);
		barattoli -= c.pezzi;
		fatture.add(Fattura.di(++numeroFattura, c.cliente, c.comune, c.cents, day));
		fama = Math.min(100, fama + 1);
		return true;
	}

	/** One asks for one's money, politely; the third time through a lawyer, who has their fee. */
	public boolean sollecita(Fattura f, long day) {
		if (!fatture.contains(f) || !f.scaduta(day) || f.legale >= 0) {
			return false;
		}
		if (f.solleciti < 2) {
			f.solleciti++;
			return true;
		}
		paga(3, Forma.cents("fattura_legale"));
		f.legale = day;
		return true;
	}

	/** Some crates of the auction come into the workshop. @param start what they were worth at the first cry, in cents; {@code kilos} what is in them. @return how much goes in */
	public int cassetta(int kilos, long start) {
		int in = laboratorio && settore() == Settore.PESCE && settore().magazzino() - ortaggi >= kilos ? kilos : 0; // a crate goes in whole
		if (in > 0) {
			ortaggi += in;
			pregio += Math.max(0, Math.round(start * it.trapanimafia.provincia.Tabella.numero("asta.pesce_fino")) - in * settore().prezzo() / settore().perPezzo());
		}
		return in;
	}

	/** Pays from the till, or writes it down as owed. */
	private boolean paga(int whom, long cents) {
		costi += cents;
		long now = Math.min(Math.max(0, cassa), cents);
		cassa -= now;
		debiti[whom] += cents - now;
		return now == cents;
	}

	public long debito() {
		return debiti[0] + debiti[1] + debiti[2] + debiti[3];
	}

	/** What was owed is paid as soon as there is money, the wages first; who stays in the red goes down the steps. */
	private void salda(long day) {
		for (int k = 0; k < debiti.length && cassa > 0; k++) {
			long now = Math.min(cassa, debiti[k]);
			cassa -= now;
			debiti[k] -= now;
		}
		if (debito() == 0) {
			rosso = 0;
			return;
		}
		rosso++;
		if (rosso == DIFFIDA || rosso == SOSPESA) {
			notizie.add(rosso == DIFFIDA ? "diffida" : "sospesa");
		} else if (rosso >= FINE) {
			liquida(day);
		}
	}

	private void produce(long day, boolean works) {
		if (works) {
			// who works for the Comune is not in the workshop, nor who is ill or on holiday
			int away = gara != null && gara.vinta ? Gara.SERVONO : 0, each = settore().perPezzo();
			double hands = 0;
			for (Addetto a : addetti) {
				if (a.ruolo.equals(Addetto.OPERAIO) && a.presente(day) && away-- <= 0) {
					hands += a.resa();
				}
			}
			boolean cases = commesse.stream().anyMatch(c -> c.accettata); // a large order is made all in a row
			int can = Math.min(ortaggi, (int) Math.round(hands * settore().aPersona() * (cases ? Forma.numero("commessa_resa") : 1)));
			barattoli += can / each;
			ortaggi -= can / each * each;
			pulizia = Math.max(0, pulizia - (can > 0 ? 7 : 1));
		}
		int whole = ortaggi / settore().perPezzo() + barattoli;
		ortaggi -= ortaggi * settore().scarto() / 100;
		pregio = whole == 0 ? 0 : pregio * (ortaggi / settore().perPezzo() + barattoli) / whole; // what goes bad takes its worth with it
		int kept = commesse.stream().filter(c -> c.accettata).mapToInt(c -> c.pezzi).sum(); // what is promised is not for the shelf
		int sold = Math.clamp(barattoli - kept, 0, domanda(day));
		long fine = sold == 0 ? 0 : pregio * sold / Math.max(1, ortaggi / settore().perPezzo() + barattoli);
		pregio -= fine;
		barattoli -= sold;
		incassa(sold * settore().prezzo() + fine);
		if (works && tiro(day, 5) < 11) { // somebody of the health office at the door
			if (pulizia >= 70) {
				fama = Math.min(100, fama + 8);
				notizie.add("ispezione_bene");
			} else if (pulizia >= 40) {
				notizie.add("ispezione_cosi");
			} else if (richiami++ == 0) {
				notizie.add("ispezione_richiamo");
			} else {
				paga(3, Forma.cents("multa_ispezione"));
				barattoli -= barattoli / 3;
				fama = Math.max(0, fama - 12);
				notizie.add("ispezione_multa");
			}
		} else if (sold > 0 && pulizia > 50 && tiro(day, 6) < 35) {
			fama = Math.min(100, fama + 1);
		}
	}

	/** How many days the work given by others lasts, how many days an offer or a proposal waits for an answer. */
	static final int SUBAPPALTO = 3, RISPOSTA = 4;

	/**
	 * Now and then, when a tender opens, one of the others proposes to win a turn each. It is a crime, and it is found out two times in three: the fine, the white list, the good name. Who tells the
	 * Prefecture has the tender without them.
	 */
	private void cartello(long day) {
		if (tutoraggio >= 0 && day >= tutoraggio) {
			tutoraggio = -1;
			fama = Math.min(100, fama + 6);
			notizie.add("tutoraggio_fine");
		}
		if (subappalto >= 0 && day - subappalto >= RISPOSTA) {
			subappalto = -1;
		}
		if (proposta >= 0 && day - proposta >= RISPOSTA) {
			proposta = -1;
		}
		if (scoperto >= 0 && day >= scoperto) {
			scoperto = -1;
			paga(3, Forma.cents("turbativa_euro"));
			fama = Math.max(0, fama - 25);
			lista = false;
			notizie.add("turbativa");
		}
		if (proposta < 0 && scoperto < 0 && lista && gara == null && dipendenti >= Gara.SERVONO && Math.floorMod(day, (long) Gara.OGNI) == 0 && tiro(day, 12) < 22) {
			Gara g = Gara.aperta(comune, day);
			Ditte.Offerta best = g == null ? null : Ditte.vince(comune, g.oggetto, day);
			if (best != null) {
				proposta = day;
				cartello = best.ditta().nome;
				notizie.add("cartello|" + cartello + "|1");
			}
		}
	}

	/** One accepts a turn each: this one is theirs, the next one's own; two times in three it comes out. */
	public void patto(long day) {
		if (proposta < 0) {
			return;
		}
		proposta = -1;
		gareTurno = Math.floorDiv(day, (long) Gara.OGNI);
		soli = gareTurno + 1;
		if (tiro(day, 13) < 67) {
			scoperto = day + 10 + tiro(day, 14) % 18;
		}
	}

	/** One tells the Prefecture: who had proposed it is stopped, and this time the others stay out. @return who it was, or null */
	public String riferisce(long day) {
		if (proposta < 0) {
			return null;
		}
		proposta = -1;
		soli = Math.floorDiv(day, (long) Gara.OGNI);
		fama = Math.min(100, fama + 8);
		return cartello;
	}

	/** One takes the three days of work that are offered. */
	public boolean accettaSubappalto(long day) {
		if (subappalto < 0 || gara != null || dipendenti < Gara.SERVONO) {
			return false;
		}
		subappalto = -1;
		gara = Gara.subappalto(subOggetto, subCents, SUBAPPALTO);
		return true;
	}

	/** The envelopes are opened; then the days of work, each paid when there are hands enough, or a penalty. */
	private void lavoraGara(long day, boolean works) {
		if (!gara.vinta) {
			if (day - gara.giorno >= Gara.BUSTE) {
				String how = gara.esito(comune, fama, soli == Math.floorDiv(gara.giorno, (long) Gara.OGNI));
				if (how.equals("persa") && !gara.altri.isEmpty()) {
					vincitrice = gara.altri;
					vincitriceRibasso = gara.altriRibasso;
					notizie.add("gara_persa_da|" + vincitrice + "|" + vincitriceRibasso);
					if (dipendenti >= Gara.SERVONO && fama >= 30 && tiro(day, 11) < 40) {
						subappalto = day;
						subOggetto = gara.oggetto;
						subCents = Math.round(gara.base * 0.62 / Forma.numero("gara_giorni") / 1_000) * 1_000;
						notizie.add("subappalto|" + vincitrice + "|" + SUBAPPALTO);
					}
				} else {
					notizie.add("gara_" + how);
				}
				if (!how.equals("vinta")) {
					gara = null;
				} else {
					gara.verifica = day + 1; // before the work, the check of the Prefecture
				}
			}
			return;
		}
		if (gara.verifica >= 0) {
			if (day < gara.verifica) {
				return;
			}
			gara.verifica = -1;
			String word = antimafia(day);
			notizie.add("antimafia_" + word);
			if (word.equals("interdittiva")) { // the contract goes to who came after
				gara = null;
				lista = false;
				fama = Math.max(0, fama - 20);
				return;
			}
			if (word.equals("collabora")) {
				tutoraggio = day + TUTORAGGIO;
			}
		}
		if (!works) {
			return;
		}
		if (dipendenti >= Gara.SERVONO && !sospesa()) {
			incassa(tutoraggio >= 0 ? gara.alGiorno() * 96 / 100 : gara.alGiorno()); // the account set aside, whose every movement is seen, has its cost
		} else {
			gara.mancati++;
			paga(3, Math.round(gara.alGiorno() * Forma.numero("gara_penale_percento") / 100));
		}
		if (--gara.restano <= 0) {
			fama = Math.clamp(fama + (gara.mancati == 0 ? 10 : -4 * gara.mancati), 0, 100);
			notizie.add(gara.mancati == 0 ? "gara_finita" : "gara_male");
			gara = null;
		}
	}

	/** How long the Prefecture stays beside a firm that somebody has got near to, in days. */
	static final int TUTORAGGIO = 14;

	/**
	 * What the check says of who has won: «interdittiva» when they have made a pact with the others and it is about to come out, for a firm that shares out tenders cannot have public work;
	 * «collabora» when somebody has got near them and they have not said so, or now and then by a supplier's fault: it works on, but watched and helped; «libera» for everybody else.
	 */
	public String antimafia(long day) {
		if (scoperto >= 0) {
			return "interdittiva";
		}
		return richiesta >= 0 && danno > 0 || tiro(day, 17) < 9 ? "collabora" : "libera";
	}

	/** How long one has to report it before something happens, how long the protection lasts. */
	static final int ASPETTANO = 4, PROTEZIONE = 2 * ANNO;

	/** Somebody asks for money of who does well (phase 25 [IT-48]). There is nothing to pay here: one reports it, or something breaks in the night, and then one can still report it. */
	private void legge(long day) {
		if (richiesta < 0) {
			if (laboratorio && !lista && day >= protetta && fama >= 35 && tiro(day, 9) < 3) {
				richiesta = day;
				notizie.add("richiesta");
			}
			return;
		}
		if (danno == 0 && day - richiesta >= ASPETTANO) {
			int lost = barattoli / 3;
			barattoli -= lost;
			danno = Forma.cents("danno_euro") + lost * settore().prezzo();
			paga(3, Forma.cents("danno_euro"));
			notizie.add("danno");
		}
	}

	/** Reports it: the association goes along, the Fund gives back what has been lost, and one is no longer alone. @return what comes back, in cents; -1 when there is nothing to report */
	public long denuncia(long day) {
		if (richiesta < 0) {
			return -1;
		}
		long back = danno;
		cassa += back; // it is not income: it gives back what was there
		danno = 0;
		richiesta = -1;
		protetta = day + PROTEZIONE;
		fama = Math.min(100, fama + 12);
		return back;
	}

	/** How many pieces are asked for on a day: more by who is known, more before the feasts. */
	int domanda(long day) {
		return (int) Math.round((24 + fama * 0.8) * settore().domanda(it.trapanimafia.core.provincia.Tempo.mese(day)) * (0.8 + tiro(day, 7) / 250.0) * (CityCalendar.weekday(day) >= 5 ? 1.25 : 1)
				* (1 + 0.35 * presenti(Addetto.BANCO, day)));
	}

	/** Money from outside: into the till and into the books. */
	public void incassa(long cents) {
		cassa += cents;
		ricavi += cents;
	}

	// ------------------------------------------------------------------ the taxes

	public int anni(long day) {
		return aperta < 0 ? 0 : (int) ((day - aperta) / ANNO);
	}

	/** Whether the flat regime is still possible with what has come in. */
	private static boolean dentro(long cents) {
		return cents <= Forma.cents("forfettario_soglia");
	}

	/** The taxes and the contributions of a year. */
	static long tasse(boolean ordinary, long in, long out, int years) {
		if (ordinary) {
			long gain = Math.max(0, in - out);
			return Math.round(gain * (Forma.numero("ordinario_percento") + Forma.numero("previdenza_percento")) / 100);
		}
		double income = in * Forma.numero("redditivita_percento") / 100, rate = years < Forma.numero("forfettario_anni_nuove") ? Forma.numero("forfettario_percento_nuove") : Forma.numero("forfettario_percento");
		return Math.round(income * (rate + Forma.numero("previdenza_percento")) / 100);
	}

	private void chiudeAnno(long day) {
		boolean out = ordinario || forma() != Forma.INDIVIDUALE || ricavi > Forma.cents("forfettario_uscita");
		long due = tasse(out, ricavi, costi, anni(day - 1));
		if (!studio && tiro(day, 8) < Forma.numero("errore_percento")) { // a wrong box in the form
			due += Math.round(due * Forma.numero("mora_percento") / 100);
			notizie.add("errore");
		}
		if (due > 0) {
			scadenze.add(Scadenza.di("primo", due / 2, day + 5));
			scadenze.add(Scadenza.di("secondo", due - due / 2, day + 12));
		}
		if (forma() == Forma.COOPERATIVA && dipendenti > 0 && ricavi - costi - due > 0) {
			paga(0, (ricavi - costi - due) * 3 / 10); // what comes back to the members, by the work of each
		}
		notizie.add("anno|" + due);
		if (!ordinario && !dentro(ricavi)) {
			ordinario = true;
			notizie.add("ordinario");
		}
		scorso = ricavi;
		ricavi = costi = 0;
		annoDal = day;
	}

	// ------------------------------------------------------------------ the bank, the end

	/** The most the bank lends: by the shape and by what came in last year. Nobody lends to who owes. */
	public long fido() {
		return !attiva() || prestito > 0 || debito() > 0 ? 0 : Math.round((Forma.cents("prestito_base") + scorso * Forma.numero("prestito_sui_ricavi_percento") / 100) * forma().credito() / 10_000) * 10_000;
	}

	public void presta(long cents) {
		if (cents > 0 && cents <= fido()) {
			cassa += cents;
			prestito = Math.round(cents * (100 + Forma.numero("prestito_interesse_percento")) / 100);
			rata = (prestito + (long) Forma.numero("prestito_giorni") - 1) / (long) Forma.numero("prestito_giorni");
		}
	}

	/** It is over: what there is goes to who worked, then the taxes, the bank, the others. What is left of the debts stays in {@code debiti}. */
	void liquida(long day) {
		debiti[2] += prestito;
		prestito = 0;
		for (Scadenza s : scadenze) {
			debiti[1] += s.importo;
		}
		scadenze.clear();
		cassa += barattoli * settore().prezzo() / 2 + crediti() / 2 + (ufficio == null ? 0 : ufficio.deposito);
		barattoli = ortaggi = dipendenti = 0;
		addetti.clear();
		commesse.clear();
		fatture.clear();
		ufficio = null;
		laboratorio = false;
		for (int k = 0; k < debiti.length; k++) {
			long now = Math.min(cassa, debiti[k]);
			cassa -= now;
			debiti[k] -= now;
		}
		cessata = day;
		notizie.add("liquidata");
	}

	/** What who owned it has to answer for with their own money when it has ended: all of it for who worked in their own name, nothing for a company. */
	public long residuo() {
		return cessata >= 0 && !forma().limitata() ? debito() : 0;
	}

	/** Closes it with the books in order. @return what is left in the till, or -1 while something is owed */
	public long chiude(long day) {
		if (debito() > 0 || prestito > 0 || gara != null && gara.vinta || !scadenze.isEmpty() || dipendenti > 0 || !addetti.isEmpty() || ufficio != null || !fatture.isEmpty()) {
			return -1;
		}
		long due = aperta < 0 ? 0 : tasse(ordinario || forma() != Forma.INDIVIDUALE, ricavi, costi, anni(day));
		if (due > cassa) {
			return -1;
		}
		cessata = day;
		laboratorio = false;
		long left = cassa - due;
		cassa = 0;
		return left;
	}

	/** Money for who owns it: never what is owed or due, nor the money of the bank, nor the taxes on what has come in so far; or one could empty the till, let it fail and pay nobody. */
	public long prelevabile() {
		long held = debito() + prestito + tasse(ordinario || forma() != Forma.INDIVIDUALE, ricavi, costi, anni(giorno));
		for (Scadenza s : scadenze) {
			held += s.importo;
		}
		return attiva() && rosso == 0 ? Math.max(0, cassa - held) : 0;
	}
}
