package it.trapanimafia.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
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

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rule of docs/ARCHITECTURE.md: a feature depends only on the core and on the features "below" it, the ones whose
 * main entrypoint comes before its own in core/main/resources/fabric.mod.json. The common code of every feature
 * (src/features/&lt;f&gt;/main/java) may name, by import or written out in full, only classes of those packages.
 */
class FeatureDependenciesTest {
	private static final Pattern REF = Pattern.compile("it\\.trapanimafia\\.([a-z_]+)\\.");
	private static final Path FEATURES = Path.of("src/features");

	/** The features in the order of their main entrypoints (the core first). */
	private static List<String> order() throws IOException {
		try (Reader r = Files.newBufferedReader(FEATURES.resolve("core/main/resources/fabric.mod.json"), StandardCharsets.UTF_8)) {
			List<String> out = new ArrayList<>();
			out.add("core");
			for (var e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("entrypoints").getAsJsonArray("main")) {
				String cls = e.getAsString();
				Matcher m = REF.matcher(cls);
				if (m.lookingAt() && !out.contains(m.group(1))) {
					out.add(m.group(1));
				}
			}
			return out;
		}
	}

	@Test
	void everyFeatureNamesOnlyTheCoreAndTheFeaturesBelowIt() throws IOException {
		List<String> order = order();
		assertTrue(order.size() >= 10, "features in fabric.mod.json: " + order);
		Map<String, TreeSet<String>> wrong = new TreeMap<>();
		for (String feature : order) {
			Path src = FEATURES.resolve(feature).resolve("main/java");
			if (!Files.isDirectory(src)) {
				continue;
			}
			int mine = order.indexOf(feature);
			try (Stream<Path> files = Files.walk(src)) {
				for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
					Matcher m = REF.matcher(Files.readString(file, StandardCharsets.UTF_8));
					while (m.find()) {
						String other = m.group(1);
						int theirs = order.indexOf(other);
						// packages that are not features (the root package, the core's client test helpers) count as core
						if (theirs > mine) {
							wrong.computeIfAbsent(feature + " → " + other, k -> new TreeSet<>()).add(src.relativize(file).toString());
						}
					}
				}
			}
		}
		assertTrue(wrong.isEmpty(), "features that name a feature above them: " + wrong);
	}
}
