package it.trapanimafia.dialogue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Schema checks on the bundled dialogue data (data/trapani_mafia/dialogue/*.json). */
class DialogueDataTest {
	private static final Map<String, Integer> TOPICS = new HashMap<>();
	private static final List<JsonObject> LINES = new java.util.ArrayList<>();
	private static final List<JsonObject> EXCHANGES = new java.util.ArrayList<>();

	@BeforeAll
	static void load() throws Exception {
		URL anchor = DialogueDataTest.class.getResource("/data/trapani_mafia/dialogue/greetings.json");
		assertNotNull(anchor, "dialogue data not on the test classpath");
		Path dir = Path.of(anchor.toURI()).getParent();
		try (Stream<Path> files = Files.list(dir)) {
			for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
				try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
					JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
					String fallback = root.has("topic") ? root.get("topic").getAsString() : "smalltalk";
					if (root.has("lines")) {
						for (JsonElement e : root.getAsJsonArray("lines")) {
							JsonObject o = e.getAsJsonObject();
							String topic = o.has("topic") ? o.get("topic").getAsString() : fallback;
							o.addProperty("_topic", topic);
							LINES.add(o);
							TOPICS.merge(topic, 1, Integer::sum);
						}
					}
					if (root.has("exchanges")) {
						root.getAsJsonArray("exchanges").forEach(e -> EXCHANGES.add(e.getAsJsonObject()));
					}
				}
			}
		}
	}

	@Test
	void everyLineHasThreeLanguagesAndAValidCertainty() {
		assertTrue(LINES.size() >= 100, "lines: " + LINES.size());
		for (JsonObject o : LINES) {
			String id = o.get("id").getAsString();
			for (String lang : new String[]{"scn", "it", "en"}) {
				assertTrue(o.has(lang) && !o.get(lang).getAsString().isBlank(), id + " missing " + lang);
			}
			String c = o.get("certainty").getAsString();
			assertTrue(c.equals("comune") || c.equals("da_verificare"), id + " certainty " + c);
		}
	}

	@Test
	void idsAreUnique() {
		Set<String> ids = new HashSet<>();
		for (JsonObject o : LINES) {
			assertTrue(ids.add(o.get("id").getAsString()), "duplicate id " + o.get("id"));
		}
	}

	@Test
	void requiredTopicsExist() {
		for (String t : new String[]{"greeting", "greeting_friend", "greeting_cold", "introduce", "farewell", "react_hit",
				"gossip", "city_fact", "weather", "food", "complaint", "proverb", "agree", "surprise", "phone_call", "sabbinirica",
				"name_day", "name_day_call"}) {
			assertTrue(TOPICS.containsKey(t), "missing topic " + t);
		}
	}

	@Test
	void exchangesPointToExistingTopics() {
		assertFalse(EXCHANGES.isEmpty());
		for (JsonObject x : EXCHANGES) {
			assertTrue(TOPICS.containsKey(x.get("a").getAsString()), "exchange " + x.get("id") + " topic a");
			assertTrue(TOPICS.containsKey(x.get("b").getAsString()), "exchange " + x.get("id") + " topic b");
		}
	}

	@Test
	void placeholdersAreConsistentAcrossLanguages() {
		java.util.regex.Pattern ph = java.util.regex.Pattern.compile("\\{[a-z]+}");
		for (JsonObject o : LINES) {
			Set<String> scn = found(ph, o.get("scn").getAsString());
			assertEquals(scn, found(ph, o.get("it").getAsString()), o.get("id") + " it placeholders");
			assertEquals(scn, found(ph, o.get("en").getAsString()), o.get("id") + " en placeholders");
		}
	}

	private static Set<String> found(java.util.regex.Pattern p, String s) {
		Set<String> out = new HashSet<>();
		var m = p.matcher(s);
		while (m.find()) {
			out.add(m.group());
		}
		return out;
	}
}
