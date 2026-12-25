package it.trapanimafia.provincia.vendita;

import it.trapanimafia.provincia.BancoMercato;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.vendita.Domanda.Genere;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Selling what one grows: the price and the demand, the notebook, the stand at the gate, the market of a town (phase 25 [IT-28, IT-29, IT-30, IT-53]). */
class VendereTest {
	private static final String TOMATO = "trapani_mafia:pomodori", OIL = "trapani_mafia:olio_nuovo", ORANGE = "trapani_mafia:arance", JAM = "trapani_mafia:marmellata_arance";

	@Test
	void whoAsksLessSellsMore() {
		assertEquals(Genere.VERDURA, Domanda.di(TOMATO));
		assertEquals(Genere.OLIO_VINO, Domanda.di(OIL));
		assertEquals(Genere.ALTRO, Domanda.di("trapani_mafia:coppola"));
		for (Genere g : Genere.values()) {
			assertTrue(Domanda.prezzo(g, 60) > Domanda.prezzo(g, 100) && Domanda.prezzo(g, 100) > Domanda.prezzo(g, 140), g.id());
			assertEquals(1, Domanda.prezzo(g, 100), 1e-9);
			assertTrue(Domanda.voglia(g, 7, 12, false) < Domanda.voglia(g, 7, 0, false) && Domanda.voglia(g, 7, 0, true) > Domanda.voglia(g, 7, 0, false));
		}
		assertTrue(Domanda.voglia(Genere.FRUTTA, 7, 0, false) > Domanda.voglia(Genere.FRUTTA, 1, 0, false), "melons in July");
		assertTrue(Domanda.voglia(Genere.DOLCI, 12, 0, false) > Domanda.voglia(Genere.DOLCI, 7, 0, false), "torrone at Christmas");
		// the band
		int pct = 100;
		for (int k = 0; k < 20; k++) {
			pct = Domanda.passo(pct, true);
		}
		assertEquals(100 + Tabella.intero("vendita.banda"), pct);
		for (int k = 0; k < 20; k++) {
			pct = Domanda.passo(pct, false);
		}
		assertEquals(100 - Tabella.intero("vendita.banda"), pct);
	}

	@Test
	void theLargerPartHasToBeOnesOwn() {
		Registro r = new Registro();
		r.produce(TOMATO, 20);
		assertEquals(20, r.vende(TOMATO, 20, 50, 10));
		assertEquals(100, r.quota());
		assertEquals("bene", r.controlla(10, false));
		assertEquals(0, r.vende("trapani_mafia:capperi", 10, 500, 10)); // bought in Pantelleria
		assertTrue(r.quota() < Tabella.intero("vendita.prevalenza"));
		assertEquals("commerciante", r.controlla(10, true));
		assertEquals("richiamo", r.controlla(10, false));
		assertEquals("multa", r.controlla(17, false));
		assertEquals("fermo", r.controlla(24, false));
		assertTrue(r.fermo(25) && !r.fermo(24 + Tabella.intero("vendita.fermo_giorni")));
		// a new year, a new ledger; and after a year without trouble the warnings are forgotten
		r.giorno(28);
		assertEquals(0, r.propri + r.altrui);
		assertTrue(r.scorsoAltrui > 0);
		r.giorno(60);
		assertEquals(0, r.richiami);
		// what goes on a stand is not in the bag any more
		r.produce(ORANGE, 30);
		r.sposta(ORANGE, -30);
		assertEquals(0, r.ho(ORANGE));
		r.sposta(ORANGE, 12);
		assertEquals(12, r.ho(ORANGE));
	}

	private static long vale(String item) {
		return Math.max(1, Math.round(BancoMercato.prezzo(item, "salemi", 0) * 0.92));
	}

	private static Banchetto prova(int pct, boolean fill) {
		Banchetto b = Banchetto.nuovo("a", "Pina", "salemi", 0);
		for (long d = 1; d <= 28; d++) {
			for (String item : List.of(TOMATO, ORANGE, OIL, JAM)) {
				if (fill || d == 1) {
					b.mette(item, 48);
				}
				b.prezzi.put(item, pct);
			}
			b.fino(d, VendereTest::vale);
		}
		return b;
	}

