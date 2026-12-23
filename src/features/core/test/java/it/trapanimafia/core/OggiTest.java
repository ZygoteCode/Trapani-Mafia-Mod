package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is done once a day is written in the world [NC3-308]. */
class OggiTest {
	@Test
	void aDayIsADay() {
		Oggi work = new Oggi("prova"), other = new Oggi("altro");
		UUID who = new UUID(1, 2);
		assertNull(work.get(who));
		assertEquals(-1, work.getOrDefault(who, -1));
		assertNull(work.put(who, 40));
		assertEquals(40L, work.put(who, 41));
		assertEquals(41, work.getOrDefault(who, -1));
		assertNull(other.get(who));
	}

	/** Nobody goes back to a map in memory for what is paid once a day. */
	@Test
	void nobodyKeepsItInMemory() throws IOException {
		Pattern alone = Pattern.compile("static final Map<(UUID|String), Long> (WORKED|FATTO|FATTI|PAGATI)\\b");
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			List<Path> wrong = all.filter(p -> p.toString().endsWith(".java") && p.toString().contains("main")).filter(p -> {
				try {
					return alone.matcher(Files.readString(p)).find();
				} catch (IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			}).toList();
			assertTrue(wrong.isEmpty(), wrong.toString());
		}
	}
}
