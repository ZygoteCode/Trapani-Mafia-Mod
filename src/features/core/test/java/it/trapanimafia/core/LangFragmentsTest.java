package it.trapanimafia.core;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The translation fragments of every feature ({@code src/features/<feature>/main/lang/*.json}), as the build merges
 * them: readable, without duplicate keys, Sicilian only for keys that exist in Italian, the same placeholders in every
 * language (docs/studi/SICILIANIZZAZIONE.md).
 */
class LangFragmentsTest {
	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%])");
	/** Feature -> language -> key -> text. */
	private static final Map<String, Map<String, Map<String, String>>> FRAGMENTS = new TreeMap<>();
	private static final List<String> DUPLICATES = new ArrayList<>();

	@BeforeAll
	static void load() throws Exception {
		Path features = Path.of("src", "features");
		assertTrue(Files.isDirectory(features), "the tests run from the project folder");
		try (Stream<Path> dirs = Files.list(features)) {
			for (Path dir : dirs.filter(Files::isDirectory).toList()) {
				Path lang = dir.resolve("main").resolve("lang");
				if (!Files.isDirectory(lang)) {
					continue;
				}
				try (Stream<Path> files = Files.list(lang)) {
					for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
						String code = f.getFileName().toString().replace(".json", "");
						FRAGMENTS.computeIfAbsent(dir.getFileName().toString(), k -> new TreeMap<>()).put(code, read(f));
					}
				}
			}
		}
	}

	private static Map<String, String> read(Path file) throws Exception {
		Map<String, String> out = new LinkedHashMap<>();
		try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8); JsonReader json = new JsonReader(r)) {
			json.beginObject();
			while (json.peek() == JsonToken.NAME) {
				String key = json.nextName();
				if (out.put(key, json.nextString()) != null) {
					DUPLICATES.add(file + ": " + key);
				}
			}
			json.endObject();
		}
		return out;
	}

	/** Placeholders by position: "%s" is the next argument, "%2$s" the second; "%%" counts as a literal percent. */
	private static Map<String, Integer> placeholders(String text) {
		Map<String, Integer> out = new HashMap<>();
		Matcher m = PLACEHOLDER.matcher(text);
		int next = 0;
		while (m.find()) {
			String id = "%".equals(m.group(2)) ? "%%" : (m.group(1) != null ? m.group(1) : Integer.toString(++next)) + m.group(2);
			out.merge(id, 1, Integer::sum);
		}
		return out;
	}

	@Test
	void everyFragmentIsReadableWithoutDuplicates() {
		assertTrue(FRAGMENTS.size() >= 17, "features with translations: " + FRAGMENTS.keySet());
		assertTrue(DUPLICATES.isEmpty(), "duplicate keys: " + DUPLICATES);
	}

	@Test
	void sicilianKeysExistInItalian() {
		Set<String> italian = new HashSet<>();
		FRAGMENTS.values().forEach(langs -> italian.addAll(langs.getOrDefault("it_it", Map.of()).keySet()));
		List<String> orphans = new ArrayList<>();
		FRAGMENTS.forEach((feature, langs) -> langs.getOrDefault("scn_it", Map.of()).keySet().stream()
				.filter(k -> !italian.contains(k)).forEach(k -> orphans.add(feature + ": " + k)));
		assertTrue(orphans.isEmpty(), "Sicilian keys without Italian (the build would fail): " + orphans);
	}

	@Test
	void placeholdersAreTheSameInEveryLanguage() {
		List<String> wrong = new ArrayList<>();
		FRAGMENTS.forEach((feature, langs) -> {
			Map<String, String> it = langs.getOrDefault("it_it", Map.of());
			for (String code : new String[]{"en_us", "scn_it"}) {
				langs.getOrDefault(code, Map.of()).forEach((key, text) -> {
					String reference = it.get(key);
					if (reference != null && !placeholders(reference).equals(placeholders(text))) {
						wrong.add(feature + " " + code + " " + key + ": «" + reference + "» / «" + text + "»");
					}
				});
			}
		});
		assertTrue(wrong.isEmpty(), "placeholders differ: " + wrong);
	}

	@Test
	void italianAndEnglishHaveTheSameKeys() {
		List<String> wrong = new ArrayList<>();
		FRAGMENTS.forEach((feature, langs) -> {
			Set<String> it = langs.getOrDefault("it_it", Map.of()).keySet();
			Set<String> en = langs.getOrDefault("en_us", Map.of()).keySet();
			if (!it.equals(en)) {
				Set<String> diff = new HashSet<>(it);
				diff.addAll(en);
				Set<String> both = new HashSet<>(it);
				both.retainAll(en);
				diff.removeAll(both);
				wrong.add(feature + ": " + diff);
			}
		});
		assertTrue(wrong.isEmpty(), "keys only in Italian or only in English: " + wrong);
	}

	@Test
	void textsKeptInItalianOnPurposeAreNotTranslated() {
		// Memoria, legal formulas, subtitles of Sicilian lines (docs/studi/SICILIANIZZAZIONE.md, 6)
		Map<String, String> where = Map.of(
				"trapani_mafia.memoria.intro", "memoria",
				"trapani_mafia.event.memoria.announce", "events",
				"trapani_mafia.justice.hearing.question", "justice",
				"trapani_mafia.crime.omicidio", "justice",
				"trapani_mafia.role.age", "factions",
				"trapani_mafia.taxi.driver.where", "vehicles");
		where.forEach((key, feature) -> {
			Map<String, Map<String, String>> langs = FRAGMENTS.get(feature);
			assertTrue(langs != null && langs.getOrDefault("it_it", Map.of()).containsKey(key), key + " exists");
			assertFalse(langs.getOrDefault("scn_it", Map.of()).containsKey(key), key + " stays Italian");
		});
	}

	@Test
	void mostOfTheInterfaceIsSicilian() {
		int italian = 0, sicilian = 0;
		for (Map<String, Map<String, String>> langs : FRAGMENTS.values()) {
			italian += langs.getOrDefault("it_it", Map.of()).size();
			sicilian += langs.getOrDefault("scn_it", Map.of()).size();
		}
		assertTrue(sicilian >= italian * 0.85, "Sicilian " + sicilian + " of " + italian);
		assertEquals("Missaggi", FRAGMENTS.get("phone").get("scn_it").get("trapani_mafia.phone.app.messages"), "the key the autotest checks");
	}
}
