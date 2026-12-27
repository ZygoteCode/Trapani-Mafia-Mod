package it.trapanimafia.ombre.client;

import it.trapanimafia.core.TrapaniConfig.Shadows;
import it.trapanimafia.ombre.Livello;
import it.trapanimafia.ombre.Messaggi.ComeStai;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the screen shows (phase 30 [DD-4, DD-6]): written to build/pagine/velo.json, for tools/preview_velo.py; and nothing in it flashes. */
class VeloTest {
	private static final int W = 427, H = 240;

	static final class Scritta implements Tela {
		final List<int[]> fills = new ArrayList<>();

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x1 >= x0 && y1 >= y0 && x0 >= 0 && y0 >= 0 && x1 <= W && y1 <= H, x0 + " " + y0 + " " + x1 + " " + y1);
			fills.add(new int[] {x0, y0, x1, y1, colour});
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
		}

		@Override
		public int width(Component text) {
			return 0;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
		}

		String json() {
			StringBuilder b = new StringBuilder("[");
			for (int[] f : fills) {
				b.append(b.length() > 1 ? "," : "").append("[").append(f[0]).append(",").append(f[1]).append(",").append(f[2]).append(",").append(f[3]).append(",").append(Integer.toUnsignedLong(f[4])).append("]");
			}
			return b.append("]").toString();
		}

		/** How bright a grey world is under it, seen at a few points: 0 to 1 each. */
		double[] luce() {
			double[] out = new double[45];
			for (int k = 0; k < out.length; k++) {
				int x = W * (k % 9 * 2 + 1) / 18, y = H * (k / 9 * 2 + 1) / 10;
				double v = 0.5;
				for (int[] f : fills) {
					if (x >= f[0] && x < f[2] && y >= f[1] && y < f[3]) {
						double a = (f[4] >>> 24) / 255.0, l = (0.30 * (f[4] >> 16 & 255) + 0.59 * (f[4] >> 8 & 255) + 0.11 * (f[4] & 255)) / 255;
						v = v * (1 - a) + l * a;
					}
				}
				out[k] = v;
			}
			return out;
		}
	}

	private static Scritta velo(Velo.Quadro q) {
		Scritta s = new Scritta();
		Velo.disegna(s, W, H, q);
		return s;
	}

	@Test
	void itIsDrawn() throws Exception {
		Map<String, Scritta> all = new LinkedHashMap<>();
		all.put("calma", velo(new Velo.Quadro(1, 1, 0, 0, 31)));
		all.put("sveglia", velo(new Velo.Quadro(2, 1, 0, 0, 27)));
		all.put("visione", velo(new Velo.Quadro(3, 1, 0, 0, 44)));
		all.put("crollo", velo(new Velo.Quadro(2, 0, 1, 0, 130)));
		all.put("manca", velo(new Velo.Quadro(0, 0, 0, 1, 12)));
		for (int which = 0; which < 3; which++) {
			for (int k = 0; k < 4; k++) {
				Scritta s = new Scritta();
				Cinema.disegna(s, W, H, which, new double[] {0.12, 0.36, 0.58, 0.67}[k]);
				all.put("ripresa_" + which + "_" + k, s);
			}
		}
		Scritta sign = new Scritta();
		Velo.segno(sign, new Velo.Quadro(3, 0.7, 0, 0, 0));
		all.put("segno", sign);
		StringBuilder b = new StringBuilder("{");
		all.forEach((name, s) -> b.append(b.length() > 1 ? ",\n" : "").append("\"").append(name).append("\": ").append(s.json()));
		Files.createDirectories(Path.of("build/pagine"));
		Files.writeString(Path.of("build/pagine/velo.json"), b.append("}\n").toString());
		assertEquals(0, velo(Velo.Quadro.NIENTE).fills.size(), "who is well sees the world as it is");
		all.forEach((name, s) -> assertTrue(s.fills.size() < 9_000, name + ": " + s.fills.size()));
	}

	/** Nothing flashes: from a tick to the next no part of the screen changes by more than a little, and nothing goes up and down more than once in two seconds. */
	@Test
	void nothingFlashes() {
		for (int family = 1; family <= 3; family++) {
			ComeStai s = new ComeStai(family, 0, 1_800, 3_400, 0);
			double[] before = null;
			for (int t = 0; t < 5_000; t += t < 400 ? 1 : 7) {
				Velo.Quadro q = Velo.adesso(s, t, 0);
				double[] now = velo(q).luce(), after = velo(Velo.adesso(s, t + 1, 0)).luce();
				double all = 0;
				for (int k = 0; k < now.length; k++) { // an edge that goes by a point; the screen as a whole hardly moves
					all += (after[k] - now[k]) / now.length;
					assertTrue(Math.abs(after[k] - now[k]) < 0.1, family + " at " + t + ": " + Math.abs(after[k] - now[k]));
				}
				assertTrue(Math.abs(all) < 0.02, family + " at " + t + ": " + all);
				before = now;
			}
			assertTrue(before != null);
		}
		// the shot: it opens, it is black at once and only once, it opens again
		int turns = 0;
		double last = 1;
		boolean dark = true;
		for (int k = 0; k <= 80; k++) {
			double v = it.trapanimafia.ombre.Riprese.nero(0, k / 80.0);
			if (dark ? v < 0.3 : v > 0.7) {
				turns++;
				dark = !dark;
			}
			last = v;
		}
		assertTrue(turns <= 3 && last < 0.01, turns + " " + last);
	}

	/** The screen goes by the same curves as the server. */
	@Test
	void theSameCurves() {
		ComeStai s = new ComeStai(2, 0, 1_900, 4_400, 0);
		assertEquals(1, Velo.adesso(s, 900, 0).su(), 1e-9);
		assertEquals(0, Velo.adesso(s, 1_900, 0).su(), 1e-9);
		assertTrue(Velo.adesso(s, 3_600, 0).giu() > 0.95);
		assertEquals(0, Velo.adesso(s, 1_900 * 85 / 100 + 4_400, 0).giu(), 1e-9);
		assertEquals(0, Velo.adesso(ComeStai.BENE, 50, 0).su(), 1e-9);
	}

	@Test
	void whoIsAskedWhat() {
		assertEquals(List.of(Livello.SPENTO, Livello.RACCONTO), SceltaLivello.scelte(false), "without the second file there is nothing to say yes to");
		assertEquals(4, SceltaLivello.scelte(true).size());
		Shadows s = new Shadows();
		assertTrue(SceltaLivello.avvisa(Livello.FILM, s) && SceltaLivello.avvisa(Livello.PIENO, s));
		assertFalse(SceltaLivello.avvisa(Livello.SPENTO, s) || SceltaLivello.avvisa(Livello.RACCONTO, s));
		Livello.FILM.scrivi(s, true);
		assertFalse(SceltaLivello.avvisa(Livello.PIENO, s), "once is enough, as long as one stays there");
	}
}
