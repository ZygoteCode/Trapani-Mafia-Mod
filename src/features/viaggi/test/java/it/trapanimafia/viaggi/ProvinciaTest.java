package it.trapanimafia.viaggi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pages of the province and the trips to its comuni: every page complete and with sources, every trip with its postcard and a page behind it. */
class ProvinciaTest {
	private static final Path PAGES = Path.of("src", "features", "memoria", "client", "resources", "assets", "trapani_mafia", "memoria");
	private static final Path ASSETS = Path.of("src", "features", "viaggi", "main", "resources", "assets", "trapani_mafia");

	@Test
	void everyPageIsCompleteWithSources() throws IOException {
		Set<String> ids = new HashSet<>();
		int comuni = 0;
		for (String file : new String[] {"provincia_ae.json", "provincia_so.json", "provincia_eb.json"}) {
			JsonObject o = JsonParser.parseString(Files.readString(PAGES.resolve(file), StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : o.getAsJsonArray("comuni")) {
				JsonObject c = e.getAsJsonObject();
				String id = c.get("id").getAsString();
				assertTrue(ids.add(id), "one page per comune: " + id);
				JsonObject sections = c.getAsJsonObject("sections");
				assertEquals(10, sections.size(), id + ": the ten sections");
				for (String s : sections.keySet()) {
					assertFalse(sections.getAsJsonObject(s).get("it").getAsString().isBlank(), id + "/" + s + " it");
					assertFalse(sections.getAsJsonObject(s).get("en").getAsString().isBlank(), id + "/" + s + " en");
				}
				assertTrue(c.getAsJsonArray("sources").size() >= 3, id + ": at least three sources");
				for (JsonElement src : c.getAsJsonArray("sources")) {
					assertTrue(src.getAsJsonObject().get("url").getAsString().startsWith("https://"), id + ": https sources");
				}
				comuni++;
			}
		}
		assertEquals(24, comuni, "the 24 comuni of the province besides Trapani");
		for (String id : Provincia.TRIPS.keySet()) {
			assertTrue(ids.contains(id), "a page behind the trip to " + id);
		}
	}

	@Test
	void everyTripHasItsPostcard() throws IOException {
		assertEquals(18, Provincia.TRIPS.size());
		String lang = Files.readString(Path.of("src", "features", "viaggi", "main", "lang", "it_it.json"), StandardCharsets.UTF_8);
		for (var e : Provincia.TRIPS.entrySet()) {
			String id = e.getKey();
			assertTrue(Files.exists(ASSETS.resolve("textures/gui/cartoline/" + id + ".png")), "the picture of " + id);
			assertTrue(Files.exists(ASSETS.resolve("textures/item/cartolina_" + id + ".png")), "the icon of " + id);
			assertTrue(Files.exists(ASSETS.resolve("items/cartolina_" + id + ".json")), "the item model of " + id);
			assertTrue(lang.contains("\"item.trapani_mafia.cartolina_" + id + "\""), "the name of the postcard of " + id);
			assertTrue(e.getValue().byTicket(), id + " is reached with a ticket");
			assertTrue(e.getValue().minutes() > 0);
		}
		assertEquals("ferry", Provincia.TRIPS.get("pantelleria").travel(), "Pantelleria by the night ferry");
	}
}
