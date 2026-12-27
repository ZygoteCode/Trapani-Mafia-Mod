package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.quotidiano.sportelli.Fila.Posto;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.NameBank;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The windows of the offices (phase 32 [AD-7…AD-13, AD-61, AD-64, AD-86]): what can be said without a world. */
class SportelliTest {
	private static final double[] MATTINA = {8, 13.5}, DOPPIO = {8, 13.5, 15.5, 17.5};
	private static final Fila.Regola REGOLA = new Fila.Regola(3, new double[] {4, 9}, 22, new double[] {10.6, 18});

	private static Fila fila(long seed, double[] hours) {
		return new Fila(seed, hours, REGOLA, 1);
	}

	/** Every number is called, in its order, within the day; the first window rests at its hour. */
	@Test
	void everybodyIsLookedAfterInTurn() {
		for (long seed = 0; seed < 60; seed++) {
			double[] hours = seed % 2 == 0 ? MATTINA : DOPPIO;
			Fila f = fila(seed, hours);
			int last = 0;
			Set<Integer> seen = new HashSet<>();
			for (double h = 7.9; h < 19.5; h += 1 / 60.0) {
				f.avanza(h);
				assertTrue(f.chiamato() >= last, "a number is called again");
				last = f.chiamato();
				for (int k = 0; k < f.sportelli(); k++) {
					Posto p = f.allo(k);
					if (p != null) {
						seen.add(p.numero);
						assertTrue(p.chiamato() >= p.da - 1e-9, "called before they came");
						if (k == 0 && f.caffe(0, h)) {
							assertTrue(p.chiamato() < REGOLA.caffe()[0], "somebody is called to a window that is at the bar");
						}
					}
				}
			}
			assertEquals(f.arrivi(), f.ultimo(), "everybody has a number");
			assertEquals(f.ultimo(), seen.size(), "seed " + seed + ": some were never called");
			assertTrue(f.attesa().isEmpty());
			assertTrue(f.arrivi() > 40 && f.arrivi() < 230, f.arrivi() + " come in a day");
		}
	}

	@Test
	void theSameDayIsAlwaysTheSame() {
		Fila a = fila(7, DOPPIO), b = fila(7, DOPPIO);
		b.avanza(9.7);
		for (double h = 8; h < 12; h += 0.031) {
			a.avanza(h);
		}
		a.avanza(12);
		b.avanza(12);
		assertEquals(a.chiamato(), b.chiamato());
		assertEquals(a.attesa().size(), b.attesa().size());
	}

	/** A player waits, is called, comes or does not. */
	@Test
	void aPlayerInTheQueue() {
		int waits = 0;
		double all = 0;
		for (long seed = 0; seed < 40; seed++) {
			Fila f = fila(seed, MATTINA);
			assertNull(f.prende(-1, 7.5), "it is shut");
			Posto mine = f.prende(-1, 9.4);
			assertNotNull(mine);
			assertNull(f.prende(-1, 9.41), "one number each");
			int before = f.davantiA(-1);
			double h = 9.4;
			for (; h < 13 && f.di(-1).sportello() < 0; h += 1 / 60.0) {
				f.avanza(h);
				assertTrue(f.davantiA(-1) <= before || f.di(-1).sportello() >= 0);
				before = Math.max(0, f.davantiA(-1));
			}
			assertTrue(f.di(-1).sportello() >= 0, "never called");
			waits++;
			all += (h - 9.4) * 60;
			if (seed % 2 == 0) {
				assertTrue(f.presenta(-1));
				f.avanza(h + 0.2);
				assertNotNull(f.di(-1), "the window is theirs for a while");
				f.lascia(-1);
				assertNull(f.di(-1));
			} else { // out for a coffee: it goes by, and the queue goes on
				int called = f.chiamato();
				f.avanza(h + 0.6);
				assertNull(f.di(-1));
				assertTrue(f.chiamato() > called);
			}
		}
		assertTrue(all / waits > 2 && all / waits < 55, "about " + all / waits + " minutes on average");
		Fila late = fila(3, MATTINA);
		assertFalse(late.distribuisce(13.2));
		assertNull(late.prende(-1, 13.2), "the numbers are over half an hour before");
	}

