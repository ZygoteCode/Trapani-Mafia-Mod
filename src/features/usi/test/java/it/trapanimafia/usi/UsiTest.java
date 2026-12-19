package it.trapanimafia.usi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.vehicles.LineBuses;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every piece that has a use exists, every word it says is written, and the small rules of the bins, of the timetables and of the boards hold. */
class UsiTest {
	private static final Path USI = Path.of("src/features/usi/main/java/it/trapanimafia/usi"), LANG = Path.of("src/features/usi/main/lang/it_it.json"),
			STATES = Path.of("src/features/arredi/main/resources/assets/trapani_mafia/blockstates");

	private static JsonObject words() throws IOException {
		return JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** The names between quotes in the calls that give the pieces their uses. */
	@Test
	void thePiecesExist() throws IOException {
		Set<String> blocks = new HashSet<>();
		try (Stream<Path> files = Files.list(STATES)) {
			files.forEach(f -> blocks.add(f.getFileName().toString().replace(".json", "")));
		}
		Set<String> seen = new HashSet<>();
		try (Stream<Path> files = Files.list(USI)) {
			for (Path f : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				String text = Files.readString(f, StandardCharsets.UTF_8);
				Matcher call = Pattern.compile("Usi\\.on\\(.*?\\);\\r?\\n\\t\\t?(?=\\S)", Pattern.DOTALL).matcher(text);
				while (call.find()) {
					String names = call.group();
					names = names.substring(Math.max(0, names.lastIndexOf("}, ")));
					names = names.contains("->") ? names.substring(names.lastIndexOf("), ") + 2) : names;
					Matcher name = Pattern.compile("\"([a-z_]+\\*?)\"").matcher(names);
					while (name.find()) {
						String piece = name.group(1);
						assertTrue(seen.add(piece), "two uses for " + piece);
						assertTrue(piece.endsWith("*") ? blocks.stream().anyMatch(b -> b.startsWith(piece.substring(0, piece.length() - 1))) : blocks.contains(piece), f.getFileName() + ": no block is called " + piece);
					}
				}
			}
		}
		assertTrue(seen.size() > 60, "only " + seen.size() + " pieces found: " + seen);
		for (String piece : Casa.CAPTIONS) {
			assertTrue(blocks.contains(piece), "no block is called " + piece);
			assertTrue(words().has("trapani_mafia.usi.caption." + piece), "nothing to say about " + piece);
			assertTrue(seen.add(piece), "two uses for " + piece);
		}
	}

	@Test
	void theWordsAreWritten() throws IOException {
		JsonObject words = words();
		try (Stream<Path> files = Files.list(USI)) {
			for (Path f : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				Matcher key = Pattern.compile("Usi\\.tell\\(p, (?:[^\"()]|\\([^()]*\\))*\"([a-z_.]+[a-z_])\"").matcher(Files.readString(f, StandardCharsets.UTF_8));
				while (key.find()) {
					assertTrue(words.has("trapani_mafia.usi." + key.group(1)), f.getFileName() + " says " + key.group(1) + ", which is not written");
				}
			}
		}
	}

	@Test
	void theShelvesOfTheLibraryHaveBooks() throws IOException {
		JsonObject words = words();
		for (int n = 1; n <= Mobili.BOOKS; n++) {
			assertTrue(words.has("trapani_mafia.usi.book." + n), "book " + n);
		}
	}

	@Test
	void everythingHasItsBin() {
		Map<String, String> bins = Map.ofEntries(Map.entry("trapani_mafia:giornale", "azzurro"), Map.entry("minecraft:paper", "azzurro"), Map.entry("minecraft:glass_bottle", "verde"), Map.entry("minecraft:iron_ingot", "giallo"),
				Map.entry("minecraft:bucket", "giallo"), Map.entry("trapani_mafia:basilico", "marrone"), Map.entry("minecraft:wheat_seeds", "marrone"), Map.entry("minecraft:leather_boots", "grigio"), Map.entry("trapani_mafia:pupo", "grigio"));
		bins.forEach((id, bin) -> assertEquals(bin, Rifiuti.bin(id, false), id));
		assertEquals("marrone", Rifiuti.bin("trapani_mafia:arancina", true));
		assertEquals("giallo", Rifiuti.colour("cassonetto_giallo"));
		assertEquals(null, Rifiuti.colour("cestino_rifiuti"));
	}

	@Test
	void thePanelOfAStop() {
		Linee.Fermata f = Linee.of("23").stops.get(Linee.of("23").stops.size() / 3);
		int monday = CityCalendar.CYCLE + 21; // of the third week: neither a feast nor summer
		Palina ten = Palina.of("Via", f.x(), f.z(), monday, 10, false, line -> -1);
		assertEquals("inverno", ten.table());
		assertEquals("indicativi", ten.note());
		assertTrue(ten.lines().stream().anyMatch(c -> c.line().equals("23")), "the line that stops there");
		for (Palina.Corsa c : ten.lines()) {
			// what is not in sight, and should be by now, is not promised any more
			assertTrue(c.minutes() >= LineBuses.LEAD && !c.seen(), c.line() + " in " + c.minutes());
			assertTrue(c.after().size() <= Palina.MORE && c.after().stream().allMatch(t -> t.matches("\\d{1,2}:\\d\\d")), c.line() + ": " + c.after());
		}
		// one that is on the road comes first, with the time it really takes
		Palina seen = Palina.of("Via", f.x(), f.z(), monday, 10, false, line -> line.equals("23") ? 3 : -1);
		assertEquals("23", seen.lines().getFirst().line());
		assertTrue(seen.lines().getFirst().seen() && seen.lines().getFirst().minutes() == 3);
		// nobody drives at four in the morning, nor in a strike
		Palina night = Palina.of("Via", f.x(), f.z(), monday, 4, false, line -> -1);
		assertTrue(night.lines().isEmpty() && night.note().equals("notte") && night.first().matches("[67]:\\d\\d"), night.first());
		assertEquals("sciopero", Palina.of("Via", f.x(), f.z(), monday, 10, true, line -> -1).note());
		assertEquals("gratis", Palina.of("Via", Linee.TERMINAL_X, Linee.TERMINAL_Z, CityCalendar.MISTERI_DAY + CityCalendar.CYCLE, 23, false, line -> -1).note());
		assertEquals("0:05", Palina.clock(24 * 60 + 5));
	}

	private static String key(Component c) {
		return c.getContents() instanceof TranslatableContents t ? t.getKey() : null;
	}

	@Test
	void theBoardsAreFull() throws IOException {
		JsonObject words = words();
		for (Luogo place : Luogo.values()) {
			for (int n = 1; n <= Avvisi.SHEETS.get(place); n++) {
				String key = "trapani_mafia.avviso." + place.name().toLowerCase(java.util.Locale.ROOT) + "." + n;
				assertTrue(words.has(key) && words.has(key + ".titolo"), key);
			}
			Set<String> texts = new HashSet<>();
			for (long day = 0; day < CityCalendar.CYCLE; day++) {
				List<Bacheca.Foglio> sheets = Avvisi.of(place, day, 9, 77, List.of());
				assertTrue(sheets.size() >= 4 && sheets.size() <= 6, place + " has " + sheets.size() + " sheets");
				Set<String> once = new HashSet<>();
				for (Bacheca.Foglio f : sheets) {
					assertTrue(words.has(key(f.title())), key(f.title()));
					assertTrue(once.add(key(f.title())), "twice on a board: " + key(f.title()));
					assertFalse(f.lines().isEmpty());
					texts.add(key(f.title()));
				}
			}
			assertTrue(texts.size() >= Avvisi.SHEETS.get(place), place + " shows only " + texts);
		}
	}
}
