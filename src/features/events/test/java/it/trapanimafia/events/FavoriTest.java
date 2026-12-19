package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The favours: the same need on a day, all the things of the list asked sooner or later, each with its words. */
class FavoriTest {
	@Test
	void theThingsOfTheShopping() throws Exception {
		UUID who = UUID.fromString("3f2b8c1e-55aa-4d1e-9a77-0e5d2c3b4a10");
		assertEquals(Favori.thing(who, 40), Favori.thing(who, 40), "the same thing on the same day");
		Set<String> asked = new HashSet<>();
		for (long day = 0; day < 200; day++) {
			asked.add(Favori.thing(who, day));
		}
		assertEquals(Set.copyOf(Favori.THINGS), asked, "every thing asked sooner or later");
		String it = Files.readString(Path.of("src", "features", "events", "main", "lang", "it_it.json"), StandardCharsets.UTF_8);
		for (String t : Favori.THINGS) {
			assertTrue(it.contains("\"trapani_mafia.favore.cosa." + t + "\""), "the words for " + t);
		}
	}
}