	@Test
	void onlyOneQuestion() {
		Fila f = fila(11, MATTINA);
		f.prende(-1, 8.6);
		f.avanza(8.7);
		int before = f.davantiA(-1);
		if (before >= 0) {
			Posto gone = f.faPassare(-1);
			if (gone != null) {
				assertEquals(before + 1, f.davantiA(-1));
				assertEquals(gone, f.attesa().getFirst());
			}
			Posto behind = f.attesa().stream().filter(p -> !p.giocatore() && p.numero > f.di(-1).numero).findFirst().orElse(null);
			if (behind != null) {
				int mine = f.di(-1).numero, theirs = behind.numero;
				assertTrue(f.scambia(-1, behind.chi));
				assertEquals(theirs, f.di(-1).numero);
				assertEquals(mine, f.di(behind.chi).numero);
			}
			f.davanti(-1);
			assertEquals(0, f.davantiA(-1));
			f.inFondo(-1);
			assertEquals(f.attesa().size() - 1, f.davantiA(-1));
		}
		int gets = 0;
		for (int k = 0; k < 400; k++) {
			gets += Furbi.riesce(k, 12) ? 1 : 0;
		}
		assertTrue(gets > 70 && gets < 130, "one in four gets away with it: " + gets);
	}

	/** Each letter has one day, and nobody has to wait for more than a week and a feast. */
	@Test
	void theLetterOfThePension() {
		for (char c = 'A'; c <= 'Z'; c++) {
			char letter = c;
			assertEquals(1, Pensioni.TURNI.stream().filter(t -> t.indexOf(letter) >= 0).count(), "letter " + c);
		}
		assertEquals('D', Pensioni.iniziale("D'Angelo"));
		assertEquals('E', Pensioni.iniziale("Èrrante"));
		SplittableRandom rng = new SplittableRandom(4);
		for (int k = 0; k < 300; k++) {
			String name = NameBank.surname(rng);
			long from = rng.nextInt(200);
			long next = Pensioni.prossimo(name, from);
			assertTrue(next - from <= 10, name + " waits for " + (next - from) + " days");
			assertTrue(CityCalendar.weekday(next) < 6 && !CityCalendar.holiday(next), name + " on a day it is shut");
		}
		assertTrue(Pensioni.folla(CityCalendar.CYCLE * 3 - CityCalendar.weekday(CityCalendar.CYCLE * 3)) > 1.2);
	}

	@Test
	void theCard() {
		Carte c = Carte.prima(5, 99);
		assertTrue(c.valida(5) && c.valida(30) && c.vecchia() >= 33 && c.vecchia() < 53);
		long over = c.vecchia() + 1;
		assertFalse(c.valida(over));
		assertTrue(c.rinnovabile(over));
		Carte asked = c.chiede(over, 99);
		assertTrue(asked.valida(over), "the receipt is as good as the card");
		assertFalse(asked.pronta(over));
		assertTrue(asked.pronta() - over >= 2 && CityCalendar.weekday(asked.pronta()) < 5 && !CityCalendar.holiday(asked.pronta()));
		assertEquals(8, String.valueOf(asked.pin()).length());
		Carte mine = asked.ritira(asked.pronta());
		assertEquals(10L * CityCalendar.CYCLE, mine.fino() - mine.emessa());
		assertTrue(mine.elettronica(mine.fino()) && !mine.elettronica(mine.fino() + 1) && !mine.attiva());
		assertFalse(mine.rinnovabile(mine.emessa() + 30));
		assertTrue(mine.rinnovabile(mine.fino() - 5));
		assertTrue(mine.prova(mine.meta(false) + " " + mine.meta(true)).attiva());
		Carte wrong = mine.prova("00000000").prova("1").prova("2");
		assertTrue(wrong.bloccata() && !wrong.attiva());
		assertFalse(wrong.sblocca(200, 99).bloccata());
		assertTrue(mine.certificato(Carte.FAMIGLIA, 200).ha(Carte.FAMIGLIA, 214));
		assertFalse(mine.certificato(Carte.FAMIGLIA, 200).ha(Carte.FAMIGLIA, 215));
		Carte lost = mine.persa(210);
		assertTrue(lost.emessa() < 0 && lost.rinnovabile(210) && !lost.valida(210) && lost.ha(Carte.DENUNCIA, 210));
		assertEquals(9, mine.serie(99).length());
	}

