package it.trapanimafia.provincia.corallo;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Jewels to measure, and the work the coral worker passes on (phase 25 [IT-45]). */
class OrdineTest {
	@Test
	void aJewelWithAName() {
		for (String thing : Ordine.COSE) {
			for (long day = 0; day < 56; day++) {
				Ordine o = new Ordine();
				long now = o.ordina(thing, "x", "Rosa Marino", day);
				assertEquals(Ordine.prezzo(thing), now + o.saldo());
				assertTrue(o.pronto >= day + 3 && o.pronto <= day + 8, thing + " " + day + " -> " + o.pronto);
				assertFalse(it.trapanimafia.core.CityCalendar.weekday(o.pronto) == 6, "the shop is shut on Sundays");
				o.ritirato();
				assertEquals(0, o.saldo());
			}
		}
	}

	@Test
	void workForAGoodHand() {
		Ordine o = new Ordine();
		o.mano = 1;
		assertFalse(o.offre(10), "a crooked one is not enough");
		o.mano = 2;
		Set<String> asked = new HashSet<>();
		int taken = 0;
		long earned = 0;
		for (long day = 1; day <= 112; day++) {
			if (day == 56) {
				o.mano = 3;
			}
			assertFalse(o.scaduto(day) && day < 100);
			if (o.offre(day)) {
				String what = o.occasione(day, 77);
				asked.add(what);
				assertTrue(o.mano >= Ordine.serve(what), "he does not ask for what one has never made");
				o.prende("Rosa Marino", what, day);
				taken++;
				assertFalse(o.offre(day));
				assertEquals(0, o.consegna(1, day));
				long pay = o.consegna(3, day + 2);
				assertTrue(pay > 0);
				earned += pay;
			}
		}
		System.out.println("corallo: " + taken + " lavori in quattro anni, " + earned / 100 + " euro, occasioni " + asked);
		assertTrue(taken >= 24 && taken <= 29 && asked.size() >= 5);
		assertEquals(taken, o.consegnati);
		o.prende("Rosa Marino", "laurea", 200);
		assertEquals(0, o.consegna(3, 207), "too late");
		assertTrue(o.scaduto(207));
		assertFalse(o.scaduto(208));
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (String thing : Ordine.COSE) {
			out.put(thing, PaginaCorallo.di(new Ordine(), thing, thing.startsWith("spilla") ? "" : "Rosa Marino", 10));
		}
		Ordine o = new Ordine();
		o.ordina("orecchini_corallo", "x", "Rosa Marino", 10);
		o.mano = 3;
		o.prende("Nino Cusenza", "nozze_oro", 11);
		o.consegnati = 4;
		out.put("ordinato", PaginaCorallo.di(o, "spilla_corallo", "", 12));
		out.put("pronto", PaginaCorallo.di(o, "spilla_corallo", "", 14));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		}));
		for (String what : Ordine.OCCASIONI) {
			assertFalse(PagineScritte.testo(PaginaCorallo.t("occasione." + what)).contains("corallo_ordini"));
		}
		PagineScritte.scrive("corallo", out);
	}
}
