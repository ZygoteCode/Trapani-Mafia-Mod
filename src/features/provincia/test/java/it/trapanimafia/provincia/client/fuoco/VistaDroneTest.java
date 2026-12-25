package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.fuoco.GrandeIncendio;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.provincia.fuoco.Terreno;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the camera of the drone shows over a great fire [VF-48]; the pictures go to build/anteprime-drone. */
class VistaDroneTest {
	static final Path OUT = Path.of("build/anteprime-drone");

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		Files.createDirectories(OUT);
	}

	static void scrivi(String name, int[] px, int w, int h) throws IOException {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, w, h, px, 0, w);
		javax.imageio.ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
	}

	/** A great fire some way on, as {@link it.trapanimafia.provincia.fuoco.GrandeEvento} makes it. */
	record Scena(Bosco bosco, GrandeIncendio.Campo campo, List<Incendio> fuochi) implements VistaDrone.Fuoco {
		@Override
		public int di(int x, int z) {
			for (Incendio f : fuochi) {
				int c = f.cell(x, z);
				if (c >= 0 && f.state[c] != Incendio.SANA) {
					return f.state[c];
				}
			}
			return Incendio.SANA;
		}
	}

	static Scena scena(String wood, int steps) {
		long day = 0;
		while (!(Rischio.di(day) >= 70 && it.trapanimafia.core.provincia.Allerte.piove(day, 14) == 0)) {
			day++;
		}
		Bosco b = Bosco.tutti().stream().filter(o -> o.id().equals(wood)).findFirst().orElseThrow();
		double[] wind = Rischio.vento(day);
		CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
		GrandeIncendio.Campo c = GrandeIncendio.campo(data, b, 3, wind[0], wind[1], 7);
		List<Incendio> all = new ArrayList<>();
		for (int k = 0; k < c.inneschi().size(); k++) {
			int[] at = c.inneschi().get(k);
			Incendio f = Terreno.prepara(k + 1, b.comune(), at[0], at[1], day, 50 + k, 1.5);
			f.accendi(f.cell(at[0], at[1]));
			for (int n = 0; n < steps - k * 9 && !f.finito(); n++) {
				f.passo(false);
			}
			all.add(f);
		}
		return new Scena(b, c, all);
	}

	@Test
	void thePictures() throws IOException {
		Scena s = scena("scorace", 52);
		Rilievo ground = new Rilievo(8, Runnable::run);
		long from = System.nanoTime();
		assertTrue(!ground.intorno(s.bosco.x(), s.bosco.z()).pronta(), "it is asked for, not waited for");
		System.out.printf("  drone: %d tessere in %d ms%n", 2 * Rilievo.INTORNO * Rilievo.INTORNO, (System.nanoTime() - from) / 1_000_000);
		Rilievo.Finestra w = ground.intorno(s.bosco.x(), s.bosco.z());
		assertTrue(w.pronta());
		VistaDrone v = new VistaDrone();
		double[] head = s.fuochi.getFirst().cuore();
		double wx = s.fuochi.getFirst().wx(), wz = s.fuochi.getFirst().wz(), wn = Math.hypot(wx, wz), x = head[0] - wx / wn * 60 - wz / wn * 150, z = head[1] - wz / wn * 60 + wx / wn * 150, y = CityTerrain.terrainY((int) head[0], (int) head[1]) + 78;
		double yaw = Math.toDegrees(Math.atan2(-(head[0] - x), head[1] - z));
		List<VistaDrone.Sbuffo> smoke = FumoDrone.sbuffi(s.fuochi, 5_000);
		for (int k = 0; k < 4; k++) { // the first ones are slow for the machine that warms up
			v.guarda(x, y, z, yaw, 28 + k, w, s, List.of(), smoke, false, 100);
		}
		for (int kind = 0; kind < 3; kind++) {
			from = System.nanoTime();
			int n = 14;
			for (int k = 0; k < n; k++) {
				v.guarda(x, y, z, yaw + k * 0.5, kind == 2 ? 30 : 30 + k * 0.2, w, s, List.of(), smoke, kind == 1, 100);
			}
			double ms = (System.nanoTime() - from) / 1e6 / n;
			System.out.printf("  drone: %.1f ms a immagine%s%n", ms, new String[] {"", ", termica", ", senza inclinare"}[kind]);
			assertTrue(ms < 60, "quick enough: " + ms);
		}
		v.guarda(x, y, z, yaw, 28, w, s, List.of(), smoke, false, 100);
		scrivi("fronte", v.px, VistaDrone.W, VistaDrone.H);
		int[] eyes = v.px.clone();
		v.guarda(x, y, z, yaw, 28, w, s, List.of(), smoke, true, 100);
		scrivi("fronte_termica", v.px, VistaDrone.W, VistaDrone.H);
		int hot = 0;
		for (int p : v.px) {
			hot += (p >> 16 & 255) > 230 ? 1 : 0;
		}
		assertTrue(hot > 40, "the flames are seen through the smoke: " + hot);
		assertTrue(java.util.Arrays.stream(eyes).distinct().count() > 2_000, "there is something to look at");
		v.guarda(x, y, z, yaw, 88, w, s, List.of(), smoke, false, 100);
		scrivi("sotto", v.px, VistaDrone.W, VistaDrone.H);
		v.guarda(x, y + 30, z, yaw + 150, 4, w, s, List.of(), smoke, false, 100);
		scrivi("orizzonte", v.px, VistaDrone.W, VistaDrone.H);
	}

	/** Something on open ground is seen from wherever one looks at it, straight down too; behind a hill it is not. */
	@Test
	void whatStandsThereIsSeen() {
		Rilievo.Finestra flat = new Rilievo.Finestra();
		Rilievo.Tessera t = new Rilievo.Tessera();
		java.util.Arrays.fill(t.alto, (short) 640);
		java.util.Arrays.fill(t.colore, 0xFF808080);
		java.util.Arrays.fill(flat.fini, t);
		Rilievo.Tessera hill = new Rilievo.Tessera();
		java.util.Arrays.fill(hill.alto, (short) 640);
		java.util.Arrays.fill(hill.colore, 0xFF808080);
		for (int k = 0; k < hill.alto.length; k++) {
			hill.alto[k] = (short) (k / Rilievo.LATO == 40 ? 1_900 : 640);
		}
		VistaDrone v = new VistaDrone();
		VistaDrone.Cosa red = new VistaDrone.Cosa(320, 64, 320, 2, 2, 0xFFFF0000, 1);
		for (int far = 0; far <= 90; far += 15) {
			for (int high = 20; high <= 80; high += 20) {
				double pitch = Math.toDegrees(Math.atan2(high - 1, far));
				v.guarda(320, 64 + high, 320 - far, 0, pitch, flat, (a, b) -> 0, List.of(red), List.of(), false, 0);
				int c = v.px[VistaDrone.H / 2 * VistaDrone.W + VistaDrone.W / 2];
				assertTrue((c >> 16 & 255) > 150 && (c & 255) < 90, far + " away, " + high + " high: " + Integer.toHexString(c));
			}
		}
		Rilievo.Finestra behind = new Rilievo.Finestra();
		java.util.Arrays.fill(behind.fini, hill); // a ridge at every hundred and twenty-eight blocks, between the two
		v.guarda(320, 80, 320 - 100, 0, 8, behind, (a, b) -> 0, List.of(new VistaDrone.Cosa(320, 64, 360, 2, 2, 0xFFFF0000, 1)), List.of(), false, 0);
		for (int c : v.px) {
			assertTrue((c >> 16 & 255) < 150 || (c & 255) > 60, "behind the ridge");
		}
	}

	/** A point is where the picture shows it. */
	@Test
	void aPointIsWhereItIsSeen() {
		VistaDrone v = new VistaDrone();
		Rilievo.Finestra nothing = new Rilievo.Finestra();
		for (double yaw = 0; yaw < 360; yaw += 37) {
			for (double pitch = -4; pitch <= 90; pitch += 17) {
				v.guarda(10, 80, -20, yaw, pitch, nothing, (a, b) -> 0, List.of(), List.of(), false, 0);
				double a = Math.toRadians(yaw), p = Math.toRadians(pitch);
				double[] at = v.punto(10 - 50 * Math.sin(a) * Math.cos(p), 80 - 50 * Math.sin(p), -20 + 50 * Math.cos(a) * Math.cos(p));
				assertEquals(VistaDrone.W / 2.0, at[0], 0.01);
				assertEquals(VistaDrone.H / 2.0, at[1], 0.01);
				assertEquals(50, at[2], 0.01);
			}
		}
		for (int k = 0; k < 400; k++) {
			double t = k * 0.0157 - Math.PI;
			assertEquals(Math.atan2(Math.sin(t), Math.cos(t)), VistaDrone.arco(Math.sin(t), Math.cos(t)), 2e-4);
		}
	}
}
