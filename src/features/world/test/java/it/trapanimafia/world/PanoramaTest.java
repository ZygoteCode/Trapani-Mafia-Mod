package it.trapanimafia.world;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The far horizon (TF-17) on the real heights: the islands where they are and as high over the sea as one sees them. The
 * pictures of build/panorama/*.png show it without the game, as a camera at that point would.
 */
class PanoramaTest {
	@org.junit.jupiter.api.BeforeAll
	static void theGame() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers(); // the colours of the houses are those of their materials
	}

	/** The highest point of the land seen between two bearings (degrees from north), as an angle over the horizontal. */
	private static double highest(Panorama.Mesh m, double from, double to, double nearest, double farthest) {
		double best = -90;
		for (int k = 0; k < m.vertices(); k++) {
			double x = m.corners()[3 * k], y = m.corners()[3 * k + 1], z = m.corners()[3 * k + 2], r = Math.hypot(x, z);
			double bearing = (Math.toDegrees(Math.atan2(x, -z)) + 360) % 360;
			if (bearing >= from && bearing <= to && r >= nearest && r <= farthest) {
				best = Math.max(best, Math.toDegrees(Math.atan2(y, r)));
			}
		}
		return best;
	}

	private static Panorama.Mesh from(double x, double z, double up) {
		Panorama.Mesh m = Panorama.from(x, TerrainModel.groundBlock(x, z) + 1 + up, z, 180, 0);
		assertNotNull(m, "the data of the horizon");
		return m;
	}

	@Test
	void theHeightsAreTheOnesOfTheMaps() {
		HorizonModel h = HorizonModel.get();
		assertNotNull(h, "trapani_orizzonte.tphz");
		double marettimo = 0, levanzo = 0, favignana = 0, cofano = 0, erice = 0;
		for (int z = -26000; z < 12000; z += 50) {
			for (int x = -45000; x < 26000; x += 50) {
				double v = h.heightAt(x, z);
				marettimo = x < -35000 ? Math.max(marettimo, v) : marettimo;
				levanzo = x > -18500 && x < -13000 && z < 3700 ? Math.max(levanzo, v) : levanzo;
				favignana = x > -23000 && x < -12000 && z > 6000 ? Math.max(favignana, v) : favignana;
				cofano = x > 12000 && x < 15500 && z < -8000 ? Math.max(cofano, v) : cofano;
				erice = x > 5000 && x < 9000 && z > -4500 && z < 0 ? Math.max(erice, v) : erice;
			}
		}
		System.out.println("orizzonte: Marettimo " + marettimo + ", Levanzo " + levanzo + ", Favignana " + favignana + ", Cofano " + cofano + ", Erice " + erice);
		assertEquals(686, marettimo, 45, "Monte Falcone");
		assertEquals(278, levanzo, 30, "Pizzo Monaco");
		assertEquals(314, favignana, 35, "Monte Santa Caterina");
		assertEquals(657, cofano, 45, "Monte Cofano");
		assertEquals(751, erice, 35, "Monte Erice");
	}

	/** From the point of Ligny the three islands stand on the sea to the west, each at its angle, and Erice to the east. */
	@Test
	void theEgadiAreOnTheHorizonOfLigny() {
		Panorama.Mesh m = from(-1640, 180, 12);
		double levanzo = highest(m, 255, 285, 11000, 18000), favignana = highest(m, 225, 254, 12000, 24000), erice = highest(m, 60, 110, 4000, 11000);
		// the summit of Marettimo just looks over Levanzo from here; from the beach of San Giuliano it stands clear beside it
		double marettimo = Math.max(highest(m, 264, 268, 33000, 46000), highest(from(2560, -2300, 2), 259, 266, 33000, 46000));
		System.out.printf(java.util.Locale.ROOT, "da Ligny: Levanzo %.2f, Favignana %.2f, Marettimo %.2f, Erice %.2f gradi%n", levanzo, favignana, marettimo, erice);
		assertTrue(levanzo > 0.8 && levanzo < 1.5, "Levanzo: " + levanzo);
		assertTrue(favignana > 0.6 && favignana < 1.4, "Favignana: " + favignana);
		assertTrue(marettimo > 0.35 && marettimo < 1.1, "Marettimo: " + marettimo);
		assertTrue(erice > 4.4 && erice < 6.5, "Erice: " + erice);
		assertTrue(m.vertices() < 260000, "corners: " + m.vertices());
	}

	/** No two strips on top of each other: whatever the direction, the picture goes up once from its foot to its horizon. */
	@Test
	void everyPointIsCoveredOnce() {
		Panorama.Mesh m = from(0, 0, 20);
		double[] covered = new double[720];
		for (int q = 0; q + 3 < m.vertices(); q += 4) {
			double x = m.corners()[3 * q], z = m.corners()[3 * q + 2], r = Math.hypot(x, z);
			int i = (int) Math.round(((Math.toDegrees(Math.atan2(x, -z)) + 360) % 360) * 2) % 720;
			covered[i] += (m.corners()[3 * (q + 3) + 1] - m.corners()[3 * q + 1]) / r;
		}
		for (int i = 0; i < 720; i++) {
			double top = highest(m, i / 2.0 - 0.1, i / 2.0 + 0.1, 0, 1e9);
			// the eye is some twenty metres over a ground that begins at 180: the picture starts six degrees under the horizontal
			assertTrue(covered[i] < Math.tan(Math.toRadians(top)) + 0.25, "direction " + i / 2.0 + " covered " + covered[i] + " up to " + top);
		}
	}

	@Test
	void theLightsOfEriceShineOverTheCity() {
		Panorama.Mesh m = from(0, 0, 20);
		int erice = 0;
		for (int k = 0; k < m.lightColours().length; k += 4) {
			double x = m.lights()[3 * k], y = m.lights()[3 * k + 1], z = m.lights()[3 * k + 2];
			erice += Math.toDegrees(Math.atan2(y, Math.hypot(x, z))) > 3.5 ? 1 : 0;
		}
		assertTrue(erice >= 5, "lamps on the mountain: " + erice);
	}

	/** On the mornings of fog the mountain wears its cap: the top pale, the foot as ever. */
	@Test
	void theCloudHidesTheTopOfTheMountain() {
		Panorama.Mesh clear = from(0, 0, 20), cap = Panorama.from(0, TerrainModel.groundBlock(0, 0) + 21, 0, 180, 1);
		int paled = 0, foot = 0;
		for (int k = 0; k < clear.vertices(); k++) {
			double r = Math.hypot(clear.corners()[3 * k], clear.corners()[3 * k + 2]), up = clear.corners()[3 * k + 1];
			int before = clear.colours()[k] >> 8 & 0xFF, after = cap.colours()[k] >> 8 & 0xFF;
			paled += up > 620 && r > 5000 && r < 9000 && after > before + 25 ? 1 : 0;
			foot += up < 400 && after != before ? 1 : 0;
		}
		assertTrue(paled > 60 && foot == 0, "corners in the cloud: " + paled + ", changed under it: " + foot);
	}

	@Test
	void thePicturesForTheEye() throws Exception {
		new File("build/panorama").mkdirs();
		picture("ligny-tramonto", -1640, 180, 12, 262, 62, false);
		picture("ligny-egadi-da-vicino", -1640, 180, 12, 262, 26, false);
		picture("san-giuliano-cofano", 2560, -2300, 2, 60, 62, false);
		picture("corso-verso-erice", 900, -60, 24, 75, 62, false);
		picture("mura-di-tramontana", -700, 100, 8, 60, 90, false);
		picture("erice-verso-trapani", 6480, -1700, 26, 258, 80, false);
		picture("erice-di-notte", 6480, -1700, 26, 258, 80, true);
		picture("saline-verso-trapani", 1896, 2460, 6, 350, 70, false);
		picture("dal-mare", 300, 1900, 5, 355, 80, false);
		picture("via-fardella-dall-alto", 1206, -205, 40, 280, 80, false);
		picture("museo-del-sale", -1457, 3816, 12, 20, 70, false);
	}

	/** Beyond the pieces of world of the game there is the town, and not a plain the colour of sand: thousands of houses from Erice, and the picture ready in the blink of an eye. */
	@Test
	void theTownIsThereFromAfar() {
		assertNotNull(CityRepository.get());
		double y = TerrainModel.groundBlock(6480, -1700) + 27;
		long t0 = System.nanoTime();
		Panorama.from(6480, y, -1700, 105, 0, 192);
		long t1 = System.nanoTime();
		Panorama.Mesh with = null;
		for (int k = 0; k < 5; k++) {
			with = Panorama.from(6480 + k, y, -1700, 105, 0, 192);
		}
		long t2 = System.nanoTime();
		Panorama.Mesh without = Panorama.from(6484, y, -1700, 105, 0);
		int houses = (with.vertices() - without.vertices()) / 4;
		System.out.printf(java.util.Locale.ROOT, "case lontane da Erice: %d riquadri, %d luci; la prima volta %d ms, poi %d ms%n", houses, with.lightColours().length / 4, (t1 - t0) / 1_000_000, (t2 - t1) / 5_000_000);
		assertTrue(houses > 15_000 && houses < 400_000, "" + houses);
		assertTrue(with.lightColours().length > without.lightColours().length + 4 * 1000);
		assertTrue(Lontane.colours().size() > 100 && Lontane.colours().containsKey("intonaco_crema"));
	}

	@Test
	void theRectangleRoundAHouse() {
		double[] b = Lontane.box(new int[] {0, 200, 200, 0}, new int[] {0, 0, 80, 80}); // twenty blocks by eight
		assertEquals(10, b[0], 1e-6);
		assertEquals(4, b[1], 1e-6);
		assertEquals(10, Math.hypot(b[2], b[3]), 1e-6);
		assertEquals(4, Math.hypot(b[4], b[5]), 1e-6);
		assertEquals(0, b[2] * b[4] + b[3] * b[5], 1e-6);
	}

	private static void picture(String name, double x, double z, double up, double bearing, double fov, boolean night) throws Exception {
		assertNotNull(CityRepository.get());
		Panorama.Mesh m = Panorama.from(x, TerrainModel.groundBlock(x, z) + 1 + up, z, 105, 0, 192);
		int w = 1400, h = 560;
		BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = im.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setPaint(night ? new GradientPaint(0, 0, new Color(6, 8, 20), 0, h * 0.5f, new Color(14, 18, 34)) : new GradientPaint(0, 0, new Color(110, 162, 255), 0, h * 0.5f, new Color(192, 216, 255)));
		g.fillRect(0, 0, w, h);
		double dark = night ? 0.1 : 1;
		draw(g, m.corners(), m.colours(), w, h, bearing, fov, dark, 1);
		if (night) {
			draw(g, m.lights(), m.lightColours(), w, h, bearing, fov, 1, 1);
		}
		g.dispose();
		javax.imageio.ImageIO.write(im, "png", new File("build/panorama/" + name + ".png"));
		System.out.println("panorama " + name + ": " + m.vertices() + " corners, " + m.lightColours().length / 4 + " lamps");
	}

	private static void draw(Graphics2D g, float[] c, int[] colours, int w, int h, double bearing, double fov, double light, double air) {
		double a = Math.toRadians(bearing), f = w / 2.0 / Math.tan(Math.toRadians(fov / 2)), fx = Math.sin(a), fz = -Math.cos(a);
		for (int q = 0; q + 3 < colours.length; q += 4) {
			Path2D path = new Path2D.Double();
			boolean behind = false;
			int[] sum = new int[4];
			for (int k = 0; k < 4; k++) {
				double x = c[3 * (q + k)], y = c[3 * (q + k) + 1], z = c[3 * (q + k) + 2], depth = x * fx + z * fz, side = x * -fz + z * fx;
				behind |= depth <= 1;
				double px = w / 2.0 + side / depth * f, py = h * 0.5 - y / depth * f;
				if (k == 0) {
					path.moveTo(px, py);
				} else {
					path.lineTo(px, py);
				}
				for (int b = 0; b < 4; b++) {
					sum[b] += colours[q + k] >>> 24 - 8 * b & 0xFF;
				}
			}
			if (!behind) {
				path.closePath();
				g.setColor(new Color((int) (sum[1] / 4 * light), (int) (sum[2] / 4 * light), (int) (sum[3] / 4 * light), Math.min(255, (int) (sum[0] / 4 * air))));
				g.fill(path);
			}
		}
	}
}
