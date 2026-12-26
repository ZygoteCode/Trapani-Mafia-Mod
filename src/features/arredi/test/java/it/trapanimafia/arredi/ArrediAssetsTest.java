package it.trapanimafia.arredi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The files of every piece of furniture fit together (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 6.10): the blockstate
 * names a model for every facing (and every part, for the pieces bigger than a block), every model's textures exist
 * and its elements stay inside the block-model limits, the item definition, the loot table (part 0 only for the big
 * pieces) and the name in Italian, English and Sicilian are all there, and the Blockbench project the model comes
 * from is kept in art/blockbench/arredi or, for the pieces of the fronts, in art/blockbench/architettura. A piece in several
 * paints has models that only change the textures of the first paint's; a railing has one model for its front and one for
 * each end (multipart).
 */
class ArrediAssetsTest {
	private static final Path RES = Path.of("src/features/arredi/main/resources");
	private static final Path ASSETS = RES.resolve("assets/trapani_mafia");
	private static final Path LANG = Path.of("src/features/arredi/main/lang");

	private static JsonObject json(Path p) throws IOException {
		return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
	}

	private static List<String> ids() throws IOException {
		try (Stream<Path> files = Files.list(ASSETS.resolve("blockstates"))) {
			return files.map(p -> p.getFileName().toString().replace(".json", "")).sorted().toList();
		}
	}

	private static Path resource(String ref, String folder, String ext) {
		String path = ref.substring(ref.indexOf(':') + 1);
		return ASSETS.resolve(folder).resolve(path + ext);
	}

	/** The models one variant names: a single one, or those among which the game chooses. */
	private static List<String> named(JsonElement variant) {
		List<String> refs = new ArrayList<>();
		for (JsonElement v : variant.isJsonArray() ? variant.getAsJsonArray() : List.of(variant)) {
			refs.add(v.getAsJsonObject().get("model").getAsString());
		}
		return refs;
	}

