package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Conferimento;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.Frantoio;
import it.trapanimafia.provincia.podere.Minaccia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The whole farm: the mill, the books, the order from far away, and who asks for money (phase 25 [IT-43, IT-48]). */
class AziendaAgricolaTest {
	@Test
	void aPressing() {
		long sold = Conferimento.Bolletta.mia(Filiera.di("olio"), 22, 1_000, 15.4, 1, 0).valore();
		Frantoio f = new Frantoio();
		assertFalse(Frantoio.basta(200));
		long own = 0;
		int tins = 0, litres = 0;
		for (int left = 1_000; Frantoio.basta(left); ) {
			Frantoio.Molitura m = f.molisce(left, 15.4, false, 1);
			left -= m.chili();
			own += m.ricavo();
			tins += m.latte();
			litres += m.litri();
		}
		System.out.println("mille chili d'olive: vendute " + sold / 100 + " euro; con il frantoio proprio " + litres + " litri, " + own / 100 + " euro e " + tins + " latte");
		assertTrue(own + tins * 500L > sold && own < sold * 4);
		assertTrue(f.pulizia < 60 && f.moliture == 2);
		Frantoio clean = new Frantoio(), dirty = new Frantoio();
		dirty.pulizia = 10;
		assertTrue(clean.prova(500, 15.4, true, 1).litri() < clean.prova(500, 15.4, false, 1).litri());
		assertTrue(dirty.prova(500, 15.4, false, 1).ricavo() < clean.prova(500, 15.4, false, 1).ricavo());
		assertTrue(clean.prova(500, 15.4, false, 1.08).ricavo() > clean.prova(500, 15.4, false, 1).ricavo());
	}

	/** Who reports has everything back and is left alone; who is in the white list, or whose farm does badly, is never asked. */
	@Test
	void nobodyPaysInTheCountryEither() {
		int asked = 0, tools = 0, fires = 0;
		for (int n = 0; n < 200; n++) {
			Minaccia m = new Minaccia(), quiet = new Minaccia(), listed = new Minaccia();
			for (long d = 0; d < 112; d++) {
				assertNull(quiet.giorno("f" + n, d, false, false));
				assertNull(listed.giorno("f" + n, d, true, true));
				String what = m.giorno("f" + n, d, true, false);
				if ("richiesta".equals(what)) {
					asked++;
					assertEquals(0, m.danno);
				} else if (what != null) {
					tools += what.equals(Minaccia.ATTREZZO) ? 1 : 0;
					fires += what.equals(Minaccia.FUOCO) ? 1 : 0;
					assertEquals(what.equals(Minaccia.FUOCO), m.cenere(d));
					long cost = m.danno;
					assertEquals(cost, m.denuncia(d));
					assertEquals(-1, m.denuncia(d));
					for (long k = d + 1; k < d + Tabella.intero("minaccia.protezione"); k++) {
						assertNull(m.giorno("f" + n, k, true, false), "the neighbours keep watch");
					}
					d += Tabella.intero("minaccia.protezione");
				}
			}
			// who reports at once has lost nothing
			m.richiesta = 5;
			m.danno = 0;
			assertEquals(0, m.denuncia(6));
		}
		System.out.println("poderi floridi, quattro anni: " + asked + " richieste su 200, " + tools + " furti, " + fires + " fuochi");
		assertTrue(asked > 80 && tools > 20 && fires > 20);
	}

	@Test
	void theOrderFromFarAway() {
		int first = Tabella.intero("azienda.estero_giorno");
		assertNull(Estero.arriva("a", first - 1, true, true, true, null));
		assertNull(Estero.arriva("a", first, false, false, true, null), "nothing to send");
		Estero e = Estero.arriva("a", first, true, true, true, null);
		assertNotNull(e);
		assertNull(Estero.arriva("a", first + 1, true, true, true, e), "once a year");
		assertNotNull(Estero.arriva("a", first + CityCalendar.CYCLE, true, true, true, e));
		assertFalse(e.parte("latte", 10, 9_500));
		assertFalse(e.parte("latte", 99, 1));
		assertFalse(e.parte("botte", 1, 90_000));
		assertTrue(e.parte("vasi", Tabella.intero("azienda.estero_vasi"), 100));
		assertTrue(e.finito && !e.aperto(first + 1) && e.pagato == 99_601);
		Estero late = Estero.arriva("b", first, true, false, false, null);
		assertTrue(late.aperto(first + 2) && !late.aperto(Tabella.intero("azienda.estero_entro") + 1));
	}

	@Test
	void theBooks() throws Exception {
		assertEquals("lavori", Conto.voce("trapani_mafia.ledger.podere_lavori"));
		assertNull(Conto.voce("trapani_mafia.ledger.rent"));
		Registro r = new Registro();
		r.conto.entra("cantina", 60_000, 10);
		r.conto.entra("banchetto", 18_000, 10);
		r.conto.esce("lavori", 9_000, 11);
		r.conto.esce("qualcosa", 1_000, 11);
		assertEquals(68_000, r.conto.risultato());
		r.conto.giorno(30);
		assertEquals(0, r.conto.risultato());
		assertEquals(78_000, r.conto.scorsoEntrate);
		for (String item : Conto.ENTRATE) {
			r.conto.entra(item, 4_000 + item.length() * 1_700L, 30);
		}
		for (String item : Conto.USCITE) {
			r.conto.esce(item, 900 + item.length() * 600L, 30);
		}
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("vuota", PaginaVendita.azienda(new Registro(), "Pina", new int[] {1, 0, 0, 0, 4_517}, 0, 0, 5));
		int day = Tabella.intero("azienda.estero_giorno") + 1 + CityCalendar.CYCLE;
		r.estero = Estero.arriva("a", day, true, true, true, null);
		r.estero.parte("latte", 8, 10_260);
		r.etichetta = 1;
		out.put("piena", PaginaVendita.azienda(r, "Pina", new int[] {2, 3, 1, 1, 9_830}, 11, 4, day));
		for (int k = 0; k < 4; k++) {
			Registro one = new Registro();
			one.etichetta = k;
			out.put("etichetta" + k, PaginaVendita.azienda(one, "Pina", new int[] {1, 0, 1, 0, 4_000}, 0, 0, 5));
		}
		out.values().forEach(p -> {
			assertTrue(p.voci().size() > 5 && p.voci().size() < Pagina.MASSIMO);
			p.voci().forEach(v -> {
				PagineScritte.testo(v.testo());
				PagineScritte.testo(v.valore());
			});
		});
		for (String town : Estero.CITTA) {
			PagineScritte.testo(PaginaVendita.t("sms.estero", PaginaVendita.t("citta." + town)));
		}
		PagineScritte.scrive("azienda_agricola", out);
	}
}
