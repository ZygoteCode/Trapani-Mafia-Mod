package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every line of every scene has its words. */
class ScenetteTest {
	@Test
	void everyLineWritten() throws Exception {
		String it = Files.readString(Path.of("src", "features", "events", "main", "lang", "it_it.json"), StandardCharsets.UTF_8);
		for (int s = 0; s < Scenette.SCENES; s++) {
			for (int l = 0; l < Scenette.LINES; l++) {
				assertTrue(it.contains("\"trapani_mafia.scenette." + s + "." + l + "\""), "scene " + s + " line " + l);
			}
		}
	}
}
