package it.trapanimafia.provincia.client.cava;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.provincia.cava.Parete;
import it.trapanimafia.provincia.cava.Parete.Taglio;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the screen of the face draws (phase 20 [PV-23]), written down for tools/preview_sala.py; the block between two corners. */
class PareteScreenTest {
	private static final class Scritta implements Tela {
		final JsonArray all = new JsonArray();

		private JsonObject add(String what, int... v) {
			JsonObject o = new JsonObject();
			o.addProperty("che", what);
			JsonArray a = new JsonArray();
			for (int n : v) {
				a.add(n);
			}
			o.add("dove", a);
			all.add(o);
			return o;
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x0 >= 0 && y0 >= 0 && x1 <= PareteScreen.W && y1 <= PareteScreen.H, x0 + "," + y0 + "," + x1 + "," + y1);
			add("fill", x0, y0, x1, y1).addProperty("colore", Integer.toHexString(colour));
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
			JsonObject o = add("testo", x, y);
			o.addProperty("parole", PagineScritte.testo(text));
			o.addProperty("colore", Integer.toHexString(colour));
		}

		@Override
		public int width(Component text) {
			return PagineScritte.testo(text).length() * 5 + 2;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
			add(name, x, y, w, h);
		}
	}

	@Test
	void theScreen() throws Exception {
		Parete face = new Parete(9_001);
		Path out = Path.of("build/anteprime-cava");
		Files.createDirectories(out);
		BufferedImage img = new BufferedImage(Parete.LARGA * PareteScreen.CELL, Parete.ALTA * PareteScreen.CELL, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, img.getWidth(), img.getHeight(), PareteScreen.pietra(9_001, face), 0, img.getWidth());
		javax.imageio.ImageIO.write(img, "png", out.resolve("parete.png").toFile());
		Scritta s = new Scritta();
		List<Taglio> best = face.migliori();
		PareteScreen.disegna(s, face, List.of(new PareteScreen.Spruzzo(30, 20, 0), new PareteScreen.Spruzzo(52, 30, 0), new PareteScreen.Spruzzo(70, 18, -3_000), new PareteScreen.Spruzzo(96, 40, -5_500)), best.subList(0, Math.min(2, best.size())),
				new Taglio(100, 6, 20, 10), 1_000);
		Files.writeString(out.resolve("leggere.json"), s.all.toString());
		assertTrue(s.all.size() > 60);
	}

	@Test
	void theBlockBetweenTwoCorners() {
		assertEquals(new Taglio(10, 10, 20, 15), PareteScreen.tra(10, 10, 30, 25));
		assertEquals(new Taglio(10, 10, 20, 15), PareteScreen.tra(30, 25, 10, 10), "from whichever corner one begins");
		Taglio far = PareteScreen.tra(0, 0, 128, 64);
		assertEquals(Parete.MAX_L, far.l());
		assertEquals(Parete.MAX_A, far.a());
		assertTrue(PareteScreen.tra(128, 64, 0, 0).buono(), "never past the edge");
	}
}
