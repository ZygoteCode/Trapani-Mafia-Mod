package it.trapanimafia.arredi;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where the code puts a name together, «trapani_mafia.abitare.voce.» and then the kind of bill, some words begin so (phase 33): at the post office and at the tobacconist's one paid
 * «trapani_mafia.casa.voce.gas». A name written whole is looked for by the other tests.
 */
class NomiSenzaParoleTest {
	private static final Pattern INIZIO = Pattern.compile("\"(trapani_mafia\\.[\\w.]+\\.)\"");

	@Test
	void everyBeginningHasItsWords() throws IOException {
		TreeSet<String> names = new TreeSet<>();
		List<Path> files;
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			files = all.filter(f -> f.toString().endsWith(".java") || f.getFileName().toString().equals("it_it.json")).toList();
		}
		for (Path f : files) {
			if (f.toString().endsWith(".json")) {
				names.addAll(JsonParser.parseString(Files.readString(f)).getAsJsonObject().keySet());
			}
		}
		assertTrue(names.size() > 20_000, "" + names.size());
		TreeMap<String, String> without = new TreeMap<>();
		int found = 0;
		for (Path f : files) {
			String path = f.toString().replace('\\', '/');
			if (!path.endsWith(".java") || path.contains("/test/")) {
				continue;
			}
			for (Matcher m = INIZIO.matcher(Files.readString(f)); m.find(); ) {
				found++;
				String next = names.ceiling(m.group(1));
				if (next == null || !next.startsWith(m.group(1))) {
					without.put(m.group(1), f.getFileName().toString());
				}
			}
		}
		System.out.println("  beginnings of names in the code: " + found);
		assertEquals(new TreeMap<>(), without);
	}
}
