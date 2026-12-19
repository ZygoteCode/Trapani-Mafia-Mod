package it.trapanimafia.personaggi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fishmonger's files (P-12): the texture on the 128 x 64 layout of the Blockbench model, every abbanniata in
 * Sicilian with its translation in Italian and English, the Sicilian file leaving the translations to the Italian.
 */
class PescivendoloAssetsTest {
	private static final Path LANG = Path.of("src/features/personaggi/main/lang");
	private static final Path TEXTURE = Path.of("src/features/personaggi/main/resources/assets/trapani_mafia/textures/entity/personaggi/pescivendolo.png");
	private static final Path MODEL = Path.of("art/blockbench/personaggi/pescivendolo.bbmodel");

	private static JsonObject json(Path p) throws IOException {
		try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		}
	}

	@Test
	void theTextureFitsTheModelAndIsOpaque() throws IOException {
		BufferedImage img = ImageIO.read(TEXTURE.toFile());
		assertNotNull(img, "the texture reads as a PNG");
		assertEquals(128, img.getWidth());
		assertEquals(64, img.getHeight());
		// the face: painted, not transparent (box UV of the 8x8x8 head at (0, 0): the front face starts at (8, 8))
		assertEquals(255, img.getRGB(8 + 3, 8 + 6) >>> 24, "the open mouth is painted");
		// the apron's colour of the study, #2D4A63, dominates its front face (box UV at (24, 16): front from (25, 17))
		int apron = 0, total = 0;
		for (int y = 17; y < 17 + 16; y++) {
			for (int x = 25; x < 25 + 8; x++) {
				int rgb = img.getRGB(x, y) & 0xFFFFFF;
				int r = rgb >> 16, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
				total++;
				if (Math.abs(r - 0x2D) < 24 && Math.abs(g - 0x4A) < 24 && Math.abs(b - 0x63) < 24) {
					apron++;
				}
			}
		}
		assertTrue(apron > total * 0.6, "the apron is dark blue: " + apron + " of " + total);
	}

	@Test
	void theBlockbenchProjectHasTheClipOfTheCry() throws IOException {
		JsonObject model = json(MODEL);
		assertEquals(128, model.getAsJsonObject("resolution").get("width").getAsInt());
		boolean clip = false;
		for (var a : model.getAsJsonArray("animations")) {
			clip |= "abbannia".equals(a.getAsJsonObject().get("name").getAsString());
		}
		assertTrue(clip, "the clip abbannia, the source of the animation in code");
	}

	@Test
	void everyCryIsInSicilianWithItsTranslation() throws IOException {
		JsonObject it = json(LANG.resolve("it_it.json")), en = json(LANG.resolve("en_us.json")), scn = json(LANG.resolve("scn_it.json"));
		for (int i = 0; i < PescivendoloEntity.LINES; i++) {
			String key = "trapani_mafia.pescivendolo.line." + i;
			String line = it.get(key).getAsString();
			assertEquals(line, en.get(key).getAsString(), "the cry stays Sicilian in English: " + key);
			assertEquals(line, scn.get(key).getAsString(), "and in Sicilian: " + key);
			String itSub = it.get(key + ".sub").getAsString(), enSub = en.get(key + ".sub").getAsString();
			assertFalse(itSub.isBlank() || enSub.isBlank(), "a translation under every cry: " + key);
			assertNotEquals(line, itSub, "the Italian translation is not the Sicilian line: " + key);
			assertFalse(scn.has(key + ".sub"), "in Sicilian the subtitle falls back to the Italian: " + key);
		}
		assertFalse(it.has("trapani_mafia.pescivendolo.line." + PescivendoloEntity.LINES), "no cry beyond LINES");
	}
}
