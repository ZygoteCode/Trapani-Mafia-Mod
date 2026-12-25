package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Usura.Lato;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The kilometres of the pumpers, the wash, the radio with players out (phase 26 [VF-41, VF-49]). */
class UsuraTest {
	@Test
	void everyPumperIsServiced() {
		StringBuilder said = new StringBuilder();
		for (Sedi.Sede s : Sedi.all()) {
			if (!s.territorio()) {
				continue;
			}
			Usura u = new Usura();
			int services = 0, most = 0;
			for (long day = 100; day < 212; day++) { // four years
				services += u.avanza(s, day) == day ? 1 : 0;
				assertTrue(u.km >= 0 && u.ore >= 0 && u.sporco >= 0 && u.sporco <= 100);
				most = Math.max(most, u.percento(day));
			}
			said.append(' ').append(s.id()).append(' ').append(services);
			assertTrue(services >= 1 && services <= 40, s.id() + " " + services);
			assertTrue(most <= 150);
		}
		System.out.println("tagliandi in quattro anni:" + said);
		// the same, a day at a time or all together
		Usura a = new Usura(), b = new Usura();
		Sedi.Sede m = Sedi.di("marsala");
		a.avanza(m, 100);
		b.avanza(m, 100);
		for (long day = 101; day <= 120; day++) {
			a.avanza(m, day);
		}
		b.avanza(m, 120);
		assertEquals(a.km, b.km, 1e-6);
		assertEquals(a.sporco, b.sporco);
		// asked for, it goes in the day after and comes out as new
		a.chiesto = 121;
		assertEquals(121, a.avanza(m, 121));
		assertEquals(0, a.percento(121));
		assertFalse(a.rischia(121));
		a.guida(Usura.CHILOMETRI);
		assertTrue(a.rischia(121));
	}

	@Test
	void theWash() {
		Usura.Lavaggio w = new Usura.Lavaggio();
		assertEquals(0, w.tocca(Lato.MUSO));
		assertEquals(1, w.tocca(Lato.MUSO));
		assertEquals(2, w.tocca(Lato.MUSO));
		assertEquals(-1, w.tocca(Lato.MUSO), "that side is clean");
		assertFalse(w.pulito());
		for (Lato side : List.of(Lato.DESTRA, Lato.CODA, Lato.SINISTRA)) {
			for (int k = 0; k < 3; k++) {
				w.tocca(side);
			}
		}
		assertTrue(w.pulito());
		assertEquals(12, w.quanti());
		Usura u = new Usura();
		u.sporco = 80;
		u.lavato();
		assertEquals(0, u.sporco);
	}

	@Test
	void theNearestGoes() throws Exception {
		Posto at = new Posto(Caso.ALBERO, 100, 200, 0, 1, new double[] {0, 0, 0, 1}, 0, 0, 0, List.of(), List.of(), "Via del Melograno", null);
		UUID a = new UUID(1, 1), b = new UUID(1, 2), c = new UUID(1, 3);
		List<Radio.Squadra> crews = List.of(new Radio.Squadra(a, "Alex", "comando", 5_700, 820, true), new Radio.Squadra(b, "Mirko", "porto", 200, 400, false), new Radio.Squadra(c, "Sara", "comando", 2_100, 200, true));
		assertEquals(c, Radio.vicina(crews, at).guida(), "the nearest of those that are free");
		assertNull(Radio.vicina(crews.subList(1, 2), at));
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("silenzio", Radio.pagina(crews, null, 0, 0));
		out.put("chiamata", Radio.pagina(crews, at, 24, 3));
		Usura u = new Usura();
		u.km = 612;
		u.ore = 4.4;
		u.sporco = 71;
		u.tagliando = 30;
		Pagina board = PaginaSede.di(Sedi.di("marsala"), 40, 11, Map.of(), new PaginaSede.Chi(new Volontario(4, 39, 13), "a", false, null), List.of(), null);
		out.put("bacheca", Usure.board(board, u, true, null, 40));
		out.put("calata0", CalataTorre.domanda(0));
		out.put("calata1", CalataTorre.domanda(1));
		out.put("calata2", CalataTorre.domanda(2));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64, v.azione());
		}));
		PagineScritte.scrive("vvf_avanzi", out);
	}
}
