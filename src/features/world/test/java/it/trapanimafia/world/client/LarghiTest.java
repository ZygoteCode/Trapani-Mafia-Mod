package it.trapanimafia.world.client;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The materials four metres wide (phase 32-bis [NC2-15]): next to a block the next piece, the same piece in the same place, and edges that nobody sees. */
class LarghiTest {
	private static final Path SHEETS = Path.of(System.getProperty("user.dir"), "src", "features", "world", "main", "resources", "assets", "trapani_mafia", "textures", "block");

	@Test
	void nextToABlockTheNextPiece() {
		for (int x = -9; x < 9; x++) {
			for (int y = 55; y < 64; y++) {
				for (int z = -9; z < 9; z++) {
					for (Direction face : Direction.values()) {
						int here = Larghi.cella(face, x, y, z);
						assertTrue(here >= 0 && here < 16);
						// to the right of who looks at the face, and under it
						Direction right = switch (face) {
							case NORTH -> Direction.WEST;
							case SOUTH, UP, DOWN -> Direction.EAST;
							case WEST -> Direction.SOUTH;
							case EAST -> Direction.NORTH;
						}, down = switch (face) {
							case UP -> Direction.SOUTH;
							case DOWN -> Direction.NORTH;
							default -> Direction.DOWN;
						};
						int beside = Larghi.cella(face, x + right.getStepX(), y + right.getStepY(), z + right.getStepZ()), under = Larghi.cella(face, x + down.getStepX(), y + down.getStepY(), z + down.getStepZ());
						assertEquals((here & 3) + 1 & 3, beside & 3);
						assertEquals(here >> 2, beside >> 2);
						assertEquals((here >> 2) + 1 & 3, under >> 2);
						// a wall that goes up the grid by steps goes on with its drawing
						assertEquals(here, Larghi.cella(face, x + face.getStepX(), y + face.getStepY(), z + face.getStepZ()));
					}
				}
			}
		}
	}

	@Test
	void theSixteenPiecesAreOfOneSquare() {
		int[] many = new int[2];
		for (int x = -400; x < 400; x += 4) {
			for (int y = 60; y < 80; y += 4) {
				int first = Larghi.quale(Direction.SOUTH, x, y, 100, 2, false);
				for (int k = 0; k < 16; k++) {
					assertEquals(first, Larghi.quale(Direction.SOUTH, x + (k & 3), y + (k >> 2), 100 + k % 3, 2, false));
				}
				many[first]++;
			}
		}
		// the one with the crack is one in five
		assertTrue(many[1] > many[0] * 0.15 && many[1] < many[0] * 0.36, many[0] + " " + many[1]);
	}

	private static double far(int a, int b) {
		return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
	}

	private static double[] mean(BufferedImage im) {
		double[] m = new double[3];
		for (int y = 0; y < im.getHeight(); y++) {
			for (int x = 0; x < im.getWidth(); x++) {
				int c = im.getRGB(x, y);
				m[0] += c >> 16 & 255;
				m[1] += c >> 8 & 255;
				m[2] += c & 255;
			}
		}
		for (int k = 0; k < 3; k++) {
			m[k] /= im.getWidth() * im.getHeight();
		}
		return m;
	}

	@Test
	void theEdgesMeet() throws IOException {
		int n = 0;
		for (String name : Larghi.NOMI) {
			BufferedImage plain = ImageIO.read(SHEETS.resolve("larghi/" + name + ".png").toFile()), small = ImageIO.read(SHEETS.resolve("materiali/" + name + ".png").toFile());
			assertEquals(16, small.getWidth());
			double busy = 0, seam = 0; // the squares of a material have the same edges, and not all the same things inside
			for (String ending : new String[] {"", "_b", "_c", "_d"}) {
				Path p = SHEETS.resolve("larghi/" + name + ending + ".png");
				if (!Files.exists(p)) {
					continue;
				}
				BufferedImage im = ImageIO.read(p.toFile());
				n++;
				assertEquals(64, im.getWidth());
				assertEquals(64, im.getHeight());
				double across = 0, inside = 0;
				for (int k = 0; k < 64; k++) {
					// from the last column of one square to the first of any other, as between two columns inside it that are as far in the drawing of a block
					across += far(im.getRGB(63, k), plain.getRGB(0, k)) + far(im.getRGB(k, 63), plain.getRGB(k, 0));
					for (int q = 15; q < 60; q += 16) {
						inside += (far(im.getRGB(q, k), im.getRGB(q + 1, k)) + far(im.getRGB(k, q), im.getRGB(k, q + 1))) / 3;
					}
				}
				busy = Math.max(busy, inside);
				seam = Math.max(seam, across);
				double[] a = mean(im), b = mean(small);
				if (!name.equals("intonaco_scrostato")) {
					assertTrue(Math.abs(a[0] - b[0]) < 6 && Math.abs(a[1] - b[1]) < 6 && Math.abs(a[2] - b[2]) < 6, name + ending + " is of another colour");
				}
			}
			if (!name.equals("battuto")) { // a cast of concrete has its joint there
				assertTrue(seam < busy * 1.6 + 128 * 6, name + ": a seam, " + seam / 128 + " against " + busy / 128);
			}
		}
		assertTrue(n >= Larghi.NOMI.size() + 10, "" + n);
	}
}
