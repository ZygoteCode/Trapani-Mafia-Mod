package it.trapanimafia.usi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every thing one carries is drawn twice, the icon in the inventory and the thing itself in the hand (tools/gen_oggetti.py), and each piece of both is there. */
class InManoTest {
	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	@Test
	void theThingIsWhereTheIconIs() throws IOException {
		List<Path> models;
		try (Stream<Path> files = Files.walk(Path.of("src/features"))) {
			models = files.filter(f -> f.toString().replace('\\', '/').contains("/models/item/") && f.toString().endsWith("_in_mano.json")).toList();
		}
		assertTrue(models.size() >= 35, "only " + models.size());
		for (Path model : models) {
			String name = model.getFileName().toString().replace("_in_mano.json", "");
			Path assets = model.getParent().getParent().getParent();
			assertTrue(Files.exists(assets.resolve("textures/item/" + name + ".png")) && Files.exists(assets.resolve("textures/item/" + name + "_in_mano.png")), name);
			JsonObject item = read(assets.resolve("items/" + name + ".json")).getAsJsonObject("model");
			assertEquals("minecraft:display_context", item.get("property").getAsString(), name);
			// one that has several looks (in its case, open, ready) chooses among them on both sides
			assertTrue(item.getAsJsonArray("cases").get(0).getAsJsonObject().getAsJsonObject("model").toString().contains("\"trapani_mafia:item/" + name + "\""), name);
			assertTrue(item.getAsJsonObject("fallback").toString().contains("\"trapani_mafia:item/" + name + "_in_mano\""), name);
			JsonObject display = read(model).getAsJsonObject("display");
			for (String where : List.of("firstperson_righthand", "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand", "ground", "fixed")) {
				assertTrue(display.has(where), name + " " + where);
			}
			assertTrue(read(model).getAsJsonArray("elements").size() >= 3, name + " is a thing, not a picture");
		}
	}
}
