package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Picture;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.provincia.Egadi;

/** The sea of the Egadi on the phone (phase 20 [NC3-120]): the islands, zone A in red, zone B in yellow, the rest of the protected sea in blue. Drawn once. */
final class CartaEgadi {
	static final int W = 330, H = 176;
	private static final double WEST = -46_600, NORTH = -4_200, SCALE = W / 42_000.0;
	private static final int[] COLOURS = {0xFFDCE9EE, 0xFFD8402F, 0xFFF0C64A, 0xFF9CC7DD};
	private static Picture picture;

	private CartaEgadi() {
	}

	/** Where a point of the province is on the picture. */
	static double[] at(double x, double z) {
		return new double[] {(x - WEST) * SCALE, (z - NORTH) * SCALE};
	}

	static Picture get() {
		if (picture == null) {
			picture = new Picture("egadi", W, H, true);
			picture.upload(draw());
		}
		return picture;
	}

	static int colore(Egadi.Zona z) {
		return COLOURS[z.ordinal()];
	}

	static int[] draw() {
		int[] what = new int[W * H], px = new int[W * H];
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				what[y * W + x] = Egadi.di((x + 0.5) / SCALE + WEST, (y + 0.5) / SCALE + NORTH).ordinal();
			}
		}
		for (int[] ring : Mappa.get().confini(Comuni.of("favignana").istat()).anelli()) { // the islands, row by row
			int n = ring.length / 2;
			double[] cross = new double[n];
			for (int y = 0; y < H; y++) {
				double z = (y + 0.5) / SCALE + NORTH;
				int k = 0;
				for (int i = 0, j = n - 1; i < n; j = i++) {
					if (ring[2 * i + 1] > z != ring[2 * j + 1] > z) {
						cross[k++] = (ring[2 * j] - ring[2 * i]) * (z - ring[2 * i + 1]) / (ring[2 * j + 1] - ring[2 * i + 1]) + ring[2 * i];
					}
				}
				java.util.Arrays.sort(cross, 0, k);
				for (int i = 0; i + 1 < k; i += 2) {
					for (int x = Math.max(0, (int) ((cross[i] - WEST) * SCALE)); x <= Math.min(W - 1, (int) ((cross[i + 1] - WEST) * SCALE)); x++) {
						what[y * W + x] = 9;
					}
				}
			}
		}
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				int w = what[y * W + x], c = w == 9 ? 0xFFB9AE8C : COLOURS[w];
				boolean edge = x > 0 && what[y * W + x - 1] != w || y > 0 && what[(y - 1) * W + x] != w;
				double k = edge ? 0.62 : 0.985 + ((x * 31 + y * 17 ^ x * y) & 3) * 0.005;
				px[y * W + x] = 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
			}
		}
		for (int[] islet : new int[][] {{-8_860, 3_004}, {-7_779, 3_022}}) { // Maraone and Formica, that are smaller than a dot
			double[] p = at(islet[0], islet[1]);
			for (int y = (int) p[1] - 1; y <= p[1] + 1; y++) {
				for (int x = (int) p[0] - 1; x <= p[0] + 1; x++) {
					px[y * W + x] = 0xFF5C5238;
				}
			}
		}
		return px;
	}
}
