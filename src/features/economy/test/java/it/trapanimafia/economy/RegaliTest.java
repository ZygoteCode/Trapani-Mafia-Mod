package it.trapanimafia.economy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Presents (phase 22): everybody has something they love; the tenth bunch is worth little. */
class RegaliTest {
	@Test
	void everybodyHasTheirTaste() {
		int loved = 0, people = 500;
		for (long who = 0; who < people; who++) {
			for (var e : Regali.DONI.entrySet()) {
				int first = Regali.vale(e.getValue(), who * 7_919L, e.getKey(), false, 0), third = Regali.vale(e.getValue(), who * 7_919L, e.getKey(), false, 2);
				assertTrue(first >= third && third >= 1 && first <= e.getValue());
				assertTrue(Regali.vale(e.getValue(), who * 7_919L, e.getKey(), true, 0) > first, "on a feast it is dearer");
				loved += Regali.adora(who * 7_919L, e.getKey()) ? 1 : 0;
			}
		}
		assertTrue(loved > people * Regali.DONI.size() / 4 && loved < people * Regali.DONI.size() / 2);
	}
}
