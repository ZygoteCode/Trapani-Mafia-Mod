package it.trapanimafia.sanita;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.Condizione.Voce;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is written on the sheet of a call to the 118 [OS-2, OS-3]; the pages go to build/pagine for the previews. */
class Pagina118Test {
	private static Telefonata.Una una(Pagina118.Passo step) {
		Telefonata.Una t = new Telefonata.Una();
		t.via = "Via Giovanni Battista Fardella, Trapani";
		t.presso = "Villa Margherita";
		t.passo = step;
		t.detto = "dove/via";
		return t;
	}

	private static long tasti(Pagina p) {
		return p.voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO).count();
	}

	@Test
	void twoTouches() throws Exception {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("dove", Pagina118.di(una(Pagina118.Passo.DOVE), false));
		assertEquals(3, tasti(pages.get("dove")));
		pages.put("cosa", Pagina118.di(una(Pagina118.Passo.COSA), false));
		assertEquals(Voce.values().length, tasti(pages.get("cosa")));
		assertEquals(Voce.values().length - 1, tasti(Pagina118.di(una(Pagina118.Passo.COSA), true)), "at school nobody speaks of substances");
		Telefonata.Una t = una(Pagina118.Passo.RISPOSTA);
		t.voce = Voce.MALE;
		long day = 13; // one of the shifts of August with nobody to cover it
		Postazione post = Postazione.di("tp2");
		while (!post.declassata(0, day, 11)) {
			day++;
		}
		t.esito = CentraleOperativa.assegna(post.sosta()[0], post.sosta()[1], 1, Set.of(), day, 11);
		t.ospedale = Presidio.di(Presidio.TRAPANI).nome();
		assertTrue(t.esito.declassata() && t.esito.automedica(), "" + t.esito);
		pages.put("risposta", Pagina118.di(t, false));
		Telefonata.Una real = una(Pagina118.Passo.RISPOSTA);
		real.reale = true;
		real.voce = Voce.CIBO;
		real.capito = false;
		real.esito = CentraleOperativa.assegna(19_680, -16_691, 4, Set.of(), 3, 11);
		real.ospedale = t.ospedale;
		pages.put("reale", Pagina118.di(real, false));
		Telefonata.Una none = una(Pagina118.Passo.VUOTA);
		none.vuote = 1;
		pages.put("vuota", Pagina118.di(none, false));
		assertFalse(pages.get("vuota").voci().isEmpty());
		pages.put("nessuno", Pagina118.di(una(Pagina118.Passo.NESSUNO), false));
		for (Pagina p : pages.values()) {
			for (Pagina.Voce v : p.voci()) {
				assertTrue(v.azione().length() <= 64, v.azione());
			}
		}
		PagineScritte.scrive("sanita_118", pages);
	}
}
