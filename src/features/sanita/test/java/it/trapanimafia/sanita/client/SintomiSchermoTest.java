package it.trapanimafia.sanita.client;

import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.sanita.Condizione;
import it.trapanimafia.sanita.Condizione.Sintomo;
import it.trapanimafia.sanita.ModelloSalute;
import it.trapanimafia.sanita.Svenimento;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the screen shows of an illness [OS-1, OS-28]: written to build/pagine/sintomi.json, to be laid over a picture of the town. */
class SintomiSchermoTest {
	private static final class Scritta implements Tela {
		final List<String> fills = new ArrayList<>();

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x1 >= x0 && y1 >= y0 && x0 >= 0 && y0 >= 0 && x1 <= 427 && y1 <= 240, x0 + " " + y0 + " " + x1 + " " + y1);
			fills.add("[" + x0 + "," + y0 + "," + x1 + "," + y1 + "," + Integer.toUnsignedLong(colour) + "]");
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
	}

	private static String quadro(String id, double beat, float dark) {
		Condizione c = Condizione.di(id);
		Scritta s = new Scritta();
		SintomiSchermo.disegna(s, 427, 240, new SintomiSchermo.Quadro(ModelloSalute.quanto(c, Sintomo.DOLORE, false), ModelloSalute.quanto(c, Sintomo.APPANNATO, false), ModelloSalute.quanto(c, Sintomo.BRIVIDI, false), ModelloSalute.quanto(c, Sintomo.RESPIRO, false), dark, 0, beat, null, null));
		return "[" + String.join(",", s.fills) + "]";
	}

	@Test
	void itIsDrawn() throws Exception {
		String out = "{\"frattura\": " + quadro("frattura", 0.22, 0) + ",\n\"colpo_di_calore\": " + quadro("colpo_di_calore", 1.2, 0) + ",\n\"febbre\": " + quadro("febbre", 0, 0) + ",\n\"svenuto\": " + quadro("trauma", 0.2, Svenimento.buio(400, false)) + "}\n";
		Files.createDirectories(Path.of("build/pagine"));
		Files.writeString(Path.of("build/pagine/sintomi.json"), out);
		Scritta nothing = new Scritta();
		SintomiSchermo.disegna(nothing, 427, 240, new SintomiSchermo.Quadro(0, 0, 0, 0, 0, 0, 0, null, null));
		assertEquals(0, nothing.fills.size(), "who is well sees the world as it is");
	}

	@Test
	void theEyesShutAndOpen() {
		assertEquals(0, SintomiSchermo.nero(0, 110), 0.01);
		assertEquals(1, SintomiSchermo.nero(34, 110), 0.01);
		assertEquals(1, SintomiSchermo.nero(110, 110), 0.01);
		assertEquals(0, SintomiSchermo.nero(130, 110), 0.01);
	}

	/** The strip of paper with the line of a heart [OS-22]: it comes out from the right, inside its own edges, and its peaks are as many as its beats. */
	@Test
	void theStripOfTheHeart() throws Exception {
		Scritta half = new Scritta(), all = new Scritta();
		SintomiSchermo.carta(half, 103, 148, 220, 34, 0.5);
		SintomiSchermo.carta(all, 103, 148, 220, 34, 1);
		assertTrue(all.fills.size() > half.fills.size());
		int peaks = 0;
		for (int k = 1; k < 4000; k++) {
			double a = SintomiSchermo.onda((k - 1) / 1000.0), b = SintomiSchermo.onda(k / 1000.0), c = SintomiSchermo.onda((k + 1) / 1000.0);
			assertTrue(Math.abs(b) <= 1);
			peaks += b > 0.7 && b > a && b >= c ? 1 : 0;
		}
		assertEquals(4, peaks);
		Files.createDirectories(Path.of("build/pagine"));
		Files.writeString(Path.of("build/pagine/striscia.json"), "{\"striscia\": [" + String.join(",", all.fills) + "]}\n");
	}

	@Test
	void theLegsFold() {
		assertEquals(0, BarellaRenderer.piega(alta()), 0.01);
		assertEquals(1, BarellaRenderer.piega(0.45f), 0.01);
	}

	private static float alta() {
		return 0.94f;
	}
}
