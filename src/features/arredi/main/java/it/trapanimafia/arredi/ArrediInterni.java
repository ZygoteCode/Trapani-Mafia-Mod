package it.trapanimafia.arredi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What stands inside the houses, the shops and the offices (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 3): some hundred
 * blocks from one list, {@code data/trapani_mafia/arredi/interni.json}, which tools/sync_arredi.py writes from the catalogue
 * (tools/arredi_interni.py) and from the models: the cells a piece takes, its shape in each, its sound, its light. The generator
 * reads the same list to know how much room a piece wants.
 */
public final class ArrediInterni {
	public static final String LIST = "/data/trapani_mafia/arredi/interni.json";
	private static final Map<String, Block> PIECES = new LinkedHashMap<>();
	private static final Map<Block, Double> SEATS = new LinkedHashMap<>();
	/** The pieces with words on them. */
	static final java.util.Set<Block> WRITTEN = new java.util.LinkedHashSet<>();
	/** The shop windows that know whose they are. */
	static final java.util.Set<Block> SHOPS = new java.util.LinkedHashSet<>();

	private ArrediInterni() {
	}

	/** Every piece by its name, in the order of the catalogue. */
	public static Map<String, Block> all() {
		return Collections.unmodifiableMap(PIECES);
	}

	/** How high one sits on a piece, in blocks; 0 for what is no seat. */
	public static double seat(Block block) {
		return SEATS.getOrDefault(block, 0.0);
	}

	static void seat(Block block, double pixels) {
		SEATS.put(block, pixels / 16);
	}

	static void register() {
		JsonArray pieces;
		try (InputStream in = ArrediInterni.class.getResourceAsStream(LIST)) {
			if (in == null) {
				throw new IllegalStateException("missing " + LIST);
			}
			pieces = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("pieces");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		for (JsonElement e : pieces) {
			JsonObject piece = e.getAsJsonObject();
			String id = piece.get("id").getAsString();
			JsonArray cells = piece.getAsJsonArray("parts"), boxes = piece.getAsJsonArray("boxes");
			int[][] parts = new int[cells.size()][];
			VoxelShape[] shapes = new VoxelShape[parts.length];
			for (int k = 0; k < parts.length; k++) {
				JsonArray c = cells.get(k).getAsJsonArray(), b = boxes.get(k).getAsJsonArray();
				parts[k] = new int[] {c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()};
				shapes[k] = Block.box(b.get(0).getAsDouble(), b.get(1).getAsDouble(), b.get(2).getAsDouble(), b.get(3).getAsDouble(), b.get(4).getAsDouble(), b.get(5).getAsDouble());
			}
			int light = piece.has("light") ? piece.get("light").getAsInt() : 0;
			boolean soft = piece.has("soft");
			String kind = piece.has("made") ? piece.get("made").getAsString() : "";
			Scritto.Strip strip = piece.has("text") ? strip(piece.getAsJsonObject("text")) : null;
			Block block = ArrediFeature.register(id, sound(piece.get("sound").getAsString()), piece.get("hard").getAsFloat(), p -> {
				BlockBehaviour.Properties properties = soft ? p.noCollision() : p;
				ArredoBlock made = switch (kind) {
					case "semaforo" -> SemaforoBlock.light(properties.lightLevel(ArrediFeature.lastPartLight(6)).pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
					case "scritta" -> parts.length > 1 ? TargaBlock.Grande.create(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes, strip) : new TargaBlock(properties, shapes[0], strip);
					case "insegna" -> new InsegnaBlock(properties, shapes[0], light, strip);
					case "bandiera" -> new BandieraBlock(properties, shapes[0], light);
					case "civico" -> new CivicoBlock(properties, shapes[0]);
					case "vetrina" -> VetrinaBlock.shop(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
					case "citofono" -> new CitofonoBlock(properties, shapes[0]);
					case "fontanella" -> new FontanellaBlock(properties, shapes[0]);
					case "ombrellone" -> MultiArredoBlock.openable(properties.pushReaction(PushReaction.IMMOVEABLE), parts, SoundEvents.BUNDLE_REMOVE_ONE, SoundEvents.BUNDLE_INSERT, shapes, shapes);
					case "tenda" -> TendaBlock.tenda(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
					case "aiuola" -> new AiuolaBlock(properties, shapes[0]);
					case "balaustra" -> new BalaustraBlock(properties, shapes[0]);
					case "fondale" -> parts.length > 1 ? FondaleBlock.Grande.relitto(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes) : new FondaleBlock(properties, shapes[0]);
					case "portale" -> new PortaleBlock(properties.noCollision(), shapes[0]);
					case "statua" -> StatuaBlock.statua(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
					case "doccia" -> DocciaBlock.shower(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
					default -> null;
				};
				if (made != null) {
					return made;
				}
				if (id.equals("ascensore")) {
					made = AscensoreBlock.create(properties.pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
				} else if (piece.has("window")) {
					made = FinestraBlock.window(properties.pushReaction(PushReaction.IMMOVEABLE), parts, null, null, shapes, null);
				} else if (parts.length > 1) {
					made = MultiArredoBlock.create((light > 0 ? properties.lightLevel(ArrediFeature.lastPartLight(light)) : properties).pushReaction(PushReaction.IMMOVEABLE), parts, shapes);
				} else if (piece.has("switch")) {
					made = new AccendibileBlock(properties, shapes[0], light);
				} else {
					made = new ArredoBlock(light > 0 ? properties.lightLevel(state -> light) : properties, shapes[0]);
				}
				return piece.has("walk") ? made.thin() : made;
			});
			PIECES.put(id, block);
			if (piece.has("hidden")) {
				it.trapanimafia.core.TrapaniItems.nascondi(block.asItem()); // only drawn, in the place of another
			}
			if (strip != null) {
				WRITTEN.add(block);
			}
			if (block instanceof VetrinaBlock) {
				SHOPS.add(block);
			}
			if (piece.has("seat")) {
				SEATS.put(block, piece.get("seat").getAsDouble() / 16);
			}
		}
	}

	private static Scritto.Strip strip(JsonObject text) {
		JsonArray at = text.getAsJsonArray("at"), size = text.getAsJsonArray("size");
		return new Scritto.Strip(text.get("part").getAsInt(), at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble(), size.get(0).getAsDouble(), size.get(1).getAsDouble(),
				text.has("back") ? text.get("back").getAsDouble() : Double.NaN, 0xFF000000 | Integer.parseInt(text.get("ink").getAsString().substring(1), 16), text.get("font").getAsString(),
				text.has("bright"), text.has("words") ? text.getAsJsonArray("words").asList().stream().map(com.google.gson.JsonElement::getAsString).toList() : java.util.List.of());
	}

	private static ResourceKey<BlockSoundSet> sound(String name) {
		return switch (name) {
			case "stone" -> BlockSoundSets.STONE;
			case "metal" -> BlockSoundSets.METAL;
			case "glass" -> BlockSoundSets.GLASS;
			case "wool" -> BlockSoundSets.WOOL;
			default -> BlockSoundSets.WOOD;
		};
	}
}
