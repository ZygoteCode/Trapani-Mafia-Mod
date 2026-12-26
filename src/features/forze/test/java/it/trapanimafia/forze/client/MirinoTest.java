package it.trapanimafia.forze.client;

import com.google.gson.Gson;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.MiraProva;
import it.trapanimafia.provincia.client.Tela;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What one sees who aims (phase 28 [FA-23, FA-47]): written to build/anteprime-sala, to be laid over a picture of the training ground. */
class MirinoTest {
	private static final int W = 427, H = 240;
	private static final double FOV = Math.toRadians(70 * Mirino.VICINO);

	private static final class Scritta implements Tela {
		final List<Map<String, Object>> ops = new ArrayList<>();
		int fills;

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x1 >= x0 && y1 >= y0, x0 + " " + y0 + " " + x1 + " " + y1);
			fills++;
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("che", "fill");
			o.put("dove", new int[] {Math.clamp(x0, 0, W), Math.clamp(y0, 0, H), Math.clamp(x1, 0, W), Math.clamp(y1, 0, H)});
			o.put("colore", Integer.toHexString(colour));
			ops.add(o);
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("che", "testo");
			o.put("dove", new int[] {x, y});
			o.put("colore", Integer.toHexString(colour));
			o.put("parole", parole(text));
			ops.add(o);
		}

		@Override
		public int width(Component text) {
			return parole(text).length() * 6;
		}

		private static String parole(Component text) {
			return text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getArgs()[0] + " m" : text.getString();
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
		}

		void scrive(String name) throws Exception {
			Path out = Path.of("build", "anteprime-sala", name + ".json");
			Files.createDirectories(out.getParent());
			Files.writeString(out, new Gson().toJson(ops));
		}
	}

	/** The ring is on what the tube points at, the marks one under the other, far enough from one another to be told apart. */
	@Test
	void theSightOfTheTrackedOne() throws Exception {
		MiraProva.Scena s = MiraProva.scena();
		double[] ring = Mira.schermo(Mira.dritto(s.bocca(), 60), s.x(), s.y(), s.z(), s.yaw(), s.pitch(), FOV, W, H);
		assertNotNull(ring);
		double[][] marks = new double[Mira.TACCHE.length][];
		double before = ring[1];
		for (int k = 0; k < marks.length; k++) {
			marks[k] = Mira.schermo(Mira.dove(s.bocca(), Mira.TACCHE[k]), s.x(), s.y(), s.z(), s.yaw(), s.pitch(), FOV, W, H);
			assertNotNull(marks[k], "mark " + k);
			assertEquals(ring[0], marks[k][0], 3, "one under the other");
			if (k > 0) {
				assertTrue(Math.abs(marks[k][1] - before) > 2, "they can be told apart: " + before + " " + marks[k][1]);
			}
			before = marks[k][1];
		}
		Scritta t = new Scritta();
		Mirino.disegna(t, W, H, new Mirino.Quadro(ring, marks, Mira.TACCHE, s.lontano(), true));
		assertTrue(t.fills > 12);
		t.scrive("mirino_cingolato");
		Scritta none = new Scritta();
		Mirino.disegna(none, W, H, new Mirino.Quadro(null, new double[Mira.TACCHE.length][], Mira.TACCHE, 0, false));
		assertEquals(0, none.fills, "nothing when it points behind");
	}

	/** At the station: a ring as wide as what counts, green with the thing in it; the bar with its two marks; nothing of the bar when nobody has a turn. */
	@Test
	void theRing() throws Exception {
		double fov = Math.toRadians(70 * Mirino.CIELO), wide = Math.tan(Math.toRadians(it.trapanimafia.forze.Inseguimento.ANELLO)) / Math.tan(fov / 2) * H / 2;
		assertTrue(wide > 10 && wide < 30, "it is " + wide + " wide");
		Scritta t = new Scritta();
		Mirino.anello(t, W, H, new double[] {W / 2.0 - 3, H / 2.0 + 2}, wide, new Mira.Tenuto(47, true, 412));
		t.scrive("mirino_stazione");
		assertTrue(t.fills > 50);
		Scritta none = new Scritta();
		Mirino.anello(none, W, H, null, wide, Mira.Tenuto.NIENTE);
		assertEquals(0, none.fills);
	}

	@Test
	void theBreath() throws Exception {
		Scritta t = new Scritta();
		Mirino.respiro(t, W, H, Mira.fermezza(2.2));
		t.scrive("mirino_scuola");
		assertEquals(2, t.fills);
	}
}
