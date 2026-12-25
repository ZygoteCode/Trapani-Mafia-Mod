package it.trapanimafia.realestate.vicini;

import it.trapanimafia.realestate.vicini.Convivenza.Patto;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Players who share a home (phase 21 [CI-49]). */
class ConvivenzaTest {
	@Test
	void everybodyPaysTheirPart() {
		Patto p = new Patto(Map.of(), Map.of(), Map.of(), 0).con("a", "Anna", 33).con("b", "Bea", 25);
		assertFalse(p.posto(25), "whoever has the home keeps a quarter at least");
		p = p.spesa(10_000);
		assertEquals(3_300, p.debiti().get("a"));
		assertEquals(2_500, p.debiti().get("b"));
		p = p.saldato("a").spesa(1_000);
		assertEquals(330, p.debiti().get("a"));
		assertEquals(2_750, p.debiti().get("b"));
		assertTrue(p.senza("b").posto(33));
		assertFalse(p.senza("b").debiti().containsKey("b"));
	}

	@Test
	void theTurnsGoRound() {
		Patto p = new Patto(Map.of("a", 25, "b", 25), Map.of("a", "Anna", "b", "Bea"), Map.of(), 0);
		Set<String> all = new HashSet<>();
		for (long week = 0; week < 3; week++) {
			all.add(p.turno(week));
			assertEquals(p.turno(week), p.turno(week + 3));
		}
		assertEquals(Set.of("", "a", "b"), all);
	}
}
