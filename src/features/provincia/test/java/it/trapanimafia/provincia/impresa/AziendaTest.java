package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An enterprise that grows: the people one by one, the office, the orders and the invoices, the partners (phase 25 [IT-37, IT-38, IT-39, IT-52]). */
class AziendaTest {
	/** Triglie bought at the auction of dawn are worth more than what they cost, worked in one's own shop the same day; and nothing when they go bad (phase 25 [IT-44]). */
	@Test
	void theCratesOfTheAuction() {
		Impresa plain = aperta(Forma.SRL, 1), fine = aperta(Forma.SRL, 2);
		for (Impresa i : new Impresa[] {plain, fine}) {
			i.settore = "pesce";
		}
		assertEquals(0, aperta(Forma.SRL, 3).cassetta(10, 12_000), "only who works fish takes them");
		plain.ortaggi = 10;
		assertEquals(10, fine.cassetta(10, 12_000));
		assertTrue(fine.pregio > 0 && fine.ortaggi == 10);
		long whole = 10 / fine.settore().perPezzo() * fine.settore().prezzo() + fine.pregio;
		System.out.println("dieci chili di triglie da 120 euro: lavorati valgono " + whole / 100);
		assertTrue(whole > 12_000 * 1.35 && whole < 12_000 * 1.7);
		assertEquals(0, fine.cassetta(fine.settore().magazzino(), 90_000), "a crate goes in whole, or stays out");
	}

	private static Impresa aperta(Forma f, int who) {
		Impresa i = Impresa.nuova("prova-" + who, "Ditta Pina", f, "marsala", 28 + who % 28);
		while (!i.attiva()) {
			i.presenta(i.giorno);
			i.fino(i.giorno + 1);
		}
		i.laboratorio = true;
		i.cassa += 600_000;
		i.studio = true;
		return i;
	}

	private static Addetto uno(String role, int n, String nature) {
		Addetto a = Addetto.candidato("id-" + n, "Persona " + n, n % 2 == 0, 30 + n % 20, n);
		a.ruolo = role;
		a.indole = nature;
		a.tempo = Addetto.FISSO;
		return a;
	}

	private static Ufficio ufficio(int desks) {
		Ufficio u = new Ufficio();
		u.fronte = "12/0";
		u.via = "Via Roma 12";
		u.metri = 80;
		u.canone = 900;
		u.deposito = 6_300;
		u.scrivanie = desks;
		return u;
	}

	@Test
	void holidaysAreGivenOrPeopleGo() {
		int kept = 0, gone = 0, asked = 0, ill = 0, days = 0;
		for (int who = 0; who < 80; who++) {
			for (boolean kind : new boolean[] {true, false}) {
				Addetto a = uno(Addetto.OPERAIO, who * 2 + (kind ? 1 : 0), Addetto.INDOLI.get(who % 6));
				a.comincia(0);
				boolean here = true;
				for (long d = 1; d <= 84 && here; d++) {
					String what = a.avanza(d, CityCalendar.weekday(d) < 5, true);
					days += kind ? 1 : 0;
					ill += kind && !a.presente(d) && d <= a.malatoA ? 1 : 0;
					if ("ferie".equals(what)) {
						asked++;
						if (kind) {
							assertTrue(a.concede(d) && !a.presente(d + 1));
						}
					}
					here = !"lascia".equals(what);
				}
				kept += kind && here ? 1 : 0;
				gone += !kind && !here ? 1 : 0;
			}
		}
		System.out.println("persone: con le ferie restano " + kept + " su 80, senza se ne vanno " + gone + " su 80; chieste " + asked + " volte, malattia " + ill * 100.0 / days + "%");
		assertTrue(kept >= 74 && gone >= 40);
		assertTrue(ill * 100.0 / days > 0.8 && ill * 100.0 / days < 6);
		// who is learning costs less and learns; a contract with a day on it ends, or is renewed
		Addetto young = uno(Addetto.OPERAIO, 5, "puntuale"), old = uno(Addetto.OPERAIO, 6, "puntuale");
		young.tempo = Addetto.APPRENDISTA;
		young.comincia(0);
		old.comincia(0);
		assertTrue(young.paga() < old.paga() && young.resa() < old.resa());
		young.giorni = 30;
		assertTrue(young.resa() > 0.95);
		young.rinnova(26);
		assertEquals(Addetto.FISSO, young.tempo);
		assertEquals(-1, young.scade);
		old.aumenta();
		assertTrue(old.paga() > Forma.cents("giornata"));
	}

