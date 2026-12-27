package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.quotidiano.animali.Rifugio.Cane;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The animals (phase 32 [AD-55…AD-58]): none of them is ever the worse for us. */
class AnimaliTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void itSulksAndNothingWorse() {
		Cura c = Cura.nuova(1, 10);
		assertEquals(Cura.Umore.BENE, c.umore(10));
		int before = 101;
		for (long day = 10; day < 400; day++) {
			int now = c.animo(day);
			assertTrue(now <= before && now >= 8, "it goes down, and there it stops: " + now);
			before = now;
		}
		assertEquals(Cura.Umore.IMBRONCIATO, c.umore(40));
		Cura loved = c;
		for (long day = 10; day < 60; day++) {
			loved = loved.mangia(day).mangia(day).accarezzata(day).uscita_(day);
		}
		assertEquals(Cura.Umore.FELICE, loved.umore(60));
		assertTrue(loved.visitaScaduta(60) && !loved.visitata(60).visitaScaduta(60));
	}

	@Test
	void everyDogSuitsSomebody() {
		for (long week = 0; week < 300; week++) {
			List<Cane> four = Rifugio.settimana(week);
			assertEquals(4, four.stream().map(Cane::nome).distinct().count(), "four names");
			for (Cane c : four) {
				boolean some = false;
				for (int k = 0; k < 2 * 3 * 3 * 2 * 2; k++) {
					int[] a = {k % 2, k / 2 % 3, k / 6 % 3, k / 18 % 2, k / 36};
					int good = Rifugio.adatto(c, a);
					some |= good == 5;
					assertEquals(good == 5, Rifugio.intoppo(c, a) == null, "what does not go well is said");
				}
				assertTrue(some, "there is a home for " + c);
			}
		}
	}

	@Test
	void theGullIsSeenComing() {
		assertTrue(Gabbiani.sventata(0.95, false));
		assertTrue(Gabbiani.sventata(-0.4, true));
		assertFalse(Gabbiani.sventata(0.5, false));
		for (String place : List.of("gatti_pescheria", "gatti_ligny", "gatti_villa", "gatti_borgo")) {
			assertTrue(Gatti.quanti(place) >= 4 && Gatti.quanti(place) <= 7);
		}
	}

	@Test
	void whatOneReads() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		List<Cane> four = Rifugio.settimana(12);
		Set<Integer> gone = new HashSet<>(List.of(four.get(1).id()));
		out.put("rifugio", Canile.foglio(four, null, true, Set.of()));
		out.put("colloquio", Canile.foglio(four, new int[] {0, 1, 1, 0, 1}, true, gone));
		PagineScritte.scrive("rifugio", out);
		assertEquals(4, out.get("rifugio").voci().stream().filter(v -> v.azione().contains("passeggio/")).count());
	}
}