	/** Every model a piece uses: the ones its blockstate names and the one of its item. */
	private static List<String> models(String id) throws IOException {
		java.util.Set<String> refs = new java.util.LinkedHashSet<>();
		JsonObject state = json(ASSETS.resolve("blockstates/" + id + ".json"));
		if (state.has("multipart")) {
			for (JsonElement part : state.getAsJsonArray("multipart")) {
				refs.addAll(named(part.getAsJsonObject().get("apply")));
			}
		} else {
			for (Map.Entry<String, JsonElement> v : state.getAsJsonObject("variants").entrySet()) {
				refs.addAll(named(v.getValue()));
			}
		}
		refs.add(json(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
		return List.copyOf(refs);
	}

	/** A model with what it takes from the first paint's, when it is one of the others. */
	private static JsonObject model(String ref) throws IOException {
		JsonObject model = json(resource(ref, "models", ".json"));
		String parent = model.get("parent").getAsString();
		if (!parent.startsWith("trapani_mafia:")) {
			return model;
		}
		JsonObject whole = json(resource(parent, "models", ".json"));
		assertFalse(model.has("elements"), ref + ": another paint has no elements of its own");
		if (!model.has("textures")) {
			assertTrue(model.has("display"), ref + ": the same piece, as it hangs from a hand");
			return model(parent);
		}
		for (Map.Entry<String, JsonElement> t : model.getAsJsonObject("textures").entrySet()) {
			assertTrue(whole.getAsJsonObject("textures").has(t.getKey()), ref + ": texture " + t.getKey() + " of " + parent);
			whole.getAsJsonObject("textures").add(t.getKey(), t.getValue());
		}
		return whole;
	}

	/** The parts of a piece bigger than a block (0 for a single block), from its blockstate. */
	private static int parts(JsonObject variants) {
		int parts = 0;
		for (String key : variants.keySet()) {
			for (String property : key.split(",")) {
				if (property.startsWith("part=")) {
					parts = Math.max(parts, Integer.parseInt(property.substring(5)) + 1);
				}
			}
		}
		return parts;
	}

	@Test
	void everyPieceHasAllItsFiles() throws IOException {
		List<String> ids = ids();
		assertTrue(ids.size() >= 19, "pieces: " + ids);
		Map<String, JsonObject> langs = Map.of("it_it", json(LANG.resolve("it_it.json")), "en_us", json(LANG.resolve("en_us.json")),
				"scn_it", json(LANG.resolve("scn_it.json")));
		for (String id : ids) {
			JsonObject blockstate = json(ASSETS.resolve("blockstates/" + id + ".json"));
			int parts = 0;
			if (blockstate.has("multipart")) {
				// a railing: its front in every facing, and either end; the board of a shop has its front lit too; the number of a house
				// its tile and the digits in the places they have when they are one, two or three
				java.util.Set<String> cases = new java.util.TreeSet<>();
				for (JsonElement part : blockstate.getAsJsonArray("multipart")) {
					cases.add(String.valueOf(part.getAsJsonObject().get("when")));
					for (String ref : named(part.getAsJsonObject().get("apply"))) {
						assertTrue(Files.exists(resource(ref, "models", ".json")), id + ": model " + ref);
					}
				}
				assertEquals(id.startsWith("insegna_") ? 16 : id.equals("targa_civico") ? 240 : id.startsWith("balaustra_") || id.equals("recinto_militare") || id.equals("aiuola") ? 5 : 12, cases.size(), id + ": " + cases);
			} else {
				JsonObject variants = blockstate.getAsJsonObject("variants");
				parts = parts(variants);
				// the pieces that open and close, and the lamps, have every variant twice, the pilaster one for each of its lengths
				// (the windows four times: shut or open, with the lamp behind them on or off)
				boolean opens = variants.keySet().stream().anyMatch(k -> k.contains("open=")), lights = variants.keySet().stream().anyMatch(k -> k.contains("lit="));
				List<String> states = opens && lights ? List.of(",open=false,lit=false", ",open=false,lit=true", ",open=true,lit=false", ",open=true,lit=true")
						: opens ? List.of(",open=false", ",open=true")
						: variants.keySet().stream().anyMatch(k -> k.contains("lit=")) ? List.of(",lit=false", ",lit=true")
						: variants.keySet().stream().anyMatch(k -> k.contains("luce=")) ? List.of(",luce=spento", ",luce=rosso", ",luce=giallo", ",luce=verde")
						: variants.keySet().stream().anyMatch(k -> k.contains("tratto=")) ? List.of(",tratto=base", ",tratto=fusto", ",tratto=capitello") : List.of("");
				for (String facing : List.of("north", "east", "south", "west")) {
					for (String state : states) {
						for (int k = 0; k < Math.max(1, parts); k++) {
							String key = "facing=" + facing + state + (parts > 0 ? ",part=" + k : "");
							JsonElement v = variants.get(key);
							assertTrue(v != null, id + " has the variant " + key);
							for (String ref : named(v)) {
								assertTrue(Files.exists(resource(ref, "models", ".json")), id + ": model " + ref);
							}
						}
					}
				}
				assertEquals(4 * states.size() * Math.max(1, parts), variants.size(), id + ": no variant more than its states");
				onePartChanges(id, variants);
			}
			JsonObject item = json(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
			assertTrue(Files.exists(resource(item.get("model").getAsString(), "models", ".json")), id + ": item model");
			JsonObject loot = json(RES.resolve("data/trapani_mafia/loot_table/blocks/" + id + ".json"));
			// the format of 26.4: one "condition" object with a "type"; the old "conditions" list is ignored by the game
			assertFalse(loot.toString().contains("\"conditions\""), id + ": loot table in the old format");
			JsonObject pool = loot.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString(), id + ": loot condition");
			JsonObject entry = pool.getAsJsonArray("entries").get(0).getAsJsonObject();
			assertEquals("trapani_mafia:" + id, entry.get("name").getAsString(), id + ": the block drops itself");
			// a piece made of several blocks drops once, from part 0
			assertEquals(parts > 0, entry.has("condition") && entry.getAsJsonObject("condition").getAsJsonObject("state").get("part").getAsString().equals("0"),
					id + ": loot table of " + (parts > 0 ? "part 0 only" : "the block"));
			langs.forEach((locale, lang) -> assertTrue(lang.has("block.trapani_mafia." + id), id + ": name in " + locale));
			String credit = credit(models(id).getFirst());
			String project = credit.substring(credit.indexOf("art/blockbench/"), credit.indexOf(".bbmodel") + 8);
			assertTrue(Files.exists(Path.of(project)), id + ": Blockbench project " + project);
		}
	}

	private static String credit(String ref) throws IOException {
		JsonObject model = json(resource(ref, "models", ".json"));
		String parent = model.get("parent").getAsString();
		return parent.startsWith("trapani_mafia:") ? credit(parent) : model.get("credit").getAsString();
	}

	/**
	 * The game chooses the look of every block by itself: only one part of a piece may have more than one, or the halves of
	 * a window would not agree.
	 */
	private static void onePartChanges(String id, JsonObject variants) {
		Map<String, List<String>> changing = new java.util.TreeMap<>();
		for (Map.Entry<String, JsonElement> v : variants.entrySet()) {
			if (v.getValue().isJsonArray()) {
				String state = v.getKey().replaceAll(",part=\\d+", "");
				changing.computeIfAbsent(state, k -> new ArrayList<>()).add(v.getKey());
			}
		}
		changing.forEach((state, keys) -> assertEquals(1, keys.size(), id + ", " + state + ": the parts with more than one look are " + keys));
	}

	/** The gozzi (E-57): a kind of boat for each colour, with its texture, its item, its names and its place among the boats of the game. */
	@Test
	void everyGozzoHasItsPaintAndItsItem() throws IOException {
		assertTrue(Files.exists(Path.of("art/blockbench/arredi/gozzo.bbmodel")), "Blockbench project");
		for (String colour : List.of("azzurro", "rosso", "verde", "giallo")) {
			String id = "gozzo_" + colour;
			assertTrue(Files.exists(ASSETS.resolve("textures/entity/" + id + ".png")), id + ": texture");
			assertEquals("trapani_mafia:item/" + id, json(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id + ": item");
			assertTrue(Files.exists(ASSETS.resolve("models/item/" + id + ".json")) && Files.exists(ASSETS.resolve("textures/item/" + id + ".png")), id + ": icon");
			for (String tag : List.of("entity_type/boat", "item/boats")) {
				assertTrue(Files.readString(RES.resolve("data/minecraft/tags/" + tag + ".json")).contains("\"trapani_mafia:" + id + "\""), id + ": tag " + tag);
			}
			for (String locale : List.of("it_it", "en_us", "scn_it")) {
				JsonObject lang = json(LANG.resolve(locale + ".json"));
				assertTrue(lang.has("item.trapani_mafia." + id) && lang.has("entity.trapani_mafia." + id), id + ": names in " + locale);
			}
		}
	}

	@Test
	void everyModelStaysInsideTheBlockModelLimitsAndItsTexturesExist() throws IOException {
		for (String id : ids()) {
			for (String ref : models(id)) {
				JsonObject model = model(ref);
				String name = id + " (" + ref + ")";
				for (Map.Entry<String, JsonElement> t : model.getAsJsonObject("textures").entrySet()) {
					assertTrue(Files.exists(resource(t.getValue().getAsString(), "textures", ".png")), name + ": texture " + t.getValue());
				}
				assertTrue(model.getAsJsonObject("textures").has("particle"), name + ": particle texture");
				assertEquals("minecraft:block/block", model.get("parent").getAsString(), name + ": parent with the display of a block");
				List<String> problems = new ArrayList<>();
				int elements = 0;
				if (!model.has("elements")) {
					// a part of a big piece whose drawing is all in another of its parts
					assertTrue(json(ASSETS.resolve("blockstates/" + id + ".json")).toString().contains("part=1"), name + ": elements");
					continue;
				}
				for (JsonElement e : model.getAsJsonArray("elements")) {
					elements++;
					JsonObject el = e.getAsJsonObject();
					for (String corner : List.of("from", "to")) {
						for (JsonElement c : el.getAsJsonArray(corner)) {
							double v = c.getAsDouble();
							if (v < -16 || v > 32) {
								problems.add(el.get("name") + " " + corner + " " + v);
							}
						}
					}
					if (el.has("light_emission")) {
						int light = el.get("light_emission").getAsInt();
						assertTrue(light >= 0 && light <= 15, name + ": light_emission " + light);
					}
					for (Map.Entry<String, JsonElement> face : el.getAsJsonObject("faces").entrySet()) {
						String texture = face.getValue().getAsJsonObject().get("texture").getAsString();
						assertTrue(texture.startsWith("#") && model.getAsJsonObject("textures").has(texture.substring(1)), name + ": face texture " + texture + " declared");
					}
				}
				assertTrue(elements > 0, name + ": elements");
				assertTrue(problems.isEmpty(), name + ": elements outside -16..32: " + problems);
			}
		}
	}
}
