package it.trapanimafia.provincia.ritrovata;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The public books of the cooperative of the confiscated land: nobody grows rich, the land does (phase 25 [IT-51]). */
class RitrovataTest {
	@Test
	void nobodyGrowsRich() throws Exception {
		Ritrovata r = new Ritrovata(), alone = new Ritrovata();
		r.fino(0);
		alone.fino(0);
		int fires = 0, won = 0;
		long wages = 0;
		for (long d = 1; d <= 12L * CityCalendar.CYCLE; d++) {
			for (String one : r.fino(d)) {
				fires += one.equals("fuoco") ? 1 : 0;
				won += one.equals("bando") ? 1 : 0;
			}
			alone.fino(d);
			if (d % 3 == 0) { // somebody who comes twice a week
				r.turno(d);
				wages += Tabella.cents("ritrovata.paga");
			}
		}
		System.out.println("terra ritrovata, dodici anni: da " + Tabella.intero("ritrovata.ettari") + " a " + r.ettari + " ettari, " + won + " bandi, " + fires + " fuochi; chi viene ogni tre giorni ha preso " + wages / 1_200 + " euro l'anno");
		assertTrue(r.ettari > alone.ettari && r.ettari <= Tabella.intero("ritrovata.massimo") && alone.ettari == Tabella.intero("ritrovata.ettari"));
		assertTrue(fires >= 2 && fires <= 8 && won >= 6);
		for (Ritrovata.Anno a : r.anni) {
			assertEquals(a.entrate, a.paghe + a.terra, "every cent is written down");
			assertTrue(a.paghe <= a.entrate && a.terra >= 0);
			assertTrue(!a.fuoco || a.ripiantato, "who is there plants again");
		}
		assertEquals(6, r.anni.size());
		assertTrue(alone.anni.stream().noneMatch(a -> a.bando || a.ripiantato));
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("bilancio", PaginaRitrovata.di(r, r.giorno));
		Ritrovata burnt = new Ritrovata();
		burnt.giorno = burnt.fuoco = 40;
		out.put("bruciato", PaginaRitrovata.di(burnt, 41));
		PagineScritte.scrive("ritrovata", out);
	}
}
