package it.trapanimafia.arredi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * No model of a block draws a face nobody can see ([NC2-30]): one covered whole by another piece of the same model, or one on the edge of the block without the side it is on, which the
 * game would draw behind a wall too. Whoever makes a new model runs {@code tools/facce_nascoste.py} after it.
 */
class FacceNascosteTest {
	private static final double E = 1e-4;
	/** What hangs on a wall (tools/facce_nascoste.py, AL_MURO), but for the pictures of it in the hand. */
	private static final java.util.regex.Pattern ON_A_WALL = java.util.regex.Pattern.compile("^(finestra|portafinestra|monofora|bifora|trifora|loggia|portale|portone|balcone|marcapiano|arco|colonne|"
			+ "rilievo|cornic|insegna|lanterna_braccio|bottega_aperta|vetrina|rosone|persiana|tenda_perline|targa|cassetta_lettere|cassetta_postale|albo_pretorio|tabella|edicola_votiva)(_(?!.*inventario)|\\.)");
	private static final List<Path> ASSETS = new ArrayList<>();
	private static final Map<String, Boolean> OPAQUE = new HashMap<>();
	private static final Map<String, JsonObject> MODELS = new HashMap<>();

	private static JsonObject read(Path p) {
		return MODELS.computeIfAbsent(p.toString(), k -> {
			try {
				return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	private static boolean opaque(String texture) {
		return OPAQUE.computeIfAbsent(texture, t -> {
			String space = t.contains(":") ? t.substring(0, t.indexOf(':')) : "minecraft", way = t.substring(t.indexOf(':') + 1);
			for (Path a : ASSETS) {
				Path f = a.resolve(space).resolve("textures").resolve(way + ".png");
				if (Files.exists(f)) {
					try {
						BufferedImage im = ImageIO.read(f.toFile());
						for (int y = 0; y < im.getHeight(); y++) {
							for (int x = 0; x < im.getWidth(); x++) {
								if (im.getRGB(x, y) >>> 24 != 255) {
									return false;
								}
							}
						}
						return true;
					} catch (IOException e) {
						throw new IllegalStateException(e);
					}
				}
			}
			return false; // one of the game's own: taken as having holes
		});
	}

	private static Map<String, String> textures(JsonObject m) {
		Map<String, String> out = new HashMap<>();
		String parent = m.has("parent") ? m.get("parent").getAsString() : "";
		if (parent.startsWith("trapani_mafia:")) {
			for (Path a : ASSETS) {
				Path f = a.resolve("trapani_mafia/models").resolve(parent.substring(14) + ".json");
				if (Files.exists(f)) {
					out.putAll(textures(read(f)));
					break;
				}
			}
		}
		if (m.has("textures")) {
			m.getAsJsonObject("textures").entrySet().forEach(e -> out.put(e.getKey(), e.getValue().isJsonObject() ? e.getValue().getAsJsonObject().get("sprite").getAsString() : e.getValue().getAsString()));
		}
		return out;
	}

	private static boolean covers(JsonObject piece, double[] a, double[] b, Map<String, String> textures) {
		if (piece.has("rotation") || !piece.has("faces") || piece.getAsJsonObject("faces").size() < 3 || Math.min(b[0] - a[0], Math.min(b[1] - a[1], b[2] - a[2])) < 0.05) {
			return false;
		}
		for (Map.Entry<String, JsonElement> f : piece.getAsJsonObject("faces").entrySet()) {
			String t = f.getValue().getAsJsonObject().get("texture").getAsString();
			for (int k = 0; k < 8 && t != null && t.startsWith("#"); k++) {
				t = textures.get(t.substring(1));
			}
			if (t == null || !opaque(t)) {
				return false;
			}
		}
		return true;
	}

	private static double[] three(JsonArray a) {
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
	}

	@Test
	void noFaceNobodyCanSee() throws IOException {
		try (Stream<Path> dirs = Files.walk(Path.of("src/features"), 5)) {
			dirs.filter(p -> p.endsWith("resources/assets")).forEach(ASSETS::add);
		}
		int faces = 0;
		List<String> hidden = new ArrayList<>(), noSide = new ArrayList<>(), black = new ArrayList<>();
		for (Path a : ASSETS) {
			Path blocks = a.resolve("trapani_mafia/models/block");
			if (!Files.exists(blocks)) {
				continue;
			}
			List<Path> files;
			try (Stream<Path> all = Files.walk(blocks)) {
				files = all.filter(p -> p.toString().endsWith(".json")).toList();
			}
			for (Path f : files) {
				JsonObject m = read(f);
				if (!m.has("elements")) {
					continue;
				}
				JsonArray pieces = m.getAsJsonArray("elements");
				Map<String, String> textures = textures(m);
				int n = pieces.size();
				double[][] from = new double[n][], to = new double[n][];
				boolean[] full = new boolean[n];
				for (int i = 0; i < n; i++) {
					JsonObject p = pieces.get(i).getAsJsonObject();
					from[i] = three(p.getAsJsonArray("from"));
					to[i] = three(p.getAsJsonArray("to"));
					full[i] = covers(p, from[i], to[i], textures);
				}
				for (int i = 0; i < n; i++) {
					JsonObject p = pieces.get(i).getAsJsonObject();
					if (!p.has("faces")) {
						continue;
					}
					faces += p.getAsJsonObject("faces").size();
					if (p.has("rotation")) {
						continue;
					}
					for (Map.Entry<String, JsonElement> face : p.getAsJsonObject("faces").entrySet()) {
						int axis = switch (face.getKey()) {
							case "west", "east" -> 0;
							case "down", "up" -> 1;
							default -> 2;
						};
						boolean high = List.of("east", "up", "south").contains(face.getKey());
						int u = axis == 0 ? 1 : 0, v = axis == 2 ? 1 : 2;
						double at = high ? to[i][axis] : from[i][axis];
						String name = f.getFileName() + " " + i + " " + face.getKey();
						boolean covered = to[i][u] - from[i][u] < E || to[i][v] - from[i][v] < E;
						for (int j = 0; j < n && !covered; j++) {
							covered = j != i && full[j] && from[j][u] <= from[i][u] + E && to[j][u] >= to[i][u] - E && from[j][v] <= from[i][v] + E && to[j][v] >= to[i][v] - E
									&& (high ? from[j][axis] - E <= at && at < to[j][axis] - E : from[j][axis] + E < at && at <= to[j][axis] + E);
						}
						if (covered) {
							hidden.add(name);
						} else if (!face.getValue().getAsJsonObject().has("cullface")) {
							if (Math.abs(at - (high ? 16 : 0)) < E && Math.min(from[i][u], from[i][v]) > -E && Math.max(to[i][u], to[i][v]) < 16 + E) {
								noSide.add(name);
							} else if (ON_A_WALL.matcher(f.getFileName().toString()).find() && axis != 2 && (high ? at > 16 - E : at < E) && to[i][1 - axis] - from[i][1 - axis] > 0.05) {
								black.add(name); // flat, and on the edge of its block or beyond: it has the light of the block beside, and that is the wall
							}
						}
					}
				}
			}
		}
		System.out.println("facce dei blocchi " + faces + ", nascoste " + hidden.size() + ", sul bordo senza lato " + noSide.size());
		assertTrue(faces > 100_000, "" + faces);
		assertEquals(List.of(), hidden);
		assertEquals(List.of(), noSide);
		assertEquals(List.of(), black);
	}
}
