package it.trapanimafia.provincia;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The antibodies of the towns [MP 2, 5, 6]. */
class AnticorpiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void theyGrowSlowlyAndAreToldTownByTown() throws Exception {
		StatoProvincia s = StatoProvincia.nuovo(100);
		int first = Comuni.all().stream().mapToInt(c -> Anticorpi.liberi(s, c)).sum();
		s.fino(100 + 2 * 28);
		int later = Comuni.all().stream().mapToInt(c -> Anticorpi.liberi(s, c)).sum(), told = s.paesi.values().stream().mapToInt(p -> p.denunce.size()).sum();
		System.out.println("  negozi liberi: " + first + " all'inizio, " + later + " dopo due anni; denunce nell'ultimo anno " + told);
		assertTrue(later > first && later < first * 4, first + " " + later);
		assertTrue(told > 3 && told < 80, "" + told);
		StatoProvincia again = StatoProvincia.leggi(s.scrivi());
		assertTrue(again.paesi.get("alcamo").liberi == s.paesi.get("alcamo").liberi, "kept with the world");
		int places = Comuni.all().stream().mapToInt(c -> Anticorpi.presidi(c.id()).size()).sum();
		assertTrue(places > 20, "" + places);
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("prima", Anticorpi.prima(s));
		out.put("marsala", Anticorpi.paese(s, Comuni.of("marsala")));
		PagineScritte.scrive("anticorpi", out);
		assertFalse(Anticorpi.paese(s, Comuni.of("vita")).voci().isEmpty());
	}
}
