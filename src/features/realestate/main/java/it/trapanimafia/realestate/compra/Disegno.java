package it.trapanimafia.realestate.compra;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A small drawing on a page of the phone (phase 25): rectangles, filled shapes, lines, a few words, and the places one can touch; as wide as {@link #LARGO}, whatever the page is, and drawn as large as
 * there is room. It travels as text in a line of the page: the server draws a map or a chart, the screen needs to know nothing about it. Pure.
 */
public final class Disegno {
	/** How wide every drawing is, in its own measure. */
	public static final int LARGO = 180;
	private static final int TROPPO = 24_000;

	/** One stroke: 'F' a rectangle, 'P' a filled shape, 'L' a line, 'T' a word with its middle there, 'S' one that begins there, 'Z' a place to touch. */
	public record Forma(char tipo, int colore, int[] punti, String parola) {
	}

	private final StringBuilder out = new StringBuilder();
	public final int alto;

	public Disegno(int high) {
		alto = high;
		out.append(high);
	}

	private Disegno add(char kind, int rgb, String word, int... points) {
		StringBuilder one = new StringBuilder(";").append(kind).append(Integer.toHexString(rgb & 0xFFFFFF));
		for (int p : points) {
			one.append(',').append(p);
		}
		if (!word.isEmpty()) {
			one.append(',').append('!').append(word.replaceAll("[;,!]", " "));
		}
		if (out.length() + one.length() < TROPPO) {
			out.append(one);
		}
		return this;
	}

	public Disegno pieno(int x0, int y0, int x1, int y1, int rgb) {
		return add('F', rgb, "", x0, y0, x1, y1);
	}

	/** An outline one pixel wide. */
	public Disegno cornice(int x0, int y0, int x1, int y1, int rgb) {
		return linea(rgb, x0, y0, x1, y0, x1, y1, x0, y1, x0, y0);
	}

	/** A filled shape: x, y, x, y... */
	public Disegno poligono(int rgb, int... points) {
		return points.length < 6 ? this : add('P', rgb, "", points);
	}

	public Disegno linea(int rgb, int... points) {
		return points.length < 4 ? this : add('L', rgb, "", points);
	}

	public Disegno scritta(int x, int y, String word, int rgb) {
		return word.isBlank() ? this : add('T', rgb, word, x, y);
	}

	/** A word that begins at x. */
	public Disegno parola(int x, int y, String word, int rgb) {
		return word.isBlank() ? this : add('S', rgb, word, x, y);
	}

	public Disegno tocca(int x0, int y0, int x1, int y1, String action) {
		StringBuilder one = new StringBuilder(";Z0,").append(x0).append(',').append(y0).append(',').append(x1).append(',').append(y1).append(",!").append(action);
		if (out.length() + one.length() < TROPPO) {
			out.append(one);
		}
		return this;
	}

	public String testo() {
		return out.toString();
	}

	// ------------------------------------------------------------------ reading it

	/** How high a drawing is. */
	public static int alto(String text) {
		int k = text.indexOf(';');
		return Integer.parseInt(k < 0 ? text : text.substring(0, k));
	}

	public static List<Forma> legge(String text) {
		List<Forma> all = new ArrayList<>();
		String[] parts = text.split(";");
		for (int k = 1; k < parts.length; k++) {
			String one = parts[k], word = "";
			int cut = one.indexOf(",!");
			if (cut >= 0) {
				word = one.substring(cut + 2);
				one = one.substring(0, cut);
			}
			String[] w = one.split(",");
			int[] points = new int[w.length - 1];
			for (int j = 0; j < points.length; j++) {
				points[j] = Integer.parseInt(w[j + 1]);
			}
			all.add(new Forma(w[0].charAt(0), Integer.parseInt(w[0].substring(1), 16), points, word));
		}
		return all;
	}

	/** What its places to touch ask for. */
	public static List<String> azioni(String text) {
		List<String> all = new ArrayList<>();
		for (int k = text.indexOf(";Z"); k >= 0; k = text.indexOf(";Z", k + 2)) {
			int from = text.indexOf(",!", k), to = text.indexOf(';', k + 1);
			if (from >= 0 && (to < 0 || from < to)) {
				all.add(text.substring(from + 2, to < 0 ? text.length() : to));
			}
		}
		return all;
	}

	/** The rows of a filled shape drawn so many times as large: y, from x, to x (outside). */
	public static List<int[]> righe(int[] points, double scale) {
		List<int[]> rows = new ArrayList<>();
		int n = points.length / 2;
		double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
		for (int k = 0; k < n; k++) {
			low = Math.min(low, points[2 * k + 1] * scale);
			high = Math.max(high, points[2 * k + 1] * scale);
		}
		for (int y = (int) Math.floor(low); y <= Math.ceil(high); y++) {
			double mid = y + 0.5;
			List<Double> cuts = new ArrayList<>();
			for (int k = 0, j = n - 1; k < n; j = k++) {
				double ay = points[2 * k + 1] * scale, by = points[2 * j + 1] * scale;
				if (ay > mid != by > mid) {
					cuts.add((points[2 * j] - points[2 * k]) * scale * (mid - ay) / (by - ay) + points[2 * k] * scale);
				}
			}
			cuts.sort(null);
			for (int k = 0; k + 1 < cuts.size(); k += 2) {
				int x0 = (int) Math.round(cuts.get(k)), x1 = (int) Math.round(cuts.get(k + 1));
				if (x1 > x0) {
					rows.add(new int[] {y, x0, x1});
				}
			}
		}
		return rows;
	}

	/** The pixels of a line drawn so many times as large, as runs: x0, y0, x1, y1 (outside). */
	public static List<int[]> tratti(int[] points, double scale) {
		List<int[]> runs = new ArrayList<>();
		for (int k = 0; k + 3 < points.length; k += 2) {
			int x0 = (int) Math.round(points[k] * scale), y0 = (int) Math.round(points[k + 1] * scale), x1 = (int) Math.round(points[k + 2] * scale), y1 = (int) Math.round(points[k + 3] * scale);
			int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0), steps = Math.max(dx, dy);
			if (dx == 0 || dy == 0) {
				runs.add(new int[] {Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1) + 1, Math.max(y0, y1) + 1});
				continue;
			}
			// one run for each row, or for each column where it is steep
			int[] run = null;
			for (int s = 0; s <= steps; s++) {
				int x = x0 + Math.round((x1 - x0) * s / (float) steps), y = y0 + Math.round((y1 - y0) * s / (float) steps);
				if (run != null && (dx >= dy ? run[1] == y : run[0] == x)) {
					run = new int[] {Math.min(run[0], x), Math.min(run[1], y), Math.max(run[2], x + 1), Math.max(run[3], y + 1)};
					runs.set(runs.size() - 1, run);
				} else {
					run = new int[] {x, y, x + 1, y + 1};
					runs.add(run);
				}
			}
		}
		return runs;
	}

	/** A number for a label: short. */
	public static String breve(double value) {
		return String.format(Locale.ITALY, Math.abs(value) >= 100 || value == Math.rint(value) ? "%.0f" : "%.1f", value);
	}
}