	@Test
	void anInvoiceIsPaidOrNot() {
		int ontime = 0, late = 0, lost = 0, all = 600;
		int without = 0;
		for (int n = 0; n < all; n++) {
			Fattura f = Fattura.di(n + 1, Commessa.CLIENTI.get(n % 6), "erice", 10_000, 100), g = Fattura.di(n + 1, Commessa.CLIENTI.get(n % 6), "erice", 10_000, 100);
			long paid = -1, alone = -1;
			boolean gone = false;
			for (long d = 100; d < 150 && paid < 0 && !gone; d++) {
				Fattura.Esito e = f.giorno(d);
				paid = e == Fattura.Esito.PAGATA ? d : -1;
				gone = e == Fattura.Esito.PERSA;
				if (paid < 0 && !gone && f.scaduta(d) && f.legale < 0 && d % 3 == 0) {
					if (f.solleciti < 2) {
						f.solleciti++;
					} else {
						f.legale = d;
					}
				}
			}
			for (long d = 100; d < 150 && alone < 0; d++) {
				alone = g.giorno(d) == Fattura.Esito.PAGATA ? d : -1;
			}
			ontime += paid >= 0 && paid <= f.scade ? 1 : 0;
			late += paid > f.scade ? 1 : 0;
			lost += gone ? 1 : 0;
			without += alone < 0 ? 1 : 0;
			assertTrue(paid >= 0 || gone, "every invoice ends");
		}
		System.out.println("fatture: " + ontime + " in tempo, " + late + " in ritardo, " + lost + " perse su " + all + "; senza solleciti restano " + without);
		assertTrue(ontime > all * 0.5 && lost < all * 0.05 && without > all * 0.12);
	}

	/** An office and who works in it are worth having when the workshop grows with them; for a small one they are a cost. */
	@Test
	void theOfficePaysForItself() {
		long plain = 0, office = 0, idle = 0, large = 0;
		int orders = 0;
		for (int who = 0; who < 40; who++) {
			for (int kind = 0; kind < 4; kind++) {
				Impresa i = aperta(Forma.SRL, who);
				i.fama = 55;
				if (kind > 0) {
					i.ufficio = ufficio(1);
				}
				for (int k = 0; k < (kind == 2 ? 1 : kind == 3 ? 5 : 3); k++) {
					assertTrue(i.assume(uno(Addetto.OPERAIO, who * 10 + k, "puntuale"), i.giorno));
				}
				if (kind > 0) {
					assertTrue(i.assume(uno(Addetto.UFFICIO, who * 10 + 5, "puntuale"), i.giorno));
					assertFalse(i.assume(uno(Addetto.UFFICIO, who * 10 + 6, "puntuale"), i.giorno), "a desk each");
					assertTrue(i.assume(uno(Addetto.GUIDA, who * 10 + 7, "puntuale"), i.giorno));
				}
				Settore s = i.settore();
				long before = i.cassa, end = i.giorno + 2 * Impresa.ANNO;
				for (long d = i.giorno + 1; d <= end; d++) {
					while (i.ortaggi < i.dipendenti * s.aPersona() * 1.3 && i.barattoli < 600 && i.cassa > s.lotto() * s.materia() && i.ortaggi + s.lotto() <= s.magazzino()) {
						i.cassa -= s.lotto() * s.materia();
						i.costi += s.lotto() * s.materia();
						i.ortaggi += s.lotto();
					}
					if (i.pulizia < 60) {
						i.pulizia = 100;
					}
					i.addetti.stream().filter(a -> a.vuole >= 0).toList().forEach(a -> a.concede(i.giorno));
					if (i.richiesta >= 0) {
						i.denuncia(d);
					}
					i.fino(d);
					assertTrue(i.barattoli >= 0 && i.cassa >= 0 && i.inMano(d) <= Ufficio.clienti(1) + 30);
				}
				long left = i.cassa + i.crediti() - before;
				plain += kind == 0 ? left : 0;
				office += kind == 1 ? left : 0;
				idle += kind == 2 ? left : 0;
				large += kind == 3 ? left : 0;
				orders += kind == 1 ? i.numeroFattura : 0;
			}
		}
		System.out.println("due anni: solo laboratorio " + plain / 4_000 + " euro, con ufficio e furgone " + office / 4_000 + " (" + orders / 40 + " fatture), in cinque " + large / 4_000 + ", ufficio con una persona sola in laboratorio " + idle / 4_000);
		assertTrue(orders / 40 > 12);
		assertTrue(large > plain * 1.5 && office < plain && idle < 0, "an office is for who has something to sell");
	}