	@Test
	void theFigureOfAHousehold() {
		assertEquals(0, Conti.calcola(0, 0, 0, 0, 1));
		assertTrue(Conti.basso(Conti.calcola(400_000, 900_000, 0, 0, 1)));
		assertFalse(Conti.basso(Conti.calcola(2_600_000, 4_000_000, 0, 0, 1)));
		long before = -1;
		for (int k = 0; k < 40; k++) { // the more one has the higher, the more one is the lower
			long now = Conti.calcola(100_000L * k, 200_000L * k, 1_000_000L * k, 0, 2);
			assertTrue(now >= before && now <= Conti.calcola(100_000L * k, 200_000L * k, 1_000_000L * k, 0, 1));
			before = now;
		}
		List<Wallet.Transaction> ledger = List.of(tx(10, 150_000, "salary"), tx(20, 90_000, "savings"), tx(30, -20_000, "ticket_visita"), tx(40, -5_000, "farmacia"), tx(50, -60_000, "mortgage"), tx(-50, 999_999, "salary"));
		assertEquals(150_000, Conti.reddito(ledger, 0));
		assertEquals(25_000, Conti.salute(ledger, 0));
		assertEquals(60_000, Conti.rate(ledger, 0));
		assertEquals(Math.round(0.19 * (25_000 - 12_911) + 0.19 * 0.4 * 60_000), Conti.detrazione(25_000, 60_000));
		assertEquals(0, Conti.detrazione(12_000, 0), "under what one keeps nothing comes back");
		Conti c = Conti.NIENTE.chiede(40, 500_000).arriva(41);
		assertEquals(30, c.sconto(50));
		assertEquals(0, c.sconto(41 + 29));
		assertEquals("carta", Caf.manca(Carte.prima(0, 1), 200));
		assertEquals(Carte.FAMIGLIA, Caf.manca(Carte.prima(0, 1), 3));
		assertNull(Caf.manca(Carte.prima(0, 1).certificato(Carte.FAMIGLIA, 3).certificato(Carte.GIACENZA, 3), 3));
	}

	private static Wallet.Transaction tx(long time, long amount, String reason) {
		return new Wallet.Transaction(time, time, 0, amount, "bank", "trapani_mafia.ledger." + reason, "");
	}

	@Test
	void theTelephoneOfSomebodyOld() {
		for (long seed = 0; seed < 300; seed++) {
			Aiuto a = new Aiuto(seed);
			assertTrue(Aiuto.POSTI.contains(a.posto()));
			assertEquals("no", a.fa("sul_tetto", 0));
			assertEquals("bene", a.fa(a.posto(), 10));
			List<String> codes = a.codiciSimili();
			assertEquals(3, new HashSet<>(codes).size(), "seed " + seed + ": " + codes);
			assertTrue(codes.contains(a.codice()) && codes.stream().allMatch(s -> s.matches("\\d{6}")));
			assertEquals("scaduto", a.fa(a.codice(), 10 + Aiuto.SCADE + 1));
			assertEquals("bene", a.fa(a.codice(), 10 + Aiuto.SCADE + 40));
			assertEquals(4, new HashSet<>(a.tasti()).size());
			assertEquals("no", a.fa("partner", 0));
			assertEquals("bene", a.fa("avanti", 0));
			assertEquals("no", a.fa("leggo", 0), "a number is never read out");
			assertEquals("bene", a.fa(seed % 2 == 0 ? "riattacca" : "richiami", 0));
			assertTrue(a.finito());
		}
	}

