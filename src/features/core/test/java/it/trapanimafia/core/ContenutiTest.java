package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The check before every release (docs/studi/MAFIA_E_ANTIMAFIA.md, 5.7), as far as a machine can make it: no real boss in any word of the mod (lang files and
 * dialogues), no affiliation rite or jargon, no weapon and no drug in what the people say. What only people can check (the Sicilian of a speaker of the place,
 * the sources of the Memoria) is in docs/CONTROLLO_CONTENUTI.md.
 */
class ContenutiTest {
	/** Words of the rites and of the jargon of the real organisations, and of the violence the mod never shows. In small letters. */
	private static final List<String> NEVER = List.of("punciuta", "santino bruciato", "uomo d'onore", "omu d'onuri", "cosa nostra", "picciotto d'onore",
			"pistola", "lupara", "kalashnikov", "tritolo", "cocaina", "eroina", "droga");

	private static List<Path> texts() throws IOException {
		List<Path> out = new ArrayList<>();
		try (Stream<Path> all = Files.walk(Path.of("src", "features"))) {
			all.filter(p -> p.toString().endsWith(".json") && (p.toString().contains("lang") || p.toString().contains("dialogue")
					// the pages of the province (phase 12): documentary, with sources, and still without the names of the bosses
					|| p.getFileName().toString().startsWith("provincia_") || p.getFileName().toString().equals("cronologie.json"))).forEach(out::add);
		}
		return out;
	}

	@Test
	void noRealBossAnywhere() throws IOException {
		List<String> found = new ArrayList<>();
		for (Path p : texts()) {
			String text = Files.readString(p, StandardCharsets.UTF_8);
			for (String line : text.split("\n")) {
				if (NomiBloccati.contains(line)) {
					found.add(p + ": " + line.trim());
				}
			}
		}
		assertTrue(found.isEmpty(), "real names in the mod: " + found);
	}

	@Test
	void noRitesNoWeaponsNoDrugs() throws IOException {
		List<String> found = new ArrayList<>();
		for (Path p : texts()) {
			if (p.getFileName().toString().startsWith("provincia_") || p.getFileName().toString().equals("cronologie.json")) {
				continue; // documentary pages with sources may quote the name of the organisation, as in the slogans of the marches against it
			}
			String text = Files.readString(p, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
			// the module of who has a licence (phase 29) names what one shoots at paper with, and nothing else of the list; what it may not say is in ArmiBaseTest
			boolean licensed = p.toString().replace('\\', '/').contains("features/armi/");
			for (String w : NEVER) {
				if (text.contains(w) && !(licensed && w.equals("pistola"))) {
					found.add(p.getFileName() + ": " + w);
				}
			}
		}
		assertTrue(found.isEmpty(), "words the mod never uses: " + found);
	}

	/** Names of medicines and of what is in them, tools and procedures: the health service of the game speaks as a waiting room does (phase 27). In small letters. */
	private static final List<String> MEDICINE = List.of("paracetamol", "ibuprofen", "aspirina", "acetilsalicilic", "tachipirina", "morfina", "adrenalina", "epinefrin", "insulina", "cortison", "amoxicillin", "penicillin", "antibiotic", "anestetic", "eparina", "atropin",
			"diazepam", "benzodiazep", "oppioid", "metadone", "naloxon", "principio attivo", "posologia", "milligramm", "trombolis", "angioplast", "intubazion", "defibrillazion", "laringoscop", "bisturi", "siringa", "emorragia", "suturare");

	/** Real vehicles, aircraft and weapons, and what one should not learn from a game about any of them: the armed forces of the mod are barracks, ceremonies, work and help (phase 28). In small letters. */
	private static final List<String> FORZE = List.of("eurofighter", "typhoon", "f-35", "f35", "tornado ids", "blindo centauro", "vtlm", "vbm", "carro ariete", "leopard", "abrams", "stinger", "aspide", "beretta", "heckler", "calibro", "munizion", "proiettil", "cartucci", "esplosiv", "detonator", "innesc",
			"mina antiuomo", "bomba a mano", "polveriera", "armeria", "santabarbara delle", "missil", "mitragliat", "mortai", "gittata", "raggio d'azione", "frequenza radar", "nemico da", "uccidere", "ammazzare");

	@Test
	void nothingMilitaryOneCouldLearnFrom() throws IOException {
		List<String> found = new ArrayList<>();
		List<Path> all = new ArrayList<>(List.of(Path.of("src", "features", "world", "main", "resources", "data", "trapani_mafia", "city", "zone_militari.json")));
		try (Stream<Path> own = Files.walk(Path.of("src", "features", "forze", "main"))) {
			own.filter(p -> p.toString().endsWith(".json") && (p.toString().contains("lang") || p.toString().contains("data"))).forEach(all::add);
		}
		for (Path p : all) {
			String text = Files.readString(p, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
			for (String w : FORZE) {
				if (text.contains(w)) {
					found.add(p + ": " + w);
				}
			}
		}
		assertTrue(all.size() >= 4 && found.isEmpty(), "what the mod does not tell: " + found);
	}

	@Test
	void noMedicineOneCouldLearnFrom() throws IOException {
		java.util.regex.Pattern dose = java.util.regex.Pattern.compile("\\b\\d+[.,]?\\d* ?(mg|mcg|ml|cc|grammi|gocce|compresse|fiale)\\b");
		List<String> found = new ArrayList<>();
		for (Path p : texts()) {
			String text = Files.readString(p, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
			for (String w : MEDICINE) {
				if (text.contains(w)) {
					found.add(p + ": " + w);
				}
			}
			if (p.toString().contains("sanita") && dose.matcher(text).find()) {
				found.add(p + ": a dose");
			}
		}
		assertTrue(found.isEmpty(), "medicine the mod never teaches: " + found);
	}
}
