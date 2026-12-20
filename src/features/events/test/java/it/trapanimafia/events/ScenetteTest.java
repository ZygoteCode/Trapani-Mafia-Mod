package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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

	/** The scenes for three voices: six lines in the three languages, everybody speaks, nobody twice in a row. */
	@Test
	void threeVoices() throws Exception {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			String text = Files.readString(Path.of("src", "features", "events", "main", "lang", lang + ".json"), StandardCharsets.UTF_8);
			for (int s = 0; s < Scenette.VOICES.length; s++) {
				for (int l = 0; l < Scenette.TRIO_LINES; l++) {
					assertTrue(text.contains("\"trapani_mafia.scenette3." + s + "." + l + "\""), lang + ": scene " + s + " line " + l);
				}
			}
		}
		for (int s = 0; s < Scenette.VOICES.length; s++) {
			String v = Scenette.VOICES[s];
			assertEquals(Scenette.TRIO_LINES, v.length());
			assertTrue(v.contains("A") && v.contains("B") && v.contains("C"), "everybody speaks: " + v);
			assertEquals('A', Scenette.voice(s, 0), "who started it speaks first");
			for (int l = 1; l < v.length(); l++) {
				assertNotEquals(v.charAt(l - 1), v.charAt(l), "nobody twice in a row: " + v);
			}
		}
	}
}
