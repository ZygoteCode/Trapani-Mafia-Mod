package it.trapanimafia.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where every file the mod ships comes from, and under which licence (phase 16 [NC-104]): each file of the assets and data of the features matches a
 * rule of docs/PROVENIENZA.json, and each rule names an admitted licence. A downloaded file without its rule fails the build of the tests.
 */
class ProvenienzaTest {
	@Test
	void everyFileHasItsSourceAndLicence() throws IOException {
		JsonObject o = JsonParser.parseString(Files.readString(Path.of("docs", "PROVENIENZA.json"), StandardCharsets.UTF_8)).getAsJsonObject();
		Set<String> admitted = new HashSet<>();
		for (JsonElement e : o.getAsJsonArray("licenze_ammesse")) {
			admitted.add(e.getAsString());
		}
		List<PathMatcher> rules = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("regole")) {
			JsonObject r = e.getAsJsonObject();
			assertTrue(admitted.contains(r.get("licenza").getAsString()), "licence not admitted: " + r);
			assertTrue(!r.get("fonte").getAsString().isBlank(), "a rule without its source: " + r);
			rules.add(FileSystems.getDefault().getPathMatcher("glob:" + r.get("glob").getAsString()));
		}
		List<String> orphans = new ArrayList<>();
		int files = 0;
		try (Stream<Path> all = Files.walk(Path.of("src", "features"))) {
			for (Path p : (Iterable<Path>) all.filter(Files::isRegularFile)::iterator) {
				String s = p.toString().replace('\\', '/');
				int at = s.indexOf("/resources/assets/trapani_mafia/");
				String kind = "assets/";
				if (at < 0) {
					at = s.indexOf("/resources/data/trapani_mafia/");
					kind = "data/";
				}
				if (at < 0) {
					continue;
				}
				String rel = kind + s.substring(s.indexOf("/trapani_mafia/", at) + "/trapani_mafia/".length());
				files++;
				Path relative = Path.of(rel);
				if (rules.stream().noneMatch(m -> m.matches(relative))) {
					orphans.add(rel);
				}
			}
		}
		assertTrue(files > 1000, "the files of the mod: " + files);
		assertTrue(orphans.isEmpty(), "files without source and licence (" + orphans.size() + "): " + orphans.subList(0, Math.min(20, orphans.size())));
	}
}