	/** Asked when the till was empty, answered when it was full: what goes in is what has been paid, not a cent more [NC3-350]. */
	@Test
	void aPartnerPutsInWhatTheyPaid() {
		Impresa i = aperta(Forma.SRL, 3);
		i.cassa = 0;
		long price = i.ingresso();
		i.cassa = 500_000;
		assertTrue(i.ingresso() > price && i.entra("b", "Vito", 40, price));
		assertEquals(500_000 + price, i.cassa);
	}

	@Test
	void theParts() {
		Impresa i = aperta(Forma.SRL, 3);
		assertEquals(100, i.societa.quota(i.chi, i.chi, false));
		long till = i.cassa, in = i.ingresso();
		assertTrue(i.entra("b", "Vito", 40) && !i.entra("b", "Vito", 40));
		assertEquals(till + in, i.cassa);
		assertEquals(20, i.societa.quota("b", i.chi, false));
		assertTrue(i.entra("c", "Nina", 41));
		assertEquals(100, i.societa.quota(i.chi, i.chi, false) + i.societa.quota("b", i.chi, false) + i.societa.quota("c", i.chi, false));
		assertTrue(i.societa.quota("b", i.chi, false) == 16 && i.societa.quota("c", i.chi, false) == 20);
		// who opened it has more than half: their yes is enough; the others alone are not
		assertTrue(i.societa.propone("b", "utile", "", "", 42));
		assertFalse(i.societa.propone("c", "chiudi", "", "", 42), "one thing at a time");
		i.societa.mozione.voti.put("c", true);
		assertEquals(Societa.Esito.APERTA, i.societa.conta(i.chi, false, 42));
		assertEquals(Societa.Esito.SI, i.societa.conta(i.chi, false, 45), "who does not vote leaves it to the others");
		i.societa.mozione.voti.put(i.chi, false);
		assertEquals(Societa.Esito.NO, i.societa.conta(i.chi, false, 42));
		// the money by the parts, nothing lost on the way
		long mine = i.societa.divide(100_003, i.chi, false);
		assertEquals(100_003, mine + i.societa.di("b").daDare + i.societa.di("c").daDare);
		assertEquals(16_000, i.societa.di("b").daDare);
		// who goes has their part, a tenth less, and never more than there is
		long worth = i.valore(), had = i.cassa, back = i.recede("b");
		assertEquals(16_000 + worth * 16 / 100 * 9 / 10, back, 2);
		assertTrue(i.cassa < had && i.societa.di("b") == null && i.recede("b") == -1);
		// in a cooperative every head counts one
		Impresa c = aperta(Forma.COOPERATIVA, 4);
		c.entra("b", "Vito", 40);
		c.entra("c", "Nina", 40);
		assertEquals(33, c.societa.quota("b", c.chi, true));
		c.societa.propone("b", "utile", "", "", 40);
		assertEquals(Societa.Esito.APERTA, c.societa.conta(c.chi, true, 40));
		c.societa.mozione.voti.put("c", true);
		assertEquals(Societa.Esito.SI, c.societa.conta(c.chi, true, 40));
		assertFalse(aperta(Forma.INDIVIDUALE, 5).entra("b", "Vito", 40));
	}

