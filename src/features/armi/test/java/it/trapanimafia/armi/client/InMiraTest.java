package it.trapanimafia.armi.client;

import com.google.gson.Gson;
import it.trapanimafia.armi.client.MiraDisegnata.Quadro;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is drawn over the view of who takes aim (phase 29 [AR-2, AR-3]); written to build/anteprime-sala for the pictures. */
class InMiraTest {
	/** A sheet that writes down what is drawn on it, and stops what goes over its edge. */
	public static final class Foglio implements Tela {
		final List<Map<String, Object>> ops = new ArrayList<>();
		final int w, h;
		int fuori;

		public Foglio(int w, int h) {
			this.w = w;
			this.h = h;
		}

		private Map<String, Object> op(String kind, int[] where, int colour) {
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("che", kind);
			o.put("dove", where);
			o.put("colore", Integer.toHexString(colour));
			ops.add(o);
			return o;
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x1 >= x0 && y1 >= y0, x0 + " " + y0 + " " + x1 + " " + y1);
			fuori += x0 < 0 || y0 < 0 || x1 > w || y1 > h ? 1 : 0;
			if (colour >>> 24 != 0) {
				op("fill", new int[] {x0, y0, x1, y1}, colour);
			}
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
			fuori += x < 0 || y < 0 || x + width(text) > w || y + 9 > h ? 1 : 0;
			op("testo", new int[] {x, y}, colour).put("parole", PagineScritte.testo(text));
		}

		@Override
		public int width(Component text) {
			return PagineScritte.testo(text).length() * 5 + 2;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
		}

		public void scrive(String name) throws Exception {
			Path file = Path.of("build", "anteprime-sala", name + ".json");
			Files.createDirectories(file.getParent());
			Files.writeString(file, new Gson().toJson(ops));
		}
	}

	private static Foglio disegna(Quadro q, String name) throws Exception {
		Foglio t = new Foglio(427, 240);
		MiraDisegnata.disegna(t, 427, 240, q);
		assertEquals(0, t.fuori, name + " goes over the edge");
		t.scrive(name);
		return t;
	}

	@Test
	void theScreen() throws Exception {
		int ready = disegna(new Quadro(2, 2, false, false, 0, 1, false), "armi_mira").ops.size();
		int one = disegna(new Quadro(1, 2, false, false, 0, 1, false), "armi_uno").ops.size();
		disegna(new Quadro(1, 2, false, false, 0, -1, false), "armi_ferma");
		assertTrue(one < ready, "a mark for each that is left");
		assertTrue(disegna(new Quadro(2, 2, false, false, 1, 0.6, false), "armi_sicura").ops.size() > ready, "and it says when somebody is in the way");
		assertTrue(disegna(new Quadro(4, 5, false, false, 2, 0.3, true), "armi_vetro").ops.size() > ready);
		assertTrue(disegna(new Quadro(0, 2, false, true, 0, -1, false), "armi_carica").ops.size() < ready);
		assertEquals(0, disegna(new Quadro(0, 2, true, false, 0, -1, false), "armi_custodia").ops.size(), "in its case there is nothing to say");
	}

	@Test
	void theScore() throws Exception {
		java.util.List<Integer> holes = java.util.List.of(4, 6, -20, 12, 31, -22, 60, 70, -128, 139, 0, 0);
		int five = 0;
		for (Object[] one : new Object[][] {{"punti_foglio", new it.trapanimafia.armi.Messaggi.Punti(1, holes, 41, 10)}, {"punti_gara", new it.trapanimafia.armi.Messaggi.Punti(2, java.util.List.of(), 0, 10)}, {"punti_piattelli", new it.trapanimafia.armi.Messaggi.Punti(3, java.util.List.of(1, 1, 0, 1, 1, 1, 0, 1), 6, 25)},
				{"punti_piattelli_gara", new it.trapanimafia.armi.Messaggi.Punti(4, java.util.List.of(1), 1, 25)}}) {
			Foglio t = new Foglio(427, 240);
			MiraDisegnata.punti(t, 427, 240, (it.trapanimafia.armi.Messaggi.Punti) one[1]);
			MiraDisegnata.disegna(t, 427, 240, new Quadro(3, 5, false, false, 0, 0.9, false));
			assertEquals(0, t.fuori, one[0] + " goes over the edge");
			t.scrive((String) one[0]);
			five += t.ops.size();
		}
		assertTrue(five > 100);
	}
}