	@Test
	void theOldDriver() {
		assertEquals(5, Rinnovo.anni(64));
		assertEquals(3, Rinnovo.anni(74));
		assertEquals(2, Rinnovo.anni(83));
		int due = 0, right = 0, all = 0;
		for (int k = 0; k < 2_000; k++) {
			UUID who = new UUID(k * 7_919L, k);
			due += Rinnovo.scade(who, 75, 40) ? 1 : 0;
			assertFalse(Rinnovo.scade(who, 60, 40));
			Rinnovo.Prova t = new Rinnovo.Prova(who, "Nino", k);
			for (int n = 0; n < Rinnovo.LETTERE; n++) {
				assertEquals(t.vede(n), t.dice(n) == t.vera(n), "what they do not see they say wrong");
				right += t.vede(n) ? 1 : 0;
				all++;
				t.risponde(t.dice(n) == t.vera(n));
			}
			assertTrue(t.finita() && t.giusti == Rinnovo.LETTERE);
		}
		assertTrue(due > 50 && due < 170, due + " of two thousand fall due in four days");
		assertTrue(right > all * 0.45 && right < all * 0.8);
	}

	@Test
	void theSheetOfWhoLooksForWork() {
		int called = 0;
		for (long seed = 0; seed < 500; seed++) {
			Curriculum c = new Curriculum(seed);
			List<String> all = c.frasi();
			assertEquals(5, new HashSet<>(all).size(), seed + ": " + all);
			assertEquals(3, all.stream().filter(f -> f.startsWith("b")).count());
			all.stream().filter(f -> f.startsWith("b")).forEach(c::tocca);
			assertTrue(c.pieno() && c.chiamano());
			c.tocca(all.stream().filter(f -> f.startsWith("v")).findFirst().orElseThrow());
			assertEquals(3, c.buone(), "a fourth does not fit");
			c.tocca(all.stream().filter(f -> f.startsWith("b")).findFirst().orElseThrow());
			c.tocca(all.stream().filter(f -> f.startsWith("v")).findFirst().orElseThrow());
			called += c.chiamano() ? 1 : 0;
		}
		assertTrue(called > 190 && called < 310, "with two good ones, half the times: " + called);
	}

	@Test
	void theCompetition() {
		for (long year = 0; year < 40; year++) {
			long day = Concorso.giorno(year * CityCalendar.CYCLE);
			assertTrue(CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && Conti.annoDi(day) == year);
			double[] others = Concorso.altri(year);
			assertEquals(118, others.length);
			for (int k = 1; k < others.length; k++) {
				assertTrue(others[k] <= others[k - 1]);
			}
			assertEquals(1, Concorso.posto(30, year), "with everything right one is first");
			assertTrue(Concorso.posto(18, year) > 30);
			long fit = java.util.Arrays.stream(others).filter(o -> o >= Concorso.IDONEO).count();
			assertTrue(fit > 8 && fit < 50, fit + " are fit");
			UUID who = new UUID(year, 5);
			int[] q = Concorso.domande(who, year);
			assertEquals(Concorso.domande(), java.util.Arrays.stream(q).distinct().count());
			for (int one : q) {
				assertEquals(3, java.util.Arrays.stream(Concorso.risposte(who, year, one)).sum());
			}
		}
		Concorso c = Concorso.NIENTE.iscrive(2).sostiene(2, 10);
		assertFalse(c.assunto());
		assertTrue(c.sa(90).assunto());
		assertFalse(Concorso.NIENTE.iscrive(2).sostiene(2, 7).sa(90).assunto());
	}

