package it.trapanimafia.usi;

import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.usi.cucina.Incocciata;
import it.trapanimafia.usi.cucina.Ricetta;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The couscous comes good to who goes round lightly and wets it little by little, and to nobody else; the recipes can be cooked with what the town sells. */
class CucinaTest {
	/** Works the bowl for as long as it takes: how fast, how unsteady, and when one throws water (at what dampness; negative: never). */
	private static Incocciata hand(double turns, double shake, double waterAt, long seed) {
		Random r = new Random(seed);
		Incocciata w = new Incocciata();
		byte[] notes = new byte[Incocciata.TICKS];
		int n = 0, since = 99;
		while (!w.over()) {
			boolean sprinkle = w.water() < waterAt && since > 6;
			since = sprinkle ? 0 : since + 1;
			byte b = Incocciata.tick(Math.max(0, turns + r.nextGaussian() * shake), sprinkle);
			notes[n++] = b;
			w.step(b);
		}
		// the server works it again from the notes: the same couscous
		Incocciata again = Incocciata.of(Arrays.copyOf(notes, n));
		assertEquals(w.grain(), again.grain());
		assertEquals(w.lumps(), again.lumps());
		assertEquals(w.portions(), again.portions());
		return w;
	}

	@Test
	void theHandMakesTheCouscous() {
		StringBuilder said = new StringBuilder();
		Object[][] hands = {{"maestra", 1.1, 0.2, 0.42, 3, 3}, {"brava", 0.9, 0.5, 0.36, 3, 3}, {"lenta", 0.3, 0.1, 0.42, 0, 0}, {"di corsa", 2.8, 0.4, 0.42, 0, 0}, {"senz'acqua", 1.1, 0.2, -1.0, 0, 1}, {"troppa acqua", 1.1, 0.2, 0.75, 0, 1},
				{"distratta", 1.5, 0.9, 0.31, 1, 3}};
		for (Object[] h : hands) {
			for (long seed = 0; seed < 20; seed++) {
				Incocciata w = hand((double) h[1], (double) h[2], (double) h[3], seed);
				if (seed == 0) {
					said.append(String.format("%s: %d porzioni, cocci %.2f, grumi %.2f, %d tick%n", h[0], w.portions(), w.grain(), w.lumps(), w.ticks()));
				}
				assertTrue(w.portions() >= (int) h[4] && w.portions() <= (int) h[5], h[0] + ": " + w.portions() + " portions, grain " + w.grain() + ", lumps " + w.lumps());
			}
		}
		System.out.println(said);
	}

	@Test
	void theTownSellsWhatTheRecipesTake() {
		Set<String> sold = new HashSet<>(ShopCatalog.everything());
		sold.add("trapani_mafia:cuscusu_crudo"); // made in the bowl
		sold.add("trapani_mafia:pescato"); // nobody sells it: one catches it (phase 32 [NC3-118])
		Set<String> ids = new HashSet<>();
		for (Ricetta r : Ricetta.all()) {
			assertTrue(ids.add(r.id()), "twice: " + r.id());
			assertFalse(r.needs().isEmpty(), r.id());
			assertTrue(r.ticks() >= 60 && r.ticks() <= 400, r.id() + ": " + r.ticks());
			assertTrue(r.station().equals("fornelli") || r.station().equals("cuscusiera"), r.station());
			for (Ricetta.Serve need : r.needs()) {
				assertTrue(need.things().stream().anyMatch(sold::contains), r.id() + " takes what nobody sells: " + need.things());
			}
			assertTrue(need(r.gives(), ids), r.gives());
		}
		assertTrue(Ricetta.at("fornelli").size() >= 6 && Ricetta.at("cuscusiera").size() == 1);
		assertTrue(Ricetta.at("fornelli").size() <= 14, "two pages of the notebook hold seven each");
	}

	private static boolean need(String gives, Set<String> ids) {
		return gives.startsWith("trapani_mafia:") && !ids.contains(gives);
	}
}
