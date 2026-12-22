package it.trapanimafia.realestate.compra;

import it.trapanimafia.realestate.Mortgage;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Documento;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Buying a home (phase 21): the sheet, the papers, the bargaining, the taxes, the tricks. */
class CompraTest {
	private static Immobile home(int n) {
		return Immobile.di("lot/" + n * 7919L + "/" + n % 4, 60 + n % 90, 400_000 + n % 13 * 40_000, 1 + n % 5, n % 3 == 0, 30);
	}

	@Test
	void everySheetIsWhole() {
		Map<Raggiro, Integer> tricks = new EnumMap<>(Raggiro.class);
		double all = 0;
		int honest = 0;
		for (int n = 0; n < 4_000; n++) {
			Immobile h = home(n);
			assertEquals(h, home(n), "the same home, the same sheet");
			assertTrue(h.minimo() <= h.prezzo() && h.prezzo() > 0 && h.classe() >= 'A' && h.classe() <= 'G', h.toString());
			tricks.merge(h.raggiro(), 1, Integer::sum);
			if (h.raggiro() == Raggiro.NESSUNO) {
				assertTrue(h.segnali().isEmpty(), "nobody honest is accused");
				all += h.prezzo() / (400_000.0 + n % 13 * 40_000);
				honest++;
			} else {
				assertTrue(h.segnali().size() >= 2, "at least two things to notice: " + h);
				assertTrue(h.raggiro() == Raggiro.FANTASMA || h.raggiro().carta != null, "and one that finds it out");
			}
		}
		System.out.println("  raggiri su 4000: " + tricks + ", prezzo medio " + all / honest + " volte quello di prima");
		assertTrue(all / honest > 0.75 && all / honest < 1.1, "the prices are about those of before: " + all / honest);
		assertTrue(tricks.get(Raggiro.FANTASMA) > 100 && tricks.get(Raggiro.NESSUNO) > 3_300);
	}

	@Test
	void everyFaultIsFound() {
		for (Difetto d : Difetto.values()) {
			assertTrue(d.carta != null || d.sconto > 0, d + " is seen or shown by a paper");
		}
		for (int n = 0; n < 500; n++) {
			Immobile h = home(n);
			int found = h.visibili().size();
			for (Documento paper : Documento.values()) {
				found += h.mostra(paper).size();
			}
			assertEquals(h.difetti().size(), found);
		}
	}

	@Test
	void theBargaining() {
		int less = 0, all = 0;
		for (int n = 0; n < 2_000; n++) {
			Immobile h = home(n);
			assertEquals(Trattativa.Esito.ACCETTA, Trattativa.risponde(h, h.prezzo(), List.of(), 0).esito());
			for (int pct : Trattativa.OFFERTE) {
				long offer = h.prezzo() * pct / 100;
				Trattativa.Risposta r = Trattativa.risponde(h, offer, List.of(), 0);
				assertTrue(r.esito() != Trattativa.Esito.ACCETTA || offer >= Trattativa.minimo(h, List.of()), "never under the least");
				assertTrue(r.prezzo() <= h.prezzo() && r.prezzo() >= Math.min(offer, Trattativa.minimo(h, List.of())));
			}
			long blind = Trattativa.minimo(h, List.of()), seen = Trattativa.minimo(h, h.difetti());
			assertTrue(seen <= blind, "who has looked pays less");
			less += seen < blind ? 1 : 0;
			all++;
		}
		assertTrue(less > all / 3, less + " of " + all);
	}

	@Test
	void theTaxesAndTheBank() {
		assertEquals(20_000, Imposte.di(1_000_000, true, false).registro(), "two in a hundred for the first home");
		assertEquals(90_000, Imposte.di(1_000_000, false, false).registro(), "nine for another");
		assertEquals(Imposte.MINIMA, Imposte.di(100_000, true, false).registro(), "but not less than the least");
		assertTrue(Imposte.di(1_000_000, true, true).totale() < 100_000);
		Mortgage.Terms full = Mortgage.of(1_000_000, 1_000_000), poor = Mortgage.of(1_000_000, 800_000);
		assertEquals(200_000, full.downCents());
		assertEquals(360_000, poor.downCents(), "where the surveyor says less one puts more");
		assertTrue(poor.instalmentCents() < full.instalmentCents());
	}
}