	@Test
	void theStandAtTheGate() {
		Banchetto fair = prova(100, true), cheap = prova(60, true), dear = prova(140, true), once = prova(100, false);
		System.out.println("banchetto, un anno: giusto " + fair.cassetta / 100 + " euro (" + fair.presi + " pezzi, " + fair.nonPagati + " non pagati), a poco " + cheap.cassetta / 100 + " (" + cheap.presi + "), caro " + dear.cassetta / 100 + " (" + dear.presi
				+ "), rifornito una volta " + once.cassetta / 100 + " (" + once.presi + ")");
		assertTrue(cheap.presi > fair.presi && fair.presi > dear.presi);
		assertTrue(fair.cassetta > 15_000 && fair.cassetta < 250_000, "" + fair.cassetta);
		assertTrue(once.cassetta < fair.cassetta / 2);
		assertTrue(fair.nonPagati > 0 && fair.nonPagati < fair.presi / 10, "people are honest, nearly always");
		assertTrue(fair.noto > 70 && once.noto < fair.noto);
		// the boxes of Saturday: the families grow as long as there is something for all, and who finds none does not come back
		Banchetto s = Banchetto.nuovo("b", "Vito", "salemi", 0);
		s.cassette = true;
		s.famiglie = 1;
		for (long d = 1; d <= 40; d++) {
			for (String item : List.of(TOMATO, ORANGE, JAM)) {
				s.mette(item, 48);
			}
			s.fino(d, VendereTest::vale);
		}
		assertTrue(s.famiglie >= 5 && s.deluse == 0 && s.consegnate > 3, s.famiglie + " " + s.consegnate);
		s.merce.clear();
		s.fino(47, VendereTest::vale);
		assertTrue(s.famiglie == 0 && s.deluse > 3);
		// the kinds and the pieces have an end, and the look follows
		Banchetto b = Banchetto.nuovo("a", "Pina", "vita", 5);
		assertEquals("banchetto_podere_0", b.pezzo());
		assertEquals(48, b.mette(TOMATO, 60));
		for (String one : List.of("limoni", "fichi", "nespole", "melograni", "gelsi")) {
			assertEquals(48, b.mette("trapani_mafia:" + one, 99));
		}
		assertEquals(0, b.mette(OIL, 1));
		assertEquals("banchetto_podere_3", b.pezzo());
		assertTrue(b.prende(TOMATO, 48) && !b.prende(TOMATO, 1));
		// the same days give the same sales, whoever looks and whenever
		Banchetto x = prova(100, false), y = Banchetto.nuovo("a", "Pina", "salemi", 0);
		for (String item : List.of(TOMATO, ORANGE, OIL, JAM)) {
			y.mette(item, 48);
			y.prezzi.put(item, 100);
		}
		y.fino(28, VendereTest::vale);
		assertEquals(x.cassetta, y.cassetta);
	}

