package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Everything the mod keeps with a world or a player, in one list (phase 32-bis [NC2-29]): what holds places of the ground (luogo), that {@link Era} clears when the ground changes; what holds the name
 * or the plan of a house, a field, a shop, and finds it again (casa); what is of somebody or of the town and of no place (persona). {@code TRAPANI_SALVATI}, any value, writes the list again: what is
 * new comes in with a question mark, and somebody has to say what it is.
 */
class SalvatiTest {
	private static final Path ROOT = Path.of(System.getProperty("user.dir")), FEATURES = ROOT.resolve(Path.of("src", "features")),
			LIST = FEATURES.resolve(Path.of("core", "main", "resources", "sessione", "salvati.txt"));
	private static final Pattern KEPT = Pattern.compile("(Era\\.luogo\\(\\s*)?(?:[\\w.]+\\.)?AttachmentRegistry\\s*\\.\\s*(?:<[^>]*>\\s*)?create\\w*\\(\\s*(?:[\\w.]+\\.)?TrapaniIds\\.id\\(\\s*\"(\\w+)\"\\)([^;]{0,260})"),
			WORLD = Pattern.compile("new\\s+(?:\\w+\\.)*DelMondo<[^;]{0,200}?>\\(\\s*\"(\\w+)\"");

	/** What is found in the sources: by name, whether it is declared as a place, whether it looks like one. */
	private record Trovato(boolean place, boolean looks) {
	}

	private static Map<String, Trovato> found() throws IOException {
		Map<String, Trovato> out = new TreeMap<>();
		try (Stream<Path> all = Files.walk(FEATURES)) {
			for (Path p : all.filter(f -> f.toString().endsWith(".java") && f.toString().replace('\\', '/').contains("/main/java/")).toList()) {
				String text = Files.readString(p);
				Matcher m = KEPT.matcher(text);
				while (m.find()) {
					if (!m.group(3).contains("persistent(")) {
						continue; // only for the screens: it goes with the game
					}
					String name = m.group(2);
					out.put(name, new Trovato(m.group(1) != null, name.endsWith("_a_terra") || m.group(3).matches("(?s).*Codec\\.(LONG|DOUBLE)\\.listOf.*") || m.group(3).contains("PLACED")));
				}
				m = WORLD.matcher(text);
				while (m.find()) {
					out.put(m.group(1), new Trovato(false, false)); // of the whole world, by names: whoever keeps a place this way has to say so here
				}
			}
		}
		return out;
	}

	private static Map<String, String> list() throws IOException {
		Map<String, String> out = new TreeMap<>();
		for (String l : Files.readAllLines(LIST)) {
			if (!l.isBlank() && !l.startsWith("#")) {
				out.put(l.split("\\s+")[0], l.split("\\s+")[1]);
			}
		}
		return out;
	}

	@Test
	void everythingKeptIsInTheList() throws IOException {
		Map<String, Trovato> now = found();
		assertTrue(now.size() > 200, "what is kept: " + now.size());
		Map<String, String> known = Files.exists(LIST) ? list() : new TreeMap<>();
		if (System.getenv("TRAPANI_SALVATI") != null) {
			StringBuilder b = new StringBuilder("# What the mod keeps with a world or a player (SalvatiTest): luogo, places of the ground, cleared by Era when it changes; casa, houses, fields, shops, found again; persona, of nobody's place.\n");
			now.forEach((name, t) -> b.append(name).append(' ').append(t.place ? "luogo" : known.getOrDefault(name, "?")).append('\n'));
			Files.writeString(LIST, b.toString(), StandardCharsets.UTF_8);
			known.clear();
			known.putAll(list());
		}
		assertEquals(new TreeSet<>(now.keySet()), new TreeSet<>(known.keySet()), "write the list again with TRAPANI_SALVATI=1");
		List<String> wrong = new ArrayList<>();
		now.forEach((name, t) -> {
			String kind = known.get(name);
			if (!List.of("luogo", "casa", "persona").contains(kind) || t.place != kind.equals("luogo") || t.looks && kind.equals("persona")) {
				wrong.add(name + " " + kind);
			}
		});
		assertEquals(List.of(), wrong, "a place of the ground is declared with Era.luogo, and only that");
		assertTrue(known.values().stream().filter("luogo"::equals).count() > 14);
	}
}
