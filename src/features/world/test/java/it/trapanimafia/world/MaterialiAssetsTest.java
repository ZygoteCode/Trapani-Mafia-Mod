package it.trapanimafia.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The building materials of Trapani (TF-7) have all their files: blockstate, model, texture, item, loot table in the
 * format of 26.4, the pickaxe tag and the name in Italian, English and Sicilian.
 */
class MaterialiAssetsTest {
	private static final Path RES = Path.of("src/features/world/main/resources");
	private static final Path ASSETS = RES.resolve("assets/trapani_mafia");
	private static final List<String> NAMES = List.of("tufo", "pietra_da_taglio", "intonaco_ocra", "intonaco_crema", "intonaco_rosa",
			"intonaco_bianco", "intonaco_grigio", "pietra_erice", "maiolica_verde", "bugnato_diamante", "lastre_grigie", "basole", "basole_diagonale", "ciottoli", "riquadri_erice", "asfalto",
			"marciapiede", "cordolo", "conci_erice", "megaliti_erice", "maiolica_scacchi", "roccia_erice", "calcarenite", "sale", "lamiera_rossa", "legno_bianco", "legno_azzurro",
			"legno_rosso", "legno_verde", "acciaio_bianco", "acciaio_blu", "intonaco_paglierino", "intonaco_siena", "intonaco_scrostato", "graffiato_avana", "graffiato_sabbia",
			"graffiato_salvia", "bugnato_liscio", "pietra_grigia", "klinker", "piastrelle_facciata", "cemento_facciata", "mattoni_forati", "terrazza_cotto", "terrazza_guaina",
			"autobloccanti", "lastre_banchina", "battuto");
	/** The half slabs of the pavings, laid by the generator on the lower side of the steps of the streets. */
	private static final List<String> SLABS = List.of("lastre_grigie", "basole", "ciottoli", "asfalto", "marciapiede", "conci_erice", "pietra_erice", "roccia_erice",
			"calcarenite", "tufo", "sale", "lamiera_rossa", "legno_bianco", "legno_azzurro", "legno_rosso", "legno_verde", "acciaio_bianco", "acciaio_blu", "marmo", "graniglia", "cotto",
			"autobloccanti", "lastre_banchina", "battuto");

	private static JsonObject json(Path p) throws IOException {
		return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
	}

	/** Every model a block names, with every texture those name, down to the parents of the mod; how many the blockstate names. */
	private static int models(String name) throws IOException {
		java.util.regex.Matcher named = java.util.regex.Pattern.compile("\"model\": \"trapani_mafia:([^\"]+)\"").matcher(Files.readString(ASSETS.resolve("blockstates/" + name + ".json")));
		java.util.Set<String> seen = new java.util.HashSet<>();
		int found = 0;
		while (named.find()) {
			found++;
			for (String model = named.group(1); model != null && seen.add(model); ) {
				Path file = ASSETS.resolve("models/" + model + ".json");
				assertTrue(Files.exists(file), name + ": model " + model);
				JsonObject m = json(file);
				if (m.has("textures")) {
					m.getAsJsonObject("textures").entrySet().forEach(t -> {
						String texture = t.getValue().getAsString();
						assertTrue(!texture.startsWith("trapani_mafia:") || Files.exists(ASSETS.resolve("textures/" + texture.substring(14) + ".png")), name + ": texture " + texture);
					});
				}
				String parent = m.has("parent") ? m.get("parent").getAsString() : "";
				model = parent.startsWith("trapani_mafia:") ? parent.substring(14) : null;
			}
		}
		return found;
	}

