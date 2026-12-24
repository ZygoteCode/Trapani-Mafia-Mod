package it.trapanimafia.provincia.pompieri;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A rescue at sea (phase 26 [VF-29]): from which water by the shore the dinghy sets off, where who needs it is, and the way between the two, which never crosses the land nor touches a quay. Pure: it asks only where the water is.
 */
public final class SoccorsoMare {
	/** Whether there is water to sail on at a column. */
	@FunctionalInterface
	public interface Acqua {
		boolean qui(int x, int z);
	}

	/** What the wind has taken out, with somebody on it. */
	public enum Cosa {
		FENICOTTERO, MATERASSINO, CANOA;

		/** In summer what one blows up at the beach; in the other months a canoe. */
		public static Cosa di(int month, long seed) {
			return month < 6 || month > 9 ? CANOA : Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 7, 3) == 0 ? MATERASSINO : FENICOTTERO;
		}
	}

	/** The squares of water it is worked out on, how many of them from the middle; how near the shore it sets off, how far out they are, how far from any land. */
	private static final int LATO = 2, RAGGIO = 78, VARO = 16;
	private static final double DA = 58, A = 112, LARGO = 16;

	/** The corners of the way, {x, z}, from the water by the shore to them. */
	private final List<double[]> via;
	private final double[] lungo;

	private SoccorsoMare(List<double[]> way) {
		via = way;
		lungo = new double[way.size()];
		for (int k = 1; k < lungo.length; k++) {
			lungo[k] = lungo[k - 1] + Math.hypot(way.get(k)[0] - way.get(k - 1)[0], way.get(k)[1] - way.get(k - 1)[1]);
		}
	}

	/** With the maestrale nobody bathes, and the dinghy stays in the harbour. */
	public static boolean siEsce(it.trapanimafia.core.CityWeather.Wind wind) {
		return wind != it.trapanimafia.core.CityWeather.Wind.MAESTRALE;
	}

	/** Looks for a rescue off a point of the shore; null where there is not enough sea. */
	public static SoccorsoMare di(Acqua water, int x, int z, long seed) {
		int wide = 2 * RAGGIO + 1;
		byte[] known = new byte[wide * wide]; // 0 not asked yet, 1 free, 2 not
		int start = -1;
		double near = VARO;
		int r = VARO / LATO;
		for (int j = -r; j <= r; j++) {
			for (int i = -r; i <= r; i++) {
				double far = Math.hypot(i, j) * LATO;
				if (far < near && libera(water, known, wide, x, z, RAGGIO + i, RAGGIO + j)) {
					near = far;
					start = (RAGGIO + j) * wide + RAGGIO + i;
				}
			}
		}
		if (start < 0) {
			return null;
		}
		int[] back = new int[wide * wide], steps = new int[wide * wide];
		Arrays.fill(back, -2);
		back[start] = -1;
		ArrayDeque<Integer> open = new ArrayDeque<>();
		open.add(start);
		List<Integer> out = new ArrayList<>();
		while (!open.isEmpty()) {
			int at = open.poll(), i = at % wide, j = at / wide;
			double far = Math.hypot(i - start % wide, j - start / wide) * LATO;
			if (far >= DA && far <= A) {
				out.add(at);
			}
			if (i == 0 || j == 0 || i == wide - 1 || j == wide - 1 || far > A) {
				continue;
			}
			for (int n = 0; n < 9; n++) {
				int di = n % 3 - 1, dj = n / 3 - 1, to = at + dj * wide + di;
				if (n != 4 && back[to] == -2 && libera(water, known, wide, x, z, i + di, j + dj) && (di == 0 || dj == 0 || libera(water, known, wide, x, z, i + di, j) && libera(water, known, wide, x, z, i, j + dj))) {
					back[to] = at;
					steps[to] = steps[at] + 1;
					open.add(to);
				}
			}
		}
		SplittableRandom rng = new SplittableRandom(seed);
		for (int tries = 0; tries < 60 && !out.isEmpty(); tries++) {
			int end = out.remove(rng.nextInt(out.size()));
			double ex = x + (end % wide - RAGGIO) * LATO + 0.5, ez = z + (end / wide - RAGGIO) * LATO + 0.5;
			if (!largo(water, ex, ez)) {
				continue;
			}
			List<double[]> way = new ArrayList<>();
			for (int at = end; at >= 0; at = back[at]) {
				way.addFirst(new double[] {x + (at % wide - RAGGIO) * LATO + 0.5, z + (at / wide - RAGGIO) * LATO + 0.5});
			}
			return new SoccorsoMare(tese(water, way));
		}
		return null;
	}

	/** The water nearest to a place where a boat can lie, {x, z}, or null. */
	public static double[] vicina(Acqua water, int x, int z, int within) {
		double[] best = null;
		double near = within;
		for (int j = -within; j <= within; j += LATO) {
			for (int i = -within; i <= within; i += LATO) {
				if (Math.hypot(i, j) < near && acqua(water, x + i, z + j)) {
					near = Math.hypot(i, j);
					best = new double[] {x + i + 0.5, z + j + 0.5};
				}
			}
		}
		return best;
	}

	/** Nothing but sea all round. */
	private static boolean largo(Acqua water, double x, double z) {
		for (int k = 0; k < 12; k++) {
			for (double far = LARGO; far > 5; far -= 5) {
				if (!water.qui((int) Math.floor(x + Math.cos(k * Math.PI / 6) * far), (int) Math.floor(z + Math.sin(k * Math.PI / 6) * far))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Water there, and a boat's width round it. */
	private static boolean libera(Acqua water, byte[] known, int wide, int x, int z, int i, int j) {
		if (i < 0 || j < 0 || i >= wide || j >= wide) {
			return false;
		}
		int k = j * wide + i;
		if (known[k] == 0) {
			known[k] = (byte) (acqua(water, x + (i - RAGGIO) * LATO, z + (j - RAGGIO) * LATO) ? 1 : 2);
		}
		return known[k] == 1;
	}

	private static boolean acqua(Acqua water, int x, int z) {
		return water.qui(x, z) && water.qui(x - 2, z) && water.qui(x + 2, z) && water.qui(x, z - 2) && water.qui(x, z + 2);
	}

	/** The way pulled tight: a corner only where the land asks for it. */
	private static List<double[]> tese(Acqua water, List<double[]> way) {
		List<double[]> out = new ArrayList<>(List.of(way.getFirst()));
		int at = 0;
		while (at < way.size() - 1) {
			int to = way.size() - 1;
			while (to > at + 1 && !dritta(water, way.get(at), way.get(to))) {
				to--;
			}
			out.add(way.get(to));
			at = to;
		}
		return List.copyOf(out);
	}

	private static boolean dritta(Acqua water, double[] a, double[] b) {
		double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
		for (double s = 0; s <= len; s += 1) {
			if (!acqua(water, (int) Math.floor(a[0] + (b[0] - a[0]) * s / len), (int) Math.floor(a[1] + (b[1] - a[1]) * s / len))) {
				return false;
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ what one asks it

	public double lungo() {
		return lungo[lungo.length - 1];
	}

	public double[] varo() {
		return via.getFirst();
	}

	/** Where they were when they were seen. */
	public double[] loro() {
		return via.getLast();
	}

	/** The point {x, z} so far along the way, its bends rounded. */
	public double[] punto(double s) {
		double x = 0, z = 0, at = Math.clamp(s, 0, lungo()), round = Math.min(4, Math.min(at, lungo() - at));
		for (int n = -2; n <= 2; n++) {
			double[] p = dritto(at + n * round / 2);
			x += p[0] / 5;
			z += p[1] / 5;
		}
		return new double[] {x, z};
	}

	private double[] dritto(double s) {
		int k = 1;
		while (k < lungo.length - 1 && lungo[k] < s) {
			k++;
		}
		if (lungo.length < 2) {
			return via.getFirst();
		}
		double t = Math.clamp((s - lungo[k - 1]) / Math.max(1e-6, lungo[k] - lungo[k - 1]), 0, 1);
		double[] a = via.get(k - 1), b = via.get(k);
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
	}

	/** How far along the way the point of it nearest to a place is. */
	public double presso(double x, double z) {
		double best = 0, near = Double.MAX_VALUE;
		for (double s = 0; s <= lungo(); s += 1) {
			double[] p = punto(s);
			double d = Math.hypot(p[0] - x, p[1] - z);
			if (d < near) {
				near = d;
				best = s;
			}
		}
		return best;
	}
}
