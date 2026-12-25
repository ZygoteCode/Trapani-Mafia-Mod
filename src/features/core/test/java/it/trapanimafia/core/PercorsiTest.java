package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The repository is public: no file says where it lies on the computer of who works on it (tools/percorsi.py cleans the projects of Blockbench). */
class PercorsiTest {
	private static final Pattern HOME = Pattern.compile("(?i)[a-z]:[\\\\/]+users[\\\\/]+(?!\\.\\.\\.|tu\\b|<)[a-z0-9]|/(home|Users)/[a-z][a-z0-9_-]+/");

	@Test
	void nobodysFolders() throws IOException {
		List<String> bad = new ArrayList<>();
		for (String root : new String[] {"art", "docs", "tools", "src", "reports"}) {
			try (Stream<Path> files = Files.walk(Path.of(root))) {
				for (Path f : files.filter(Files::isRegularFile).filter(f -> f.toString().matches(".*\\.(bbmodel|json|md|py|java|csv|txt|gradle)")).toList()) {
					var found = HOME.matcher(Files.readString(f, StandardCharsets.UTF_8));
					if (found.find() && !f.endsWith("PercorsiTest.java")) {
						bad.add(f + ": " + found.group());
					}
				}
			}
		}
		assertTrue(bad.isEmpty(), bad.size() + " files say where they are: " + bad.subList(0, Math.min(8, bad.size())));
	}
}
