package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * An enterprise (phase 25 [IT-27, IT-34 to IT-41]): its papers, its till, its books, the taxes with their two dates, who works there, the workshop where the preserves are made as the rules want, the loan, and
 * what happens when it does not hold. It has its own till, so it lives a day at a time also when nobody is there. Saved as its fields; money in cents. Pure.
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
			passi++;
			inCorso = -1;
			if (passi == PASSI.length) {
				aperta = annoDal = day;
				notizie.add("aperta");
			} else {
				notizie.add("passo");
			}
		}
		if (aperta < 0) {
			return;
		}
		boolean works = CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day);
		boolean begun = laboratorio || ricavi > 0 || scorso > 0; // papers in a drawer cost nothing
		paga(3, (begun ? forma().alGiorno() : 0) + (studio ? Forma.cents("studio_al_giorno") : 0) + (laboratorio ? settore().affitto() : 0));
		if (works && dipendenti > 0) {
			if (!paga(0, paga()) && debiti[0] > 3 * paga()) { // nobody works for nothing
				dipendenti--;
				fama = Math.max(0, fama - 6);
				notizie.add("dimissioni");
			}
		}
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
		return Math.round(dipendenti * Forma.cents("giornata") * (forma() == Forma.COOPERATIVA ? 0.88 : 1));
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
			int hands = dipendenti - (gara != null && gara.vinta ? Math.min(dipendenti, Gara.SERVONO) : 0), can = Math.min(ortaggi, hands * settore().aPersona()), each = settore().perPezzo();
			barattoli += can / each;
			ortaggi -= can / each * each;
			pulizia = Math.max(0, pulizia - (can > 0 ? 7 : 1));
		}
		ortaggi -= ortaggi * settore().scarto() / 100;
		int sold = Math.min(barattoli, domanda(day));
		barattoli -= sold;
		incassa(sold * settore().prezzo());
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
		return (int) Math.round((24 + fama * 0.8) * settore().domanda(it.trapanimafia.core.provincia.Tempo.mese(day)) * (0.8 + tiro(day, 7) / 250.0) * (CityCalendar.weekday(day) >= 5 ? 1.25 : 1));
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
		cassa += barattoli * settore().prezzo() / 2;
		barattoli = ortaggi = dipendenti = 0;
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
		if (debito() > 0 || prestito > 0 || gara != null && gara.vinta || !scadenze.isEmpty() || dipendenti > 0) {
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
