package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every item of the mod shows something: each model an item definition names (assets/trapani_mafia/items) is a model of some feature, and each flat icon
 * model has its picture. Without it the inventory shows the purple and black squares (it happened to the cuoppu and the caldo freddo).
 */
class ModelliOggettiTest {
	private static final Pattern MODEL = Pattern.compile("\"trapani_mafia:item/([a-z0-9_/]+)\"");

	@Test
	void everyItemHasItsModel() throws IOException {
		Set<String> models = new HashSet<>(), pictures = new HashSet<>();
		List<Path> items = new ArrayList<>(), flat = new ArrayList<>();
		try (Stream<Path> all = Files.walk(Path.of("src", "features"))) {
			for (Path p : (Iterable<Path>) all.filter(Files::isRegularFile)::iterator) {
				String s = p.toString().replace('\\', '/'), name = p.getFileName().toString();
				if (s.contains("/assets/trapani_mafia/models/item/") && name.endsWith(".json")) {
					models.add(s.substring(s.indexOf("/models/item/") + "/models/item/".length(), s.length() - 5));
					flat.add(p);
				} else if (s.contains("/assets/trapani_mafia/textures/item/") && name.endsWith(".png")) {
					pictures.add(s.substring(s.indexOf("/textures/item/") + "/textures/item/".length(), s.length() - 4));
				} else if (s.contains("/assets/trapani_mafia/items/") && name.endsWith(".json")) {
					items.add(p);
				}
			}
		}
		List<String> missing = new ArrayList<>();
		for (Path p : items) {
			Matcher m = MODEL.matcher(Files.readString(p, StandardCharsets.UTF_8));
			while (m.find()) {
				if (!models.contains(m.group(1))) {
					missing.add(p.getFileName() + " -> " + m.group(1));
				}
			}
		}
		assertTrue(items.size() > 40, "the items of the mod: " + items.size());
		assertTrue(missing.isEmpty(), "items without their model: " + missing);
		List<String> blank = new ArrayList<>();
		for (Path p : flat) {
			Matcher m = MODEL.matcher(Files.readString(p, StandardCharsets.UTF_8));
			while (m.find()) {
				if (!pictures.contains(m.group(1))) {
					blank.add(p.getFileName() + " -> " + m.group(1));
				}
			}
		}
		assertTrue(blank.isEmpty(), "item models without their picture: " + blank);
	}
}
