package it.trapanimafia.provincia.impresa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpresaTest {
	private static Impresa aperta(Forma f, long day, int who) {
		Impresa i = Impresa.nuova("x" + who, "Conserve Pina", f, "paceco", day);
		int n = 0;
		while (!i.attiva()) {
			assertTrue(i.presenta(day + n));
			assertFalse(i.presenta(day + n), "one paper at a time");
			i.fino(day + ++n);
			assertTrue(n < 9);
		}
		assertEquals(Impresa.PASSI.length, n);
		return i;
	}

	/** Two years of a workshop, by shape and by how many work there: nobody idle gets rich, who works with care lives by it. */
	@Test
	void whoWorksAndWhoDoesNot() {
		for (Forma f : Forma.values()) {
			for (int hands = 0; hands <= Impresa.DIPENDENTI; hands++) {
				double left = 0;
				int closed = 0, runs = 60;
				for (int who = 0; who < runs; who++) {
					Impresa i = aperta(f, 28, who);
					long own = 200_000;
					i.cassa += own;
					i.laboratorio = true;
					i.dipendenti = hands;
					i.studio = true;
					long end = i.giorno + 2 * Impresa.ANNO;
					for (long d = i.giorno + 1; d <= end; d++) {
						if (i.attiva() && hands > 0 && i.ortaggi < 300 && i.cassa > 300 * Forma.cents("ortaggio")) {
							long cost = 300 * Forma.cents("ortaggio");
							i.cassa -= cost;
							i.costi += cost;
							i.ortaggi += 300;
						}
						if (i.pulizia < 60) {
							i.pulizia = 100;
						}
						i.fino(d);
						assertTrue(i.cassa >= 0 && i.ortaggi >= 0 && i.barattoli >= 0);
					}
					closed += i.attiva() ? 0 : 1;
					left += (i.cassa - own - f.capitale()) / 100.0 / runs;
				}
				System.out.printf("  %s con %d: %.0f euro in due anni, %d chiuse su %d%n", f.id(), hands, left, closed, runs);
				if (hands >= 2) {
					assertTrue(left > 0 && closed <= runs / 10, f + " " + hands);
				} else if (hands == 0) {
					assertTrue(left < 0);
				}
			}
		}
	}

	@Test
	void whenItDoesNotHold() {
		for (Forma f : Forma.values()) {
			Impresa i = aperta(f, 28, 1);
			long most = i.fido();
			i.presta(most);
			assertTrue(most > 0 && i.prestito > most && i.fido() == 0, "one loan at a time");
			i.cassa = 0;
			i.laboratorio = true;
			i.dipendenti = 3;
			int days = 0;
			while (i.attiva() && days < 60) {
				i.fino(i.giorno + 1);
				days++;
			}
			assertTrue(days >= Impresa.FINE && days < 40, f + " " + days);
			assertTrue(i.notizie.indexOf("diffida") < i.notizie.indexOf("sospesa") && i.notizie.contains("liquidata") && i.notizie.contains("dimissioni"));
			assertEquals(f == Forma.INDIVIDUALE, i.residuo() > 0, f + ": who answers with their own money");
		}
		Impresa i = aperta(Forma.SRL, 28, 2); // the order of who is paid
		i.cassa = 5_000;
		i.debiti = new long[] {3_000, 4_000, 1_000, 1_000};
		i.liquida(40);
		assertEquals(0, i.debiti[0]);
		assertEquals(2_000, i.debiti[1]);
		assertEquals(1_000, i.debiti[2]);
	}

	@Test
	void theTaxes() {
		long in = 2_000_000;
		assertEquals(Math.round(in * 0.4 * 0.29), Impresa.tasse(false, in, 0, 0));
		assertTrue(Impresa.tasse(false, in, 0, 5) > Impresa.tasse(false, in, 0, 4), "the first five years cost less");
		assertEquals(0, Impresa.tasse(true, 100, 200, 0));
		Impresa i = aperta(Forma.INDIVIDUALE, 28, 3);
		i.incassa(Forma.cents("forfettario_soglia") + 100);
		i.fino(i.aperta + Impresa.ANNO);
		assertTrue(i.ordinario && i.scadenze.size() == 2, "over the line the next year is an ordinary one");
		long till = i.cassa, due = i.scadenze.getFirst().importo + i.scadenze.getLast().importo;
		assertEquals(till - due, i.prelevabile());
		assertEquals(-1, i.chiude(i.giorno), "not before the taxes");
		i.fino(i.giorno + 13);
		assertTrue(i.scadenze.isEmpty() && i.cassa == till - due);
		assertTrue(i.chiude(i.giorno) >= 0);
		assertFalse(i.attiva());
		var gson = new com.google.gson.Gson();
		assertEquals(i.cessata, gson.fromJson(gson.toJson(i), Impresa.class).cessata);
	}

	@Test
	void papersInADrawerCostNothing() {
		for (Forma f : Forma.values()) {
			Impresa i = aperta(f, 28, 4);
			i.fino(i.giorno + 3L * Impresa.ANNO);
			assertTrue(i.attiva() && i.debito() == 0 && i.cassa == f.capitale(), f + ": an enterprise that has not begun does not fail by itself");
		}
	}

	@Test
	void thePage() throws java.io.IOException {
		java.util.Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		out.put("impresa_nuova", legge(PaginaImpresa.di(null, 50_000, 0, 30)));
		for (Forma f : Forma.values()) {
			Impresa i = Impresa.nuova("x", "Conserve Pina", f, "paceco", 28);
			for (long day = 28; !i.attiva(); day++) {
				i.fino(day);
				legge(PaginaImpresa.di(i, 0, 0, day));
				i.presenta(day);
				legge(PaginaImpresa.di(i, 0, 0, day));
			}
			legge(PaginaImpresa.di(i, 0, 5, i.giorno));
			i.cassa = 180_000;
			i.laboratorio = true;
			i.dipendenti = 2;
			i.ortaggi = 600;
			i.presta(i.fido());
			for (int d = 0; d < 80; d++) {
				i.fino(i.giorno + 1);
				i.studio = d % 9 == 0;
				i.ortaggi += d < 30 ? 100 : 0;
				var page = legge(PaginaImpresa.di(i, 0, 40, i.giorno));
				if (f == Forma.INDIVIDUALE && d == 14) {
					out.put("impresa_libri", page);
				}
			}
		}
		for (String one : new String[] {"passo", "aperta", "dimissioni", "ispezione_bene", "ispezione_cosi", "ispezione_richiamo", "ispezione_multa", "diffida", "sospesa", "liquidata", "errore", "anno", "ordinario", "richiamo"}) {
			it.trapanimafia.realestate.compra.PagineScritte.testo(PaginaImpresa.t("sms." + one, "x"));
		}
		it.trapanimafia.realestate.compra.PagineScritte.scrive("impresa", out);
	}

	private static it.trapanimafia.realestate.compra.Pagina legge(it.trapanimafia.realestate.compra.Pagina page) {
		page.voci().forEach(v -> {
			it.trapanimafia.realestate.compra.PagineScritte.testo(v.testo());
			it.trapanimafia.realestate.compra.PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64);
		});
		return page;
	}

	/** Borrowing, emptying the till and letting it fail must not make anybody rich. */
	@Test
	void theBanksMoneyIsNotAProfit() {
		for (Forma f : Forma.values()) {
			Impresa i = aperta(f, 28, 5);
			long before = i.prelevabile();
			i.presta(i.fido());
			assertTrue(i.prelevabile() <= before, f + ": the loan cannot be taken home");
			i.incassa(1_000_000);
			assertTrue(i.prelevabile() < before + 1_000_000, f + ": the taxes on it stay in the till");
			assertTrue(i.cassa - i.prelevabile() >= i.prestito, f.id());
		}
	}

	/** In every town with gardens the workshop finds a place, and never on one of them. */
	@Test
	void theWorkshopLeavesTheGardensAlone() {
		int towns = 0, placed = 0;
		for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
			var plots = it.trapanimafia.provincia.orto.Lotti.di(c);
			if (plots.isEmpty()) {
				continue;
			}
			towns++;
			it.trapanimafia.world.CityRepository.at(plots.getFirst()[0], plots.getFirst()[1]);
			var lab = Laboratorio.di(c.id());
			placed += lab.others().size() > 5 ? 1 : 0;
			for (int[] plot : plots) {
				assertFalse(Laboratorio.libero(c.id(), plot[0] + 4, plot[1] + 4), c.id());
				assertFalse(Laboratorio.libero(c.id(), plot[0], plot[1]), c.id());
			}
		}
		System.out.printf("  laboratorio: posto in %d paesi su %d%n", placed, towns);
		assertTrue(placed >= towns - 1);
	}
}
