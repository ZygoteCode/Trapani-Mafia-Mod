package it.trapanimafia.provincia.cava;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The face of the step one reads before the wire goes in (phase 20 [PV-23]): twelve metres by six of marble with its veins, that do no harm, and its cracks, that are seen only while the stone is
 * wet. One draws the blocks on it: a whole one is worth what it measures, one with a crack in it comes out in pieces. A cell is a tenth of a metre or so. The same for a number, on both sides. Pure.
 */
public final class Parete {
	public static final int LARGA = 128, ALTA = 64;
	/** How many times one may wet the stone, how far around it gets wet, how many blocks one may draw. */
	public static final int SPRUZZI = 14, RAGGIO = 11, BLOCCHI = 3;
	/** The least and the most the wire cuts, in cells. */
	public static final int MIN_L = 16, MIN_A = 12, MAX_L = 44, MAX_A = 30;
	/** What a cell of a whole block is worth, in thousandths of a cent of the pay; what the day is worth in any case, in cents. */
	private static final double CELLA = 1.35;
	public static final long GIORNATA = 1_800;

	/** A block drawn on the face: its corner, above on the left, and its sides, in cells. */
	public record Taglio(int x, int y, int l, int a) {
		public boolean buono() {
			return l >= MIN_L && a >= MIN_A && l <= MAX_L && a <= MAX_A && x >= 0 && y >= 0 && x + l <= LARGA && y + a <= ALTA;
		}

		public boolean tocca(Taglio o) {
			return x < o.x + o.l && o.x < x + l && y < o.y + o.a && o.y < y + a;
		}
	}

	private final List<List<double[]>> peli = new ArrayList<>(), vene = new ArrayList<>();

	public Parete(long seed) {
		for (int trial = 0; ; trial++) {
			SplittableRandom rng = new SplittableRandom(seed * 0x9E3779B97F4A7C15L + trial);
			peli.clear();
			vene.clear();
			int n = 4 + rng.nextInt(2);
			for (int k = 0; k < n; k++) {
				peli.add(linea(rng, (k + 0.2 + 0.6 * rng.nextDouble()) * LARGA / n, rng.nextInt(4) == 0, 2.6));
			}
			for (int k = 0; k < 5; k++) {
				vene.add(linea(rng, rng.nextDouble() * LARGA, rng.nextInt(3) > 0, 1.4));
			}
			// there is always something to gain: two good blocks for who finds them
			if (trial > 30 || migliori().stream().mapToInt(t -> t.l * t.a).sum() > 1_300) {
				return;
			}
		}
	}

	/** A line that goes down from the edge above, or across from the left, wavering. */
	private static List<double[]> linea(SplittableRandom rng, double at, boolean across, double waver) {
		List<double[]> out = new ArrayList<>();
		double v = across ? at * ALTA / LARGA : at, lean = (rng.nextDouble() - 0.5) * (across ? 1.4 : 3.4);
		int far = across ? LARGA : ALTA;
		for (int s = 0; s <= far; s += 4) {
			out.add(across ? new double[] {s, v} : new double[] {v, s});
			v += lean + (rng.nextDouble() - 0.5) * 2 * waver;
		}
		return out;
	}

	/** The cracks, point by point. */
	public List<List<double[]>> peli() {
		return peli;
	}

	public List<List<double[]>> vene() {
		return vene;
	}

	/** Whether a crack goes through a block, more than along its edge. */
	public boolean crepato(Taglio t) {
		double x0 = t.x + 0.6, y0 = t.y + 0.6, x1 = t.x + t.l - 0.6, y1 = t.y + t.a - 0.6;
		for (List<double[]> line : peli) {
			for (int k = 1; k < line.size(); k++) {
				double[] a = line.get(k - 1), b = line.get(k);
				for (int s = 0; s <= 8; s++) {
					double x = a[0] + (b[0] - a[0]) * s / 8, y = a[1] + (b[1] - a[1]) * s / 8;
					if (x > x0 && x < x1 && y > y0 && y < y1) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** What a block is worth to who has drawn it, in cents; one with a crack almost nothing. */
	public long valore(Taglio t) {
		return Math.round(t.l * t.a * CELLA * (crepato(t) ? 0.12 : 1));
	}

	/** What an old hand would have drawn: the largest whole block there is, then the next one beside it. */
	public List<Taglio> migliori() {
		List<Taglio> out = new ArrayList<>();
		for (int n = 0; n < BLOCCHI; n++) {
			Taglio best = null;
			for (int l = MAX_L; l >= MIN_L; l -= 4) {
				for (int a = MAX_A; a >= MIN_A; a -= 3) {
					if (best != null && l * a <= best.l * best.a) {
						continue;
					}
					search:
					for (int y = 0; y + a <= ALTA; y += 2) {
						for (int x = 0; x + l <= LARGA; x += 2) {
							Taglio t = new Taglio(x, y, l, a);
							if (out.stream().noneMatch(t::tocca) && !crepato(t)) {
								best = t;
								break search;
							}
						}
					}
				}
			}
			if (best == null) {
				break;
			}
			out.add(best);
		}
		return out;
	}

	/** Whether these are blocks one may cut: as many as the wire has time for, none in another. */
	public static boolean validi(List<Taglio> all) {
		if (all.isEmpty() || all.size() > BLOCCHI) {
			return false;
		}
		for (int k = 0; k < all.size(); k++) {
			if (!all.get(k).buono()) {
				return false;
			}
			for (int j = 0; j < k; j++) {
				if (all.get(k).tocca(all.get(j))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Metres of a side, for who reads it: a cell is nine centimetres and a half. */
	public static String metri(int cells) {
		return String.format(java.util.Locale.ITALY, "%.1f", cells * 12.0 / LARGA);
	}
}
