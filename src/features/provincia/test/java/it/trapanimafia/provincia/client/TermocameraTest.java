package it.trapanimafia.provincia.client;

import com.google.gson.JsonParser;
import it.trapanimafia.provincia.client.Termocamera.Corpo;
import it.trapanimafia.provincia.client.Termocamera.Mondo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The thermal camera (phase 26 [VF-22]): hotter is always lighter, a body stands out of the wall behind it and not out of the one before; and what the glass of the mask shows, for tools/preview_sala.py. */
class TermocameraTest {
	/** A room six steps wide, twelve long, three high; a stove at its end. */
	private static final Mondo ROOM = new Mondo() {
		@Override
		public boolean pieno(int x, int y, int z) {
			return x < 0 || x > 5 || y < 0 || y > 2 || z < 0 || z > 11 || z == 6 && x < 3;
		}

		@Override
		public double calore(double x, double y, double z) {
			return 0.15 + 0.6 * Math.exp(-(Math.pow(x - 4.5, 2) + Math.pow(z - 11, 2)) / 5);
		}
	};

	private static double luce(int c) {
		return 0.3 * (c >> 16 & 255) + 0.59 * (c >> 8 & 255) + 0.11 * (c & 255);
	}

	@Test
	void hotterIsLighter() {
		double last = -1;
		for (int k = 0; k <= 200; k++) {
			double now = luce(Termocamera.colore(k / 200.0));
			assertTrue(now > last, k + "");
			last = now;
		}
		assertEquals(Termocamera.colore(0), Termocamera.colore(-4));
		assertEquals(Termocamera.colore(1), Termocamera.colore(9));
	}

	@Test
	void aBodyStandsOut() {
		Corpo free = new Corpo(4.2, 0, 7.7, 4.8, 1.8, 8.3, 0.86), hidden = new Corpo(1.2, 0, 7.7, 1.8, 1.8, 8.3, 0.86);
		double before = Termocamera.raggio(4.5, 1.6, 1, 0, -0.05, 1, ROOM, List.of(free)), wall = Termocamera.raggio(4.5, 1.6, 1, 0, -0.05, 1, ROOM, List.of());
		assertTrue(before > wall + 0.15, before + " " + wall);
		assertEquals(Termocamera.raggio(1.5, 1.6, 1, 0, -0.05, 1, ROOM, List.of()), Termocamera.raggio(1.5, 1.6, 1, 0, -0.05, 1, ROOM, List.of(hidden)), 1e-9, "not through a wall");
		int[] out = new int[Termocamera.W * Termocamera.H];
		long from = System.nanoTime();
		for (int n = 0; n < 40; n++) {
			for (int k = 0; k < 3; k++) {
				Termocamera.guarda(out, k, 3, new double[] {4.5, 1.6, 1}, new double[] {0, 0, 1}, new double[] {0, 1, 0}, new double[] {1, 0, 0}, ROOM, List.of(free));
			}
		}
		System.out.println("  termocamera: " + (System.nanoTime() - from) / 40 / 1_000 + " microsecondi a immagine intera");
		for (int c : out) {
			assertTrue(c >>> 24 == 0xFF);
		}
		int middle = out[(Termocamera.H / 2 + 6) * Termocamera.W + Termocamera.W / 2];
		assertTrue(luce(middle) > luce(out[5 * Termocamera.W + 4]) + 60, "the body in the middle of the picture");
	}

