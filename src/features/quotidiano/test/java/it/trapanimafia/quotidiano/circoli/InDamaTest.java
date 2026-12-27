package it.trapanimafia.quotidiano.circoli;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The board as one sees it, move after move (phase 32 [AD-43]). */
class InDamaTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void aMatchOnTheSheet() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Random r = new Random(11);
		Dama d = new Dama();
		out.put("inizio", InDama.foglio(d, -1, "", null));
		Dama.Mossa last = null;
		int n = 0;
		while (d.vince < 0 && n < 300) {
			List<Dama.Mossa> all = d.mosse();
			Dama.Mossa m = d.pensa(3, d.tocca == 0 ? 0.9 : 0.4, r);
			assertTrue(all.stream().anyMatch(o -> o.da() == m.da() && o.a() == m.a()));
			if (d.tocca == 0) {
				Pagina p = InDama.foglio(d, m.da(), "", last);
				p.voci().forEach(v -> PagineScritte.testo(v.testo()));
				if (n == 16) {
					out.put("mezzo", p);
				}
			} else {
				InDama.foglio(d, -1, "", last);
			}
			d.gioca(m);
			last = m;
			n++;
		}
		out.put("fine", InDama.foglio(d, -1, "", last));
		assertTrue(d.vince >= 0, "a match without an end");
		PagineScritte.scrive("dama", out);
		for (String k : List.of("vinto", "perso", "patta", "obbligo", "ferma", "pensa", "dove", "tocca", "basta", "chiudi", "lasciata", "fine.vinta", "fine.persa", "fine.patta", "dice.mangia.0", "dice.mangia.1", "dice.mangia.2", "dice.intanto.0", "dice.intanto.1",
				"dice.intanto.2", "dice.intanto.3", "dice.fine.vinta", "dice.fine.persa")) {
			PagineScritte.testo(Component.translatable("trapani_mafia.dama." + k));
		}
		PagineScritte.testo(Component.translatable("trapani_mafia.dama.conto", 12, 12));
	}

	@Test
	void whoeverWinsFindsThemMoreAwake() {
		double before = 0;
		for (int won = -2; won < 8; won++) {
			double g = InDama.grado(won);
			assertTrue(g >= before && g <= 1);
			before = g;
		}
		assertTrue(InDama.grado(0) < 0.4 && InDama.grado(6) == 1);
	}
}