	/** The floors of the rooms with the ceiling under them, the thin walls between them, the doors (TF-24). */
	@Test
	void theInsidesHaveAllTheirFiles() throws IOException {
		String pickaxe = Files.readString(RES.resolve("data/minecraft/tags/block/mineable/pickaxe.json")) + Files.readString(RES.resolve("data/minecraft/tags/block/mineable/axe.json"));
		java.util.Map<String, Integer> blocks = new java.util.TreeMap<>(java.util.Map.of("tramezzo", 1 + 4 * Finitura.values().length, "marmo", 1, "graniglia", 1, "cotto", 1,
				"terrazza_cotto_lastra", 6, "terrazza_guaina_lastra", 6, "porta_interna_avorio", 32, "porta_interna_noce", 32, "porta_caposcala", 32));
		for (String floor : List.of("cementine_stella", "cementine_fiore", "cementine_scacchi", "cementine_esagoni", "graniglia", "graniglia_rossa", "ceramica", "gres", "cotto", "marmo", "cemento")) {
			blocks.put("pavimento_" + floor, 3);
			blocks.put("pavimento_" + floor + "_lastra", 6);
		}
		for (java.util.Map.Entry<String, Integer> e : blocks.entrySet()) {
			String name = e.getKey();
			assertEquals(e.getValue(), models(name), name + ": its states");
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")) && Files.exists(RES.resolve("data/trapani_mafia/loot_table/blocks/" + name + ".json")), name);
			assertTrue(pickaxe.contains("\"trapani_mafia:" + name + "\""), name + ": mined with a pickaxe");
			for (String lang : List.of("it_it", "en_us", "scn_it")) {
				assertTrue(json(Path.of("src/features/world/main/lang/" + lang + ".json")).has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
	}

	@Test
	void everyMaterialHasAllItsFiles() throws IOException {
		// the painted boards want an axe, all the rest a pickaxe
		String pickaxe = Files.readString(RES.resolve("data/minecraft/tags/block/mineable/pickaxe.json")) + Files.readString(RES.resolve("data/minecraft/tags/block/mineable/axe.json"));
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject names = json(Path.of("src/features/world/main/lang/" + lang + ".json"));
			for (String name : NAMES) {
				assertTrue(names.has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
		for (String name : NAMES) {
			JsonObject state = json(ASSETS.resolve("blockstates/" + name + ".json"));
			if (state.has("multipart")) {
				// a wall of the houses: its stuff on the sides that look out, a lining on those that look into a room
				assertEquals(1 + 4 * (1 + Finitura.values().length), state.getAsJsonArray("multipart").size(), name + ": the sides of a wall, plain or lined");
			} else {
				// one square, or three among which a wall takes by chance: <name>, <name>_b, <name>_c
				JsonObject variants = state.getAsJsonObject("variants");
				com.google.gson.JsonElement looks = variants.has("") ? variants.get("") : variants.get("altezza=4");
				for (int k = 0; k < 4 && !variants.has(""); k++) {
					// a paving of the streets: whole, two pixels lower where cars go, and the three pieces of a slope
					JsonObject part = json(ASSETS.resolve("models/" + variants.getAsJsonObject("altezza=" + k).get("model").getAsString().substring(14) + ".json"));
					assertEquals(new int[] {4, 8, 12, 14}[k], part.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonArray("to").get(1).getAsInt(), name + ": how high");
				}
				List<com.google.gson.JsonElement> squares = looks.isJsonArray() ? looks.getAsJsonArray().asList() : List.of(looks);
				for (int k = 0; k < squares.size(); k++) {
					String square = name + (k == 0 ? "" : k == 1 ? "_b" : "_c");
					assertEquals("trapani_mafia:block/materiali/" + square, squares.get(k).getAsJsonObject().get("model").getAsString(), name + ": blockstate");
				}
			}
			models(name);
			JsonObject m = json(ASSETS.resolve("models/block/materiali/" + name + ".json"));
			assertEquals(name.startsWith("terrazza_") ? "minecraft:block/cube_bottom_top" : "minecraft:block/cube_all", m.get("parent").getAsString(), name + ": model");
			assertTrue(Files.exists(ASSETS.resolve("textures/block/materiali/" + name + ".png")), name + ": texture");
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")), name + ": item");
			JsonObject loot = json(RES.resolve("data/trapani_mafia/loot_table/blocks/" + name + ".json"));
			assertEquals("minecraft:survives_explosion", loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonObject("condition")
					.get("type").getAsString(), name + ": loot in the 26.4 format");
			assertTrue(pickaxe.contains("trapani_mafia:" + name), name + ": mined with a pickaxe");
		}
	}

	@Test
	void everyPavingHasItsHalfSlab() throws IOException {
		// the painted boards want an axe, all the rest a pickaxe
		String pickaxe = Files.readString(RES.resolve("data/minecraft/tags/block/mineable/pickaxe.json")) + Files.readString(RES.resolve("data/minecraft/tags/block/mineable/axe.json"));
		String slabsTag = Files.readString(RES.resolve("data/minecraft/tags/block/slabs.json"));
		for (String paving : SLABS) {
			String name = paving + "_lastra";
			JsonObject variants = json(ASSETS.resolve("blockstates/" + name + ".json")).getAsJsonObject("variants");
			assertEquals("trapani_mafia:block/materiali/" + name, variants.getAsJsonObject("type=bottom").get("model").getAsString(), name);
			assertEquals("trapani_mafia:block/materiali/" + name + "_top", variants.getAsJsonObject("type=top").get("model").getAsString(), name);
			assertEquals("trapani_mafia:block/materiali/" + paving, variants.getAsJsonObject("type=double").get("model").getAsString(),
					name + ": the double slab is the paving itself");
			assertEquals("minecraft:block/slab", json(ASSETS.resolve("models/block/materiali/" + name + ".json")).get("parent").getAsString(), name);
			assertEquals("minecraft:block/slab_top", json(ASSETS.resolve("models/block/materiali/" + name + "_top.json")).get("parent").getAsString(), name);
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")), name + ": item");
			JsonObject modifier = json(RES.resolve("data/trapani_mafia/loot_table/blocks/" + name + ".json")).getAsJsonArray("pools").get(0)
					.getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("modifier").get(0).getAsJsonObject();
			assertEquals(2, modifier.get("count").getAsInt(), name + ": a double slab gives two");
			assertTrue(pickaxe.contains("trapani_mafia:" + name) && slabsTag.contains("trapani_mafia:" + name), name + ": tags");
			for (String lang : List.of("it_it", "en_us", "scn_it")) {
				assertTrue(json(Path.of("src/features/world/main/lang/" + lang + ".json")).has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
	}

	/** The linings have a model for each wall the generator can ask for (RivestimentoBlock.Muro), and nothing more. */
	@Test
	void everyWallHasItsLining() throws IOException {
		java.util.Set<String> walls = new java.util.TreeSet<>();
		for (String key : json(ASSETS.resolve("blockstates/rivestimento.json")).getAsJsonObject("variants").keySet()) {
			walls.add(key.substring(key.indexOf("muro=") + 5));
		}
		java.util.Set<String> asked = new java.util.TreeSet<>();
		for (RivestimentoBlock.Muro m : RivestimentoBlock.Muro.values()) {
			asked.add(m.getSerializedName());
			assertTrue(Files.exists(ASSETS.resolve("blockstates/" + m.getSerializedName() + ".json")), m + ": the wall itself");
		}
		assertEquals(asked, walls);
	}

	/** The families written by tools/gen_materiali_files.py: every state has its model, every model its textures, every block its names and tags. */
	@Test
	void theFamiliesOfStairsWallsAndTilesAreWhole() throws IOException {
		// the painted boards want an axe, all the rest a pickaxe
		String pickaxe = Files.readString(RES.resolve("data/minecraft/tags/block/mineable/pickaxe.json")) + Files.readString(RES.resolve("data/minecraft/tags/block/mineable/axe.json"));
		for (String name : List.of("conci_erice_scala", "pietra_erice_scala", "pietra_erice_muretto", "coppi", "coppi_lastra", "coppi_scala", "coppi_vecchi",
				"coppi_vecchi_lastra", "coppi_vecchi_scala", "tufo_scala", "tufo_muretto", "parapetto_mura", "sale_scala", "lamiera_rossa_scala", "legno_bianco_scala", "legno_azzurro_scala",
				"legno_rosso_scala", "legno_verde_scala", "acciaio_bianco_scala", "acciaio_blu_scala", "solaio", "solaio_lampada", "copertina", "cornicione", "volta", "rivestimento", "porta_noce",
				"porta_verde", "porta_alluminio")) {
			String tag = name.equals("solaio") ? "slabs" : name.equals("cornicione") || name.equals("volta") ? "stairs" : name.equals("porta_alluminio") ? "doors" : name.startsWith("porta_") ? "wooden_doors" : name.endsWith("_scala") ? "stairs" : name.endsWith("_muretto") ? "walls" : name.endsWith("_lastra") ? "slabs" : null;
			String state = Files.readString(ASSETS.resolve("blockstates/" + name + ".json"));
			java.util.regex.Matcher models = java.util.regex.Pattern.compile("\"model\": \"trapani_mafia:([^\"]+)\"").matcher(state);
			int found = 0;
			while (models.find()) {
				found++;
				String model = Files.readString(ASSETS.resolve("models/" + models.group(1) + ".json")).replaceAll("\"parent\": \"[^\"]+\"", "");
				java.util.regex.Matcher textures = java.util.regex.Pattern.compile("\"trapani_mafia:(block/materiali/[^\"]+)\"").matcher(model);
				while (textures.find()) {
					assertTrue(Files.exists(ASSETS.resolve("textures/" + textures.group(1) + ".png")), name + ": " + textures.group(1));
				}
			}
			assertEquals(name.startsWith("porta_") ? 32 : name.equals("rivestimento") ? 80 : name.equals("solaio") ? 3 : name.equals("solaio_lampada") || name.equals("copertina") ? 1
					: name.endsWith("_scala") || name.equals("cornicione") || name.equals("volta") ? 40 : name.endsWith("_muretto") ? 9 : name.endsWith("_lastra") ? 6 : name.equals("parapetto_mura") ? 1 : 2, found, name + ": its states");
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")) && Files.exists(RES.resolve("data/trapani_mafia/loot_table/blocks/" + name + ".json")), name);
			assertTrue(pickaxe.contains("\"trapani_mafia:" + name + "\""), name + ": mined with a pickaxe");
			if (tag != null) {
				assertTrue(Files.readString(RES.resolve("data/minecraft/tags/block/" + tag + ".json")).contains("\"trapani_mafia:" + name + "\""), name + ": tag");
			}
			for (String lang : List.of("it_it", "en_us", "scn_it")) {
				assertTrue(json(Path.of("src/features/world/main/lang/" + lang + ".json")).has("block.trapani_mafia." + name), name + ": name in " + lang);
			}
		}
	}
}
