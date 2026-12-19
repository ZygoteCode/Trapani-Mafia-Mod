package it.trapanimafia.usi;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a tray of pastries is worth, and that everybody has something to say about it. */
class GuantieraTest {
	@Test
	void aTrayIsDearerOnAFeast() {
		assertTrue(Guantiera.worth(true, false, false) > Guantiera.worth(false, false, false));
		assertTrue(Guantiera.worth(false, true, false) > Guantiera.worth(false, false, false));
		assertTrue(Guantiera.worth(false, false, true) < Guantiera.worth(false, false, false), "who trusts nobody thaws more slowly");
		assertEquals("guantiera_onomastico", Guantiera.topic(true, true, true), "the day of one's name comes before everything");
	}

	@Test
	void everybodyHasAWord() throws IOException {
		Set<String> topics = new HashSet<>();
		for (JsonElement line : JsonParser.parseString(Files.readString(Path.of("src/features/usi/main/resources/data/trapani_mafia/dialogue/guantiera.json"), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("lines")) {
			topics.add(line.getAsJsonObject().get("topic").getAsString());
		}
		for (int k = 0; k < 8; k++) {
			assertTrue(topics.contains(Guantiera.topic((k & 1) != 0, (k & 2) != 0, (k & 4) != 0)));
		}
		assertTrue(topics.contains("guantiera_niente"));
	}
}