	/** What it shows in a real flat, for the pictures: TRAPANI_TERMO="x,z,seed,door x,door z,eye x,y,z,yaw,pitch", as CityPreviewTest and tools/preview_strada.py have them. */
	@Test
	void aRealFlat() throws IOException {
		String asked = System.getenv("TRAPANI_TERMO");
		if (asked == null) {
			return;
		}
		double[] v = java.util.Arrays.stream(asked.split(",")).mapToDouble(Double::parseDouble).toArray();
		var data = it.trapanimafia.world.CityRepository.over((int) v[0] - 200, (int) v[1] - 200, (int) v[0] + 200, (int) v[1] + 200);
		var s = it.trapanimafia.provincia.pompieri.Sedi.vicina(v[0], v[1]);
		var p = it.trapanimafia.provincia.pompieri.Posto.cerca(data, it.trapanimafia.provincia.pompieri.Caso.APPARTAMENTO, v[0], v[1], new int[] {s.x(), s.z()}, (long) v[2]);
		var a = p.casa();
		int b = it.trapanimafia.world.CityLocator.buildingAt(data, p.x(), p.z()), lot = 0;
		var bd = data.data().buildings().get(b);
		for (int k = 0; k < bd.lots().size(); k++) {
			lot = bd.lots().get(k).doorX() == p.x() && bd.lots().get(k).doorZ() == p.z() ? k : lot;
		}
		var in = it.trapanimafia.world.gen.Houses.of(data.data(), data.index(), b).lot(lot).at(p.x() - p.wx(), p.z() - p.wz());
		int level = it.trapanimafia.world.CityTerrain.lotY(data.data(), data.index(), b, lot);
		double yaw = Math.toRadians(v[6]), pitch = Math.toRadians(v[7]);
		double[] f = {-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)}, l = {Math.cos(yaw), 0, Math.sin(yaw)};
		double[] u = {f[1] * l[2] - f[2] * l[1], f[2] * l[0] - f[0] * l[2], f[0] * l[1] - f[1] * l[0]};
		if (u[1] < 0) {
			u = new double[] {-u[0], -u[1], -u[2]};
		}
		java.util.List<Corpo> bodies = new java.util.ArrayList<>();
		for (int[] q : a.persone()) {
			bodies.add(new Corpo(q[0] + 0.2, a.suolo(), q[1] + 0.2, q[0] + 0.8, a.suolo() + 1.8, q[1] + 0.8, 0.86));
		}
		bodies.add(new Corpo(a.fuoco()[0] - 0.1, a.suolo(), a.fuoco()[1] - 0.1, a.fuoco()[0] + 1.1, a.suolo() + 1.8, a.fuoco()[1] + 1.1, 1.1));
		int[] out = new int[Termocamera.W * Termocamera.H];
		Termocamera.guarda(out, 0, 1, new double[] {v[3], v[4], v[5]}, f, u, l, new Mondo() {
			@Override
			public boolean pieno(int x, int y, int z) {
				String is = in.block(x, z, y - level);
				return is == null ? !in.plot.room(x, z) : !is.contains("air") && !is.contains("light") && !is.contains("porta_") && !is.contains("tappeto") && !is.contains("lamp");
			}

			@Override
			public double calore(double x, double y, double z) {
				double dx = x - a.fuoco()[0] - 0.5, dz = z - a.fuoco()[1] - 0.5, dy = Math.max(0, y - a.suolo() - 1) * 0.5, up = Math.clamp((y - a.suolo()) / (a.soffitto() - a.suolo()), 0, 1);
				return 0.13 + 0.16 * up + 0.72 * Math.exp(-(dx * dx + dz * dz + dy * dy) / 5.5);
			}
		}, bodies);
		var img = new java.awt.image.BufferedImage(Termocamera.W, Termocamera.H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, Termocamera.W, Termocamera.H, out, 0, Termocamera.W);
		Files.createDirectories(Path.of("build/anteprime-sala"));
		javax.imageio.ImageIO.write(img, "png", Path.of("build/anteprime-sala/termocamera.png").toFile());
	}

	@Test
	void theGlassOfTheMask() throws IOException {
		Path out = Path.of("build/anteprime-sala");
		Files.createDirectories(out);
		SalaScreenTest.Scritta one = new SalaScreenTest.Scritta(), two = new SalaScreenTest.Scritta(), three = new SalaScreenTest.Scritta();
		FumoClient.disegna(three, 427, 240, new FumoClient.Vetro(true, 96, 2, 4, 6, 1, 2, false, 0));
		Files.writeString(out.resolve("spegne.json"), three.all.toString());
		FumoClient.disegna(one, 427, 240, new FumoClient.Vetro(true, 143, 2, 3, 6, 0, 2, true, 0));
		FumoClient.disegna(two, 427, 240, new FumoClient.Vetro(false, 210, 2, 0, 6, 0, 2, false, 0));
		Files.writeString(out.resolve("maschera.json"), one.all.toString());
		Files.writeString(out.resolve("prima.json"), two.all.toString());
		assertTrue(JsonParser.parseString(Files.readString(out.resolve("maschera.json"))).getAsJsonArray().size() > 80);
	}
}
