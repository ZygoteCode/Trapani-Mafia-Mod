package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Picture;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Strade;
import it.trapanimafia.provincia.Tratte;

import java.util.Arrays;

/**
 * The map of the province on the phone (phase 20 [PV-39]): the borders of the twenty-five comuni, coloured by their zone or by how a problem stands, the roads, the
 * railway, the stretches closed today; Pantelleria in its own frame, as the maps of Sicily have it. Drawn from the data, pixel by pixel, when something
 * changes; the preview without the game (tools/preview_provincia.py) follows the same measures.
 */
final class CartaProvincia {
	/** The picture, twice as fine as the phone. */
	static final int W = 344, H = 264;
	/** What the map shows, in blocks: from Marettimo to beyond Poggioreale, from San Vito to Capo Granitola. */
	private static final int WEST = -44_500, NORTH = -20_500, SPAN = 97_000;
	private static final double SCALE = (double) W / SPAN;
	/** The frame of Pantelleria, bottom left, at a smaller scale: where, how large, the middle of the island. */
	private static final int PX = 6, PY = 170, PW = 92, PH = 88;
	private static final int SEA = 0xFFBFD8E6, BEYOND = 0xFFDCDAD2, SHORE = 0xFF6F8FA3, INK = 0xFF3C4652;

	private static Picture picture;
	private static String drawn = "";

	private CartaProvincia() {
	}

	private static double[] island;

	private static double[] island() {
		if (island == null) {
			Mappa.Confini p = Mappa.get().confini(Comuni.of("pantelleria").istat());
			double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
			for (int[] r : p.anelli()) {
				for (int i = 0; i < r.length; i += 2) {
					x0 = Math.min(x0, r[i]);
					x1 = Math.max(x1, r[i]);
					z0 = Math.min(z0, r[i + 1]);
					z1 = Math.max(z1, r[i + 1]);
				}
			}
			island = new double[] {(x0 + x1) / 2, (z0 + z1) / 2, Math.min((PW - 14) / (x1 - x0), (PH - 20) / (z1 - z0))};
		}
		return island;
	}

	/** Where a point of the province is on the picture. */
	static double[] at(double x, double z, boolean pantelleria) {
		if (pantelleria) {
			double[] i = island();
			return new double[] {PX + PW / 2.0 + (x - i[0]) * i[2], PY + PH / 2.0 + 5 + (z - i[1]) * i[2]};
		}
		return new double[] {(x - WEST) * SCALE, (z - NORTH) * SCALE};
	}

	/** The comune at a point of the picture, or null. */
	static Comuni.Profilo under(double px, double py) {
		if (px >= PX && px < PX + PW && py >= PY && py < PY + PH) {
			return Comuni.of("pantelleria");
		}
		Comuni.Profilo c = Comuni.at(px / SCALE + WEST, py / SCALE + NORTH);
		return c == null || c.id().equals("pantelleria") ? null : c;
	}

	/** The colour of a zone: near ones differ, none shouts. */
	static int zona(String zona) {
		return switch (zona) {
			case "citta" -> 0xFFE8B66B;
			case "costa_nord" -> 0xFFB7CF9A;
			case "golfo" -> 0xFFE3C9A0;
			case "belice" -> 0xFFD9B8A2;
			case "mazarese" -> 0xFFC9BFD9;
			case "marsalese" -> 0xFFE6D58C;
			default -> 0xFFA9D2C4;
		};
	}

