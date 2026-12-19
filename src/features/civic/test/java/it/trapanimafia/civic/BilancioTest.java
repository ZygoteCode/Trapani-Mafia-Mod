package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The budget of the Comune: in and out from the world, the commission only when dissolved. */
class BilancioTest {
	@Test
	void inAndOutFromTheWorld() {
		List<Bilancio.Voce> plain = Bilancio.lines(2_000, 0, 3, 6, false);
		assertEquals(2_000 * Bilancio.TAX, plain.getFirst().cents(), "the taxes of the adults");
		assertTrue(plain.stream().noneMatch(v -> v.key().equals("risarcimenti")), "no damages, no line");
		assertTrue(plain.stream().noneMatch(v -> v.key().equals("commissione")));
		assertEquals(-3 * Bilancio.BUILDING, plain.stream().filter(v -> v.key().equals("beni")).findFirst().orElseThrow().cents());
		List<Bilancio.Voce> dissolved = Bilancio.lines(2_000, 50_000, 3, 6, true);
		assertTrue(dissolved.stream().anyMatch(v -> v.key().equals("commissione") && v.cents() < 0));
		assertTrue(dissolved.stream().anyMatch(v -> v.key().equals("risarcimenti") && v.cents() == 50_000));
		int feasts = Bilancio.feasts(40);
		assertTrue(feasts >= 4 && feasts <= 12, "feasts in a month: " + feasts);
	}
}
