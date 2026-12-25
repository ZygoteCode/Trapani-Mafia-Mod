package it.trapanimafia.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The leaves of the trees of Trapani (TF-13) have all their files (blockstate, model without a tint, texture, item, name
 * in Italian, English and Sicilian), and their textures have gaps, so the game draws the crowns cut out.
 */
class VerdeAssetsTest {
	private static final Path ASSETS = Path.of("src/features/world/main/resources/assets/trapani_mafia");
	private static final List<String> NAMES = List.of("foglie_eritrina", "foglie_ficus", "foglie_olivo", "foglie_palma",
			"foglie_palma_secca", "foglie_oleandro", "foglie_pino", "foglie_agrumi", "foglie_siepe");

	/** Those the fires of the summer can go over (tools/tinte_fuoco.py). */
	private static final List<String> BURN = List.of("foglie_ficus", "foglie_olivo", "foglie_pino", "foglie_agrumi", "foglie_oleandro");

	private static JsonObject json(Path p) throws IOException {
		return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
	}

	@Test
	void everyLeafHasAllItsFiles() throws IOException {
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject names = json(Path.of("src/features/world/main/lang/" + lang + ".json"));
			for (String name : NAMES) {
				assertTrue(names.has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
		for (String name : NAMES) {
			String model = json(ASSETS.resolve("blockstates/" + name + ".json")).getAsJsonObject("variants").getAsJsonObject("")
					.get("model").getAsString();
			assertEquals("trapani_mafia:block/verde/" + name, model, name + ": blockstate");
			JsonObject m = json(ASSETS.resolve("models/block/verde/" + name + ".json"));
			// painted as they are, never with the tint of the biome: those a fire can blacken take a colour, and the mod gives them its own, white where nothing has burnt
			boolean burns = BURN.contains(name);
			assertEquals(burns ? "minecraft:block/leaves" : "minecraft:block/cube_all", m.get("parent").getAsString(), name + ": the model for its tint");
			if (burns) {
				String white = Files.readString(Path.of("src/features/provincia/client/java/it/trapanimafia/provincia/client/fuoco/Bruciato.java")).lines()
						.filter(l -> l.contains("Verde." + name.toUpperCase(java.util.Locale.ROOT))).findFirst().orElse("");
				assertTrue(!white.isEmpty(), name + ": has no colour of its own (Bruciato), it would take that of the biome");
			}
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")), name + ": item");
		}
	}

	/** The palms (tools/gen_palme.py): for each part of a crown and each way it may face a model, whose sheets stay within a block of it; the trunks, the hedge. */
	@Test
	void thePalmsHaveAllTheirParts() throws IOException {
		java.util.Map<String, Integer> crowns = java.util.Map.of("chioma_dattero", it.trapanimafia.world.gen.Chiome.DATTERO.length, "chioma_canarie", it.trapanimafia.world.gen.Chiome.CANARIE.length,
				"chioma_washingtonia", it.trapanimafia.world.gen.Chiome.WASHINGTONIA.length, "palma_nana", 1);
		for (java.util.Map.Entry<String, Integer> e : crowns.entrySet()) {
			JsonObject variants = json(ASSETS.resolve("blockstates/" + e.getKey() + ".json")).getAsJsonObject("variants");
			assertEquals(4 * e.getValue(), variants.size(), e.getKey() + ": its states");
			int sheets = 0;
			for (String key : variants.keySet()) {
				if (!key.startsWith("facing=north")) {
					continue;
				}
				JsonObject model = json(ASSETS.resolve("models/" + variants.getAsJsonObject(key).get("model").getAsString().substring(14) + ".json"));
				for (var texture : model.getAsJsonObject("textures").entrySet()) {
					assertTrue(Files.exists(ASSETS.resolve("textures/" + texture.getValue().getAsString().substring(14) + ".png")), e.getKey() + ": " + texture);
				}
				for (var element : model.getAsJsonArray("elements")) {
					sheets++;
					for (String end : List.of("from", "to")) {
						for (var v : element.getAsJsonObject().getAsJsonArray(end)) {
							assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32, e.getKey() + " " + key + ": " + element);
						}
					}
				}
			}
			assertTrue(sheets >= 60, e.getKey() + ": " + sheets + " sheets");
		}
		for (String name : List.of("tronco_dattero", "tronco_canarie", "tronco_washingtonia", "siepe", "palma_nana")) {
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")) && Files.exists(ASSETS.resolve("models/block/verde/" + name + ".json")), name);
		}
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject names = json(Path.of("src/features/world/main/lang/" + lang + ".json"));
			for (String name : List.of("chioma_dattero", "chioma_canarie", "chioma_washingtonia", "palma_nana", "tronco_dattero", "tronco_canarie", "tronco_washingtonia", "siepe")) {
				assertTrue(names.has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
	}

	@Test
	void theCrownsAreCutOut() throws IOException {
		for (String name : NAMES) {
			BufferedImage img = ImageIO.read(ASSETS.resolve("textures/block/verde/" + name + ".png").toFile());
			assertEquals(16, img.getWidth(), name);
			int clear = 0, leaf = 0;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					int a = img.getRGB(x, y) >>> 24;
					if (a == 0) {
						clear++;
					} else if (a == 255) {
						leaf++;
					}
				}
			}
			assertTrue(clear >= 8 && leaf >= 96 && clear + leaf == 256, name + ": " + clear + " gaps, " + leaf + " leaf pixels, nothing half clear");
		}
	}
}