	/** From red, bad, to green, good. */
	static int indice(double v) {
		double t = Math.clamp((v - 20) / 60, 0, 1);
		int r = (int) (t < 0.5 ? 214 : 214 - (t - 0.5) * 2 * 104), g = (int) (t < 0.5 ? 92 + t * 2 * 96 : 188 - (t - 0.5) * 2 * 12), b = (int) (78 + t * 40);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static int dark(int c, double k) {
		return 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
	}

	/** The picture of today: {@code tema} null for the zones, or the problem to colour by. */
	static Picture of(StatoProvincia s, Problema tema) {
		String key = s.giorno + "|" + tema + "|" + s.chiusure.size();
		if (picture == null) {
			picture = new Picture("provincia", W, H, true);
		}
		if (!key.equals(drawn)) {
			picture.upload(draw(s, tema));
			drawn = key;
		}
		return picture;
	}

	private static int[] draw(StatoProvincia s, Problema tema) {
		int[] px = new int[W * H];
		Arrays.fill(px, SEA);
		Mappa m = Mappa.get();
		// the land beyond the border, that is neither sea nor province
		for (int[] r : m.oltre) {
			fill(px, r, false, BEYOND);
		}
		// the frame of the island far away
		box(px, PX, PY, PX + PW, PY + PH, 0xFFCFE3EE);
		for (Mappa.Confini c : m.confini) {
			Comuni.Profilo p = Comuni.byIstat(c.istat());
			boolean far = p.id().equals("pantelleria");
			int colour = tema == null ? zona(p.zona()) : indice(s.paesi.get(p.id()).indice(tema));
			for (int[] r : c.anelli()) {
				fill(px, r, far, colour);
			}
		}
		for (Mappa.Confini c : m.confini) {
			boolean far = Comuni.byIstat(c.istat()).id().equals("pantelleria");
			for (int[] r : c.anelli()) {
				double[] a = at(r[r.length - 2], r[r.length - 1], far);
				for (int i = 0; i < r.length; i += 2) {
					double[] b = at(r[i], r[i + 1], far);
					line(px, a, b, 0x8C5B6470, 0.6);
					a = b;
				}
			}
		}
		for (int[] r : m.ferrovia) {
			for (int i = 2; i < r.length; i += 2) {
				line(px, at(r[i - 2], r[i - 1], false), at(r[i], r[i + 1], false), 0x90404752, 0.55);
			}
		}
		for (Mappa.Strada r : m.strade) {
			if (!r.tipo().equals("tertiary")) {
				road(px, m, r, r.tipo().equals("motorway") ? 0xFFD98A2B : 0xE0FFFFFF, r.tipo().equals("motorway") ? 1.3 : 0.75);
			}
		}
		for (Strade.Chiusura c : s.chiusure) {
			for (int e : Tratte.of(c.tratta).archi()) {
				road(px, m, m.strade.get(e), c.chiusa ? 0xFFC02B22 : 0xFFF2B21B, 2.4);
			}
		}
		for (Mappa.Confini c : m.confini) {
			boolean far = Comuni.byIstat(c.istat()).id().equals("pantelleria");
			double[] p = at(c.x(), c.z(), far);
			dot(px, p, 3.1, INK);
			dot(px, p, 2.0, 0xFFFFFFFF);
		}
		frame(px, PX, PY, PX + PW, PY + PH, SHORE);
		return px;
	}

	private static void road(int[] px, Mappa m, Mappa.Strada r, int colour, double half) {
		double[] a = at(m.nodi[2 * r.a()], m.nodi[2 * r.a() + 1], false);
		for (int i = 0; i < r.punti().length; i += 2) {
			double[] b = at(r.punti()[i], r.punti()[i + 1], false);
			line(px, a, b, colour, half);
			a = b;
		}
		line(px, a, at(m.nodi[2 * r.b()], m.nodi[2 * r.b() + 1], false), colour, half);
	}

	private static void box(int[] px, int x0, int y0, int x1, int y1, int colour) {
		for (int y = y0; y < y1; y++) {
			Arrays.fill(px, y * W + x0, y * W + x1, colour);
		}
	}

	private static void frame(int[] px, int x0, int y0, int x1, int y1, int colour) {
		for (int x = x0; x < x1; x++) {
			px[y0 * W + x] = px[(y1 - 1) * W + x] = colour;
		}
		for (int y = y0; y < y1; y++) {
			px[y * W + x0] = px[y * W + x1 - 1] = colour;
		}
	}

	/** Fills a ring row by row. */
	private static void fill(int[] px, int[] ring, boolean far, int colour) {
		int n = ring.length / 2;
		double[][] p = new double[n][];
		double top = H, bottom = 0;
		for (int i = 0; i < n; i++) {
			p[i] = at(ring[2 * i], ring[2 * i + 1], far);
			top = Math.min(top, p[i][1]);
			bottom = Math.max(bottom, p[i][1]);
		}
		double[] cross = new double[n];
		for (int y = Math.max(0, (int) top); y <= Math.min(H - 1, (int) bottom); y++) {
			int k = 0;
			double c = y + 0.5;
			for (int i = 0, j = n - 1; i < n; j = i++) {
				if (p[i][1] > c != p[j][1] > c) {
					cross[k++] = (p[j][0] - p[i][0]) * (c - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0];
				}
			}
			Arrays.sort(cross, 0, k);
			for (int i = 0; i + 1 < k; i += 2) {
				for (int x = Math.max(0, (int) Math.round(cross[i])); x < Math.min(W, (int) Math.round(cross[i + 1])); x++) {
					// a grain of paper, so that it does not look like plastic
					px[y * W + x] = dark(colour, 0.985 + ((x * 31 + y * 17 ^ x * y) & 3) * 0.005);
				}
			}
		}
	}

	private static void dot(int[] px, double[] p, double r, int colour) {
		for (int y = (int) (p[1] - r - 1); y <= p[1] + r + 1; y++) {
			for (int x = (int) (p[0] - r - 1); x <= p[0] + r + 1; x++) {
				blend(px, x, y, colour, Math.clamp(r + 0.5 - Math.hypot(x + 0.5 - p[0], y + 0.5 - p[1]), 0, 1));
			}
		}
	}

	/** A line with soft edges, {@code half} its half width. */
	private static void line(int[] px, double[] a, double[] b, int colour, double half) {
		double dx = b[0] - a[0], dy = b[1] - a[1], len = dx * dx + dy * dy;
		int x0 = (int) Math.max(0, Math.min(a[0], b[0]) - half - 1), x1 = (int) Math.min(W - 1, Math.max(a[0], b[0]) + half + 1);
		int y0 = (int) Math.max(0, Math.min(a[1], b[1]) - half - 1), y1 = (int) Math.min(H - 1, Math.max(a[1], b[1]) + half + 1);
		for (int y = y0; y <= y1; y++) {
			for (int x = x0; x <= x1; x++) {
				double t = len == 0 ? 0 : Math.clamp(((x + 0.5 - a[0]) * dx + (y + 0.5 - a[1]) * dy) / len, 0, 1);
				blend(px, x, y, colour, Math.clamp(half + 0.5 - Math.hypot(x + 0.5 - a[0] - t * dx, y + 0.5 - a[1] - t * dy), 0, 1));
			}
		}
	}

	private static void blend(int[] px, int x, int y, int colour, double k) {
		if (k <= 0 || x < 0 || y < 0 || x >= W || y >= H) {
			return;
		}
		k *= (colour >>> 24) / 255.0;
		int o = px[y * W + x];
		int r = (int) ((o >> 16 & 255) * (1 - k) + (colour >> 16 & 255) * k), g = (int) ((o >> 8 & 255) * (1 - k) + (colour >> 8 & 255) * k), b = (int) ((o & 255) * (1 - k) + (colour & 255) * k);
		px[y * W + x] = 0xFF000000 | r << 16 | g << 8 | b;
	}
}