	/** What is wrong with a paper can be seen on it, and only that. */
	@Test
	void thePapersOnTheDesk() {
		Map<Caso.Errore, Integer> seen = new java.util.EnumMap<>(Caso.Errore.class);
		for (long seed = 0; seed < 200; seed++) {
			for (int n = 0; n < 8; n++) {
				Caso c = Caso.di(seed, n);
				seen.merge(c.errore(), 1, Integer::sum);
				assertEquals(c.errore() != Caso.Errore.FIRMA, c.firma());
				assertEquals(c.errore() != Caso.Errore.BOLLO, c.bollo());
				assertEquals(c.errore() != Caso.Errore.NOME, c.nome().equals(c.altro()));
				assertEquals(c.errore() == Caso.Errore.SCADUTO, c.giorni() < 0);
				assertEquals(c.errore() == Caso.Errore.SPORTELLO, c.pratica() >= Caso.PRATICHE);
			}
		}
		assertEquals(6, seen.size());
		assertTrue(seen.get(Caso.Errore.NESSUNO) > 500 && seen.get(Caso.Errore.NESSUNO) < 720, "two in five have everything: " + seen);
	}

	/** Every sheet has all its words, and goes to tools/preview_foglio.py. */
	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> shown = new LinkedHashMap<>();
		Carte paper = Carte.prima(0, 7), asked = paper.chiede(60, 7), card = asked.ritira(63);
		shown.put("carte_vecchia", MieCarte.scritta(paper, 60, "Ninfa").pagina("carte"));
		shown.put("carte_ricevuta", MieCarte.scritta(asked, 61, "Ninfa").pagina("carte"));
		shown.put("carte_da_attivare", MieCarte.scritta(card.certificato(Carte.GIACENZA, 64), 64, "Ninfa").pagina("carte"));
		shown.put("carte_attiva", MieCarte.scritta(card.prova(card.meta(false) + card.meta(true)).certificato(Carte.FAMIGLIA, 64), 64, "Ninfa").pagina("carte"));
		shown.put("carte_bloccata", MieCarte.scritta(card.prova("1").prova("2").prova("3"), 64, "Ninfa").pagina("carte"));
		shown.put("anagrafe", Anagrafe.ingresso(paper, 60, true, w -> {
		}));
		shown.put("anagrafe_pronta", Anagrafe.ingresso(asked, 64, false, w -> {
		}));
		shown.put("impronte", Anagrafe.impronte(0, 0));
		shown.put("impronte_no", Anagrafe.impronte(1, 2));
		shown.put("turni", AllaPosta.turni(35));
		shown.put("caf", Caf.ingresso(Conti.NIENTE, paper.certificato(Carte.FAMIGLIA, 40), 40, 4_300));
		shown.put("caf_fatto", Caf.ingresso(Conti.NIENTE.chiede(40, 500_000).arriva(41).dichiara(41, 3_000), card, 70, 0));
		shown.put("impiego", Impiego.ingresso());
		Curriculum c = new Curriculum(5);
		c.frasi().stream().limit(3).forEach(c::tocca);
		shown.put("curriculum", Impiego.foglio(c, "Giusy Barraco", 31));
		for (int k = 0; k < 4; k++) {
			Aiuto a = new Aiuto(k * 31L);
			a.passo = k;
			a.manda(0);
			shown.put("nipote_" + k, Nipote.pagina(a, "Vita", k == 1 ? "1.scaduto" : k == 3 ? "3.no" : null, 5));
		}
		Rinnovo.Prova t = new Rinnovo.Prova(new UUID(1, 2), "Mastru Nino", 8);
		shown.put("rinnovo", Rinnovo.pagina(t));
		while (!t.finita()) {
			t.risponde(true);
		}
		shown.put("rinnovo_fine", Rinnovo.pagina(t));
		UUID who = new UUID(3, 4);
		for (int n = 0; n < Concorso.domande(); n++) {
			shown.put("concorso_" + n, InAula.domanda(who, 1, n, n == 0 ? null : n % 2 == 0));
		}
		shown.put("concorso_vinto", InAula.lista(Concorso.NIENTE.iscrive(1).sostiene(1, 10).sa(40), "Ninfa"));
		shown.put("concorso_no", InAula.lista(Concorso.NIENTE.iscrive(1).sostiene(1, 6).sa(40), "Ninfa"));
		for (int n = 0; n < 8; n++) {
			shown.put("vetro_" + n, Caso.di(12, n).pagina(n, 8, "12/4", "3/5", n == 0 ? null : "trapani_mafia.vetro.giusto"));
		}
		for (Map.Entry<String, Pagina> e : shown.entrySet()) {
			assertFalse(e.getValue().voci().isEmpty(), e.getKey());
			assertTrue(e.getValue().voci().size() <= Pagina.MASSIMO, e.getKey());
			e.getValue().voci().forEach(v -> assertTrue(v.azione().length() <= 64, e.getKey() + ": " + v.azione()));
		}
		PagineScritte.scrive("quotidiano_sportelli", shown);
	}

	/** Words that are chosen by a number: they are all there, in the three languages. */
	@Test
	void theWordsChosenByANumber() throws Exception {
		List<String> keys = new ArrayList<>();
		for (String office : List.of("anagrafe", "posta", "caf", "impiego")) {
			keys.add("uffici.nome." + office);
			for (int k = 0; k < Uffici.PRATICHE; k++) {
				keys.add("fila.pratica." + office + "." + k);
				keys.add("fila.aspetta." + k);
			}
		}
		for (int k = 0; k < Concorso.BANCA; k++) {
			keys.add("concorso.domanda." + k);
			for (int j = 0; j < 3; j++) {
				keys.add("concorso.domanda." + k + "." + j);
			}
		}
		for (int k = 0; k < Curriculum.BUONE; k++) {
			keys.add("impiego.frase.b" + k);
			keys.add("impiego.frase.v" + k);
		}
		for (int k = 0; k < Caso.PRATICHE + Caso.ALTROVE; k++) {
			keys.add("vetro.pratica." + k);
		}
		for (Caso.Errore e : Caso.Errore.values()) {
			keys.add("vetro.tasto." + e.key());
			keys.add("vetro.sbagliato." + e.key());
		}
		for (int k = 0; k < 4; k++) {
			keys.addAll(List.of("fila.furbo.chiede." + k, "cabina." + k, "cabina.fatto." + k, "pensione.grazie." + k));
		}
		for (int k = 0; k < 3; k++) {
			keys.addAll(List.of("pensione.chiama." + k, "pensione.strada." + k, "pensione.gentile." + k, "nipote.serve." + k, "nipote.grazie." + k, "accertamento.vuoto." + k, "impiego.chiede." + k));
		}
		for (String how : List.of("no", "112", "si")) {
			keys.addAll(List.of("pensione.gentile." + how, "pensione.gentile." + how + ".dice", "pensione.gentile." + how + ".fine"));
		}
		for (String how : List.of("occhiali", "bus", "bene")) {
			keys.addAll(List.of("rinnovo.consiglio." + how, "rinnovo.dice." + how));
		}
		for (String end : List.of("rinnovata", "occhiali", "bus", "limitata")) {
			keys.add("rinnovo.sms." + end);
		}
		for (int s = 0; s < Aiuto.PASSI; s++) {
			keys.addAll(List.of("nipote.dice." + s + ".0", "nipote.dice." + s + ".1", "nipote.esito." + s + ".no"));
		}
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			var all = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("src/features/quotidiano/main/lang/" + lang + ".json"))).getAsJsonObject();
			for (String k : keys) {
				assertTrue(all.has("trapani_mafia." + k), lang + " has no " + k);
			}
		}
	}
}
