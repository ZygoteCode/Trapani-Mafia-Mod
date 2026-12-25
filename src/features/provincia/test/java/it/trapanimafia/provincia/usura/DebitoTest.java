package it.trapanimafia.provincia.usura;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Money without papers: paying never ends it, reporting does (phase 25 [IT-49]). */
class DebitoTest {
	@Test
	void payingNeverEndsIt() {
		Debito d = new Debito();
		d.prende(10);
		long taken = d.preso, given = 0;
		int calls = 0;
		for (long day = 11; day <= 66; day++) {
			calls += (int) d.fino(day).stream().filter(x -> x.startsWith("chiama|")).count();
			if (day % 4 == 0) {
				d.paga(10_000);
				given += 10_000;
			}
		}
		System.out.println("presi " + taken / 100 + " euro, dati " + given / 100 + " in due anni, ne vuole ancora " + d.debito / 100 + "; all'anno il " + Debito.tassoAnnuo() + "%");
		assertTrue(given > taken && d.debito > taken, "one has given more than one had, and owes more than one took");
		assertTrue(calls >= 6);
		assertTrue(Debito.tassoAnnuo() > Tabella.intero("usura.soglia_annua") * 4L);
		// the report: nothing more to him, and what he had taken comes from the Fund, without interest
		long loan = d.denuncia(67);
		assertEquals(Math.min(given, Tabella.cents("usura.mutuo_massimo")), loan);
		assertFalse(d.aperto());
		assertEquals(0, d.denuncia(68));
		long back = 0, first = -1;
		for (long day = 68; day < 67 + 14L * CityCalendar.CYCLE; day++) {
			for (String one : d.fino(day)) {
				assertTrue(one.startsWith("rata|"), "nobody calls any more");
				back += Long.parseLong(one.substring(5));
				first = first < 0 ? day : first;
			}
		}
		assertEquals(loan, back, "what was lent, and not a cent more");
		assertEquals(67 + CityCalendar.CYCLE, first, 6);
		assertEquals(0, d.mutuo);
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Debito d = new Debito();
		out.put("niente", PaginaUsura.di(d, 5));
		d.prende(5);
		d.fino(20);
		d.paga(40_000);
		out.put("debito", PaginaUsura.di(d, 20));
		d.denuncia(21);
		out.put("mutuo", PaginaUsura.di(d, 30));
		d.fino(120);
		out.put("mutuo_dopo", PaginaUsura.di(d, 120));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		}));
		for (String one : List.of("sms.1", "sms.2", "sms.3", "offerta", "avviso", "confida", "msg.denuncia", "msg.pagato")) {
			PagineScritte.testo(PaginaUsura.t(one, "x", "y"));
		}
		PagineScritte.scrive("usura", out);
	}
}