	@Test
	void theShopsKeepAnEyeOnWhoSells() {
		MercatoLocale m = new MercatoLocale();
		assertEquals(1, m.negozi("vita", Genere.VERDURA));
		List<MercatoLocale.Fatto> news = new java.util.ArrayList<>();
		for (long d = 0; d < 28; d++) {
			m.vende("vita", "a", Genere.VERDURA, 6_000, 60);
			m.vende("trapani", "a", Genere.VERDURA, 6_000, 60);
			news.addAll(m.fino(d));
		}
		System.out.println("quota di Vita " + Math.round(m.quota("vita", Genere.VERDURA) * 100) + "%, negozi " + m.negozi("vita", Genere.VERDURA) + "; Trapani " + Math.round(m.quota("trapani", Genere.VERDURA) * 100) + "%, negozi " + m.negozi("trapani", Genere.VERDURA) + "; " + news);
		assertTrue(m.quota("vita", Genere.VERDURA) > 0.4 && m.quota("trapani", Genere.VERDURA) < 0.3);
		assertTrue(m.negozi("vita", Genere.VERDURA) < m.negozi("trapani", Genere.VERDURA) && m.negozi("vita", Genere.VERDURA) >= 0.8);
		assertEquals(1, m.negozi("vita", Genere.DOLCI));
		assertTrue(news.stream().anyMatch(f -> f.che().equals("protesta") && f.comune().equals("vita")));
		assertTrue(news.stream().anyMatch(f -> f.che().equals("invito") && f.comune().equals("vita")) && news.stream().noneMatch(f -> f.comune().equals("trapani") && f.che().equals("invito")));
		assertTrue(m.invito("vita", 27) > 27 && m.invito("trapani", 27) < 0);
		// who sells dear lets the shops raise a little; and what one does not do any more is forgotten
		MercatoLocale dear = new MercatoLocale();
		for (long d = 0; d < 20; d++) {
			dear.vende("vita", "a", Genere.FRUTTA, 6_000, 140);
			dear.fino(d);
		}
		assertTrue(dear.negozi("vita", Genere.FRUTTA) > 1 && dear.negozi("vita", Genere.FRUTTA) <= 1.06);
		dear.fino(80);
		assertEquals(1, dear.negozi("vita", Genere.FRUTTA));
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Registro good = new Registro(), bad = new Registro();
		good.produce(TOMATO, 60);
		good.produce(JAM, 9);
		good.vende(TOMATO, 24, 60, 40);
		good.vende("trapani_mafia:capperi", 1, 520, 40);
		bad.produce(TOMATO, 3);
		bad.vende(TOMATO, 3, 60, 40);
		bad.vende("trapani_mafia:capperi", 9, 520, 40);
		bad.controlla(40, false);
		List<PaginaVendita.Riga> goods = List.of(new PaginaVendita.Riga(TOMATO, 36, 24, 36, 54, 90, PaginaVendita.voglia(TOMATO, 90, 40)), new PaginaVendita.Riga("trapani_mafia:capperi", 12, 1, 0, 912, 140, PaginaVendita.voglia("trapani_mafia:capperi", 140, 40)));
		out.put("banco", PaginaVendita.banco("salemi", goods, 2_348, 25, good, false, true, 4, -1));
		out.put("banco_male", PaginaVendita.banco("vita", List.of(), 0, 0, bad, false, true, 2, 9));
		out.put("quaderno", PaginaVendita.quaderno(good, false, 40));
		out.put("quaderno_male", PaginaVendita.quaderno(bad, false, 40));
		Banchetto b = prova(100, true);
		b.mette(TOMATO, 48);
		List<PaginaVendita.Riga> stand = b.merce.entrySet().stream().map(e -> new PaginaVendita.Riga(e.getKey(), e.getValue(), 0, e.getValue(), vale(e.getKey()), 100, PaginaVendita.voglia(e.getKey(), 100, 40))).toList();
		out.put("banchetto", PaginaVendita.banchetto(b, stand, 14, PaginaVendita.t("al_podere", "Salemi"), true));
		out.put("passante", PaginaVendita.passante(b, stand));
		MercatoLocale m = new MercatoLocale();
		for (long d = 0; d < 20; d++) {
			m.vende("vita", "a", Genere.VERDURA, 6_000, 60);
			m.vende("vita", "b", Genere.VERDURA, 2_000, 100);
			m.vende("vita", "a", Genere.DISPENSA, 900, 110);
			m.vende("salemi", "a", Genere.OLIO_VINO, 3_000, 100);
			m.fino(d);
		}
		out.put("quote", PaginaVendita.quote(m, "a", "", 20));
		out.put("quote_vita", PaginaVendita.quote(m, "a", "vita", 20));
		out.values().forEach(p -> assertTrue(p.voci().size() > 3 && p.voci().size() < Pagina.MASSIMO));
		PagineScritte.scrive("vendere", out);
	}
}
