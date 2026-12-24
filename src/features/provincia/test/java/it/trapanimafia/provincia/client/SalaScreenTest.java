package it.trapanimafia.provincia.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.provincia.pompieri.Centrale;
import it.trapanimafia.provincia.pompieri.Centrale.Stato;
import it.trapanimafia.provincia.pompieri.Centrale.Voce;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the screens of the operations room draw (phase 26 [VF-40]), written down for tools/preview_sala.py; and that whatever one may click is inside them. */
class SalaScreenTest {
	private static final class Scritta implements SalaScreen.Tela {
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
			return PagineScritte.testo(text).length() * 5 + 2; // the tool puts them right
		}

		@Override
		public void map(int x, int y, int w, int h) {
			add("mappa", x, y, w, h);
		}
	}

	@Test
	void theScreens() throws IOException {
		Centrale game = new Centrale(12);
		Path out = Path.of("build/anteprime-sala");
		Files.createDirectories(out);
		int[] px = SalaScreen.mappa();
		BufferedImage map = new BufferedImage(CartaProvincia.W, CartaProvincia.H, BufferedImage.TYPE_INT_ARGB);
		map.setRGB(0, 0, CartaProvincia.W, CartaProvincia.H, px, 0, CartaProvincia.W);
		javax.imageio.ImageIO.write(map, "png", out.resolve("mappa.png").toFile());
		boolean half = false;
		int clicks = 0;
		while (!game.finito()) {
			game.passa(1);
			List<Voce> waiting = SalaScreen.attesa(game);
			int chosen = waiting.isEmpty() ? -1 : waiting.getFirst().id();
			List<SalaScreen.Tocco> places = SalaScreen.disegna(new Scritta(), game, chosen, 0.2);
			for (SalaScreen.Tocco t : places) {
				assertTrue(t.x0() >= 0 && t.y0() >= 0 && t.x1() <= SalaScreen.W && t.y1() <= SalaScreen.H, t + "");
			}
			if (!half && waiting.size() >= 2 && game.adesso() > 12 * 60) {
				half = true;
				Scritta s = new Scritta();
				SalaScreen.disegna(s, game, chosen, 0.2);
				Files.writeString(out.resolve("turno.json"), s.all.toString());
			}
			// one in two answers late
			for (Voce v : waiting) {
				if (game.adesso() - v.ora() > (v.id() % 2 == 0 ? 3 : 19)) {
					for (SalaScreen.Tocco t : SalaScreen.disegna(new Scritta(), game, v.id(), 0)) {
						if (t.sede() >= 0 && game.stato(v) == Stato.ATTESA && game.invia(t.voce(), t.sede())) {
							clicks++;
						}
					}
				}
			}
		}
		assertTrue(half && clicks > 8, "there is something to do: " + clicks);
		Scritta s = new Scritta();
		assertEquals(List.of(), SalaScreen.disegna(s, game, -1, 0));
		Files.writeString(out.resolve("fine.json"), s.all.toString());
	}
}
