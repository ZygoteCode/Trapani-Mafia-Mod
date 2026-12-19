package it.trapanimafia.dialogue;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The voices of the quarter: less sure at every passage, never sure of nothing, a frame for each distance. */
class VociTest {
	@Test
	void lessSureAtEveryPassage() {
		assertEquals(100, Voci.credibility(0), "seen with one's own eyes");
		assertEquals(70, Voci.credibility(1));
		assertEquals(40, Voci.credibility(2));
		assertEquals(10, Voci.credibility(3));
		assertEquals(10, Voci.credibility(9), "talk is never worth nothing at all");
	}

	@Test
	void aFrameForEachDistance() throws Exception {
		String it = Files.readString(Path.of("src", "features", "dialogue", "main", "lang", "it_it.json"), StandardCharsets.UTF_8);
		for (int hop = 0; hop <= Voci.HOPS; hop++) {
			assertTrue(it.contains("\"trapani_mafia.voce.cornice." + hop + "\""), "the words for " + hop + " passages");
		}
	}
}
