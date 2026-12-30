package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What one world must not leave to the next [NC2-4]: every class of the server side that keeps something in a static field is in the list that {@link Sessione} puts back when a world is
 * closed. {@code TRAPANI_STATI}, any value, writes the list again.
 */
class StatiDiPartitaTest {
	private static final Path ROOT = Path.of(System.getProperty("user.dir")), FEATURES = ROOT.resolve(Path.of("src", "features")),
			LIST = FEATURES.resolve(Path.of("core", "main", "resources", "sessione", "stati.txt"));
	/** What is not of a world: the settings, the texts, the map and what is worked out from it for the generator, that other threads read meanwhile. */
	private static final Pattern NOT_OF_A_WORLD = Pattern.compile("it\\.trapanimafia\\.(core\\.(Sessione|Era|DelMondo|Riparo|TrapaniConfig|CoreBootstrap|ModLang|provincia\\.(Comuni|Mappa|Marine|Pendolari|Fermate|Corriere))|dialogue\\.DialogueLibrary"
			+ "|world\\.(CityRepository|Derivato|Preparativi|HorizonModel|TerrainModel|Materiali|MuroBlock|ChiomaBlock)|world\\.(gen|map|geo|city)\\..*)");
	private static final Pattern FIELD = Pattern.compile("(?m)^\\t(?:private |public |protected )?static (final )?(?:volatile )?([A-Za-z_.]+(?:<.*?>)?(?:\\[\\])*)\\s+[A-Za-z_]\\w*(?:\\s*(=[^;]*))?");
	private static final Pattern COLLECTION = Pattern.compile("(?:java\\.util\\.(?:concurrent\\.)?)?\\w*(Map|Set|List|Deque|Queue)\\b.*");

	private static List<String> classes() throws IOException {
		TreeSet<String> out = new TreeSet<>();
		try (Stream<Path> all = Files.walk(FEATURES)) {
			for (Path p : all.filter(f -> f.toString().endsWith(".java") && f.toString().replace('\\', '/').contains("/main/java/")).toList()) {
				String text = Files.readString(p), path = p.toString().replace('\\', '/');
				String name = path.substring(path.indexOf("/main/java/") + 11, path.length() - 5).replace('/', '.');
				if (NOT_OF_A_WORLD.matcher(name).matches()) {
					continue;
				}
				Matcher m = FIELD.matcher(text);
				while (m.find()) {
					boolean fixed = m.group(1) != null;
					String init = m.group(3) == null ? "" : m.group(3);
					if (!fixed || COLLECTION.matcher(m.group(2)).matches() && init.matches("(?s).*(new |newKeySet|synchronized).*") && !init.matches("(?s).*(List|Map|Set)\\.of.*")) {
						out.add(name);
						break;
					}
				}
			}
		}
		return List.copyOf(out);
	}

	@Test
	void theListIsWhole() throws IOException {
		List<String> now = classes();
		assertTrue(now.size() > 120, "the classes with something in a static field: " + now.size());
		if (System.getenv("TRAPANI_STATI") != null) {
			Files.createDirectories(LIST.getParent());
			Files.writeString(LIST, "// the classes that keep something of the world that is open: put back by Sessione when it is closed. Written by StatiDiPartitaTest with TRAPANI_STATI=1\n" + String.join("\n", now) + "\n", StandardCharsets.UTF_8);
		}
		List<String> kept = Files.readAllLines(LIST).stream().filter(l -> !l.isBlank() && !l.startsWith("//")).toList();
		List<String> missing = new ArrayList<>(now), old = new ArrayList<>(kept);
		missing.removeAll(kept);
		old.removeAll(now);
		assertEquals(List.of(), missing, "write the list again with TRAPANI_STATI=1: these keep something in a static field");
		assertEquals(List.of(), old, "write the list again with TRAPANI_STATI=1: these are no more, or keep nothing");
	}

	@Test
	void whatIsWrittenByHandIsThere() throws IOException, ReflectiveOperationException {
		for (String line : Files.readAllLines(FEATURES.resolve(Path.of("core", "client", "resources", "sessione", "stati_client.txt")))) {
			if (line.isBlank() || line.startsWith("//")) {
				continue;
			}
			String[] v = line.split("#");
			String text = null;
			try (Stream<Path> all = Files.walk(FEATURES)) {
				Path p = all.filter(f -> f.toString().replace('\\', '/').endsWith("/" + v[0].replace('.', '/') + ".java")).findFirst().orElseThrow(() -> new IOException("no such class: " + v[0]));
				text = Files.readString(p);
			}
			for (String field : v[1].split(",")) {
				assertTrue(Pattern.compile("static [^=;(]*\\b" + field + "\\b").matcher(text).find(), v[0] + " has no field " + field);
			}
		}
	}

	// ------------------------------------------------------------------ how it works

	/** As a class of the mod: what it starts with, and what a player does with it. */
	static final class Prova {
		static final Map<String, Long> DONE = new HashMap<>();
		static final List<String> PROVIDERS = new ArrayList<>(List.of("one"));
		static final List<String> FIXED = List.of("a", "b");
		static final double[] MOVED = {1, 2};
		static long day = Long.MIN_VALUE;
		static Object shift;
		static Runnable hook = () -> {
		};
		static final Object LOCK = new Object();
	}

	@Test
	void whatAPlayerHasDoneIsForgotten() {
		Prova.PROVIDERS.add("two"); // a feature that starts
		Runnable hook = Prova.hook = () -> {
		};
		Object lock = Prova.LOCK;
		Sessione.Memoria m = Sessione.Memoria.legge("/sessione/prova.txt");
		assertTrue(m.quanti() >= 7, "fields: " + m.quanti());
		Prova.DONE.put("me", 12L);
		Prova.PROVIDERS.clear();
		Prova.MOVED[0] = 77;
		Prova.day = 40;
		Prova.shift = new Object();
		Prova.hook = null;
		m.ridai();
		assertEquals(Map.of(), Prova.DONE);
		assertEquals(List.of("one", "two"), Prova.PROVIDERS);
		assertEquals(List.of("a", "b"), Prova.FIXED);
		assertEquals(1, Prova.MOVED[0]);
		assertEquals(Long.MIN_VALUE, Prova.day);
		assertEquals(null, Prova.shift);
		assertEquals(hook, Prova.hook);
		assertEquals(lock, Prova.LOCK);
	}
}