	/** At the window: all the papers in a morning, if one has what they ask for. */
	@Test
	void atTheWindow() throws Exception {
		Map<String, Integer> asked = new java.util.TreeMap<>();
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (int who = 0; who < 60; who++) {
			Impresa i = Impresa.nuova("w" + who * 31, "Ditta " + who, Forma.SRL, "marsala", 28);
			Sportello s = new Sportello();
			int steps = 0;
			while (i.aperta < 0 && steps++ < 40) {
				String wants = Sportello.chiede(i);
				Pagina page = s.pagina(i, true);
				assertTrue(page.voci().size() > 4);
				page.voci().forEach(v -> PagineScritte.testo(v.testo()));
				int before = i.passi;
				boolean done;
				if (!s.dati) {
					done = s.fa(i, "documenti", -1, true);
					asked.merge(wants, 1, Integer::sum);
				} else if (wants.equals("modulo")) {
					out.putIfAbsent("modulo", page);
					assertFalse(s.fa(i, "risposta", (s.giusta(i) + 1) % 3, true), "a wrong answer");
					done = s.fa(i, "risposta", s.giusta(i), true);
				} else if (wants.equals("marca")) {
					out.putIfAbsent("marca", s.pagina(i, false));
					assertFalse(s.fa(i, "marca", -1, false), "without the stamp");
					done = s.fa(i, "marca", -1, true);
				} else {
					done = s.fa(i, "firma", -1, true);
				}
				if (done) {
					i.passo(28);
					assertEquals(before + 1, i.passi);
				}
			}
			assertTrue(i.aperta == 28, "all in a morning");
			out.putIfAbsent("aperta", s.pagina(i, false));
		}
		System.out.println("allo sportello: " + asked);
		assertEquals(4, asked.size());
		PagineScritte.scrive("sportello", out);
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Impresa i = aperta(Forma.SRL, 9);
		out.put("cerca", PaginaAzienda.ufficio(i, List.of(new PaginaAzienda.Libero("Via dei Mille 14", 62, 1_240, 8_680), new PaginaAzienda.Libero("Via Mazzini 31", 40, 860, 6_020)), i.giorno));
		i.ufficio = ufficio(2);
		out.put("ufficio", PaginaAzienda.ufficio(i, List.of(), i.giorno));
		List<Addetto> asking = new ArrayList<>();
		for (int k = 0; k < 4; k++) {
			asking.add(uno(Addetto.RUOLI.get(k), 40 + k, Addetto.INDOLI.get(k + 1)));
		}
		asking.get(0).tempo = Addetto.APPRENDISTA;
		i.assume(uno(Addetto.OPERAIO, 1, "allegro"), i.giorno);
		i.assume(uno(Addetto.UFFICIO, 2, "puntuale"), i.giorno);
		i.addetti.get(0).vuole = i.giorno + 3;
		i.addetti.get(0).ferie = 2.4;
		i.addetti.get(1).malatoA = i.giorno + 1;
		i.addetti.get(1).umore = 50;
		out.put("gente", PaginaAzienda.gente(i, asking, i.giorno));
		i.barattoli = 60;
		for (int k = 0; k < 3; k++) {
			Commessa c = new Commessa();
			c.cliente = Commessa.CLIENTI.get(k * 2);
			c.comune = List.of("marsala", "erice", "salemi").get(k);
			c.pezzi = 40 + 30 * k;
			c.cents = c.pezzi * 442L;
			c.entro = i.giorno + 4;
			c.accettata = k > 0;
			i.commesse.add(c);
		}
		i.fatture.add(Fattura.di(7, "trattoria", "erice", 21_400, i.giorno - 2));
		i.fatture.add(Fattura.di(5, "albergo", "favignana", 33_000, i.giorno - 12));
		i.fatture.getLast().solleciti = 2;
		out.put("clienti", PaginaAzienda.clienti(i, i.giorno));
		i.entra("b", "Vito", i.giorno);
		i.entra("c", "Nina", i.giorno);
		i.societa.propone("b", "guida", "c", "Nina", i.giorno);
		out.put("soci", PaginaSoci.di(i, "c", List.of(), i.giorno));
		i.societa.mozione = null;
		out.put("soci_dopo", PaginaSoci.di(i, i.chi, List.of("Peppe"), i.giorno));
		out.values().forEach(p -> {
			assertTrue(p.voci().size() > 4 && p.voci().size() < Pagina.MASSIMO);
			p.voci().forEach(v -> {
				PagineScritte.testo(v.testo());
				PagineScritte.testo(v.valore());
				assertTrue(v.azione().length() <= 64);
			});
		});
		for (String one : List.of("commessa|alimentari|erice", "commessa_mancata|fuori|salemi", "fattura_pagata|4|12000", "fattura_persa|4|12000", "fattura_scaduta|4|12000", "gente_malato|Pina|2", "gente_ferie|Pina|1", "gente_aumento|Pina|1", "gente_scade|Pina|1", "gente_finito|Pina|1",
				"gente_lascia|Pina|1", "ufficio_reso")) {
			String[] w = one.split("\\|");
			PagineScritte.testo(PaginaAzienda.racconto(w));
		}
		PagineScritte.scrive("azienda", out);
	}
}
