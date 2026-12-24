package it.trapanimafia.provincia.pompieri;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.SplittableRandom;

/**
 * A search for somebody lost in the country (phase 26 [VF-28]): the trail from where they were last seen to where they are now, in three stretches that can be walked, with a thing of theirs at the end of the first two; and the four sides
 * of the map, with what people know, which rules three of them out. Pure: it asks only where the ground is.
 */
public final class Ricerca {
	/** Where one can walk: the level of the feet at a column, or {@link #NO}. */
	@FunctionalInterface
	public interface Suolo {
		int y(int x, int z);

		/** Whether it is far enough from the streets for somebody to be lost there, or to have dropped something. */
		default boolean fuorimano(int x, int z) {
			return true;
		}
	}

	public static final int NO = Integer.MIN_VALUE;
	/** How many stretches; how long each is, in steps; how far it is looked for. */
	public static final int TRATTI = 3;
	private static final int DA = 24, A = 42, RAGGIO = 46;
	/** How far from the start they are at least, as the crow flies. */
	private static final double LONTANO = 42;
	/** How many reasons there are why somebody cannot have gone a way. */
	public static final int PERCHE = 6;

	/** What they had gone out for, by the season. */
	public enum Chi {
		ASPARAGI("indizio_bastone", "indizio_cesto"), ORIGANO("indizio_cappello", "indizio_bastone"), SENTIERO("indizio_cappello", "indizio_bastone");

		/** What they have left behind, in the order one finds it. */
		public final List<String> indizi;

		Chi(String... indizi) {
			this.indizi = List.of(indizi);
		}

		public static Chi di(int month) {
			return month >= 2 && month <= 5 ? ASPARAGI : month >= 6 && month <= 8 ? ORIGANO : SENTIERO;
		}
	}

	/** A side of the map. */
	public enum Lato {
		NORD(0, -1), EST(1, 0), SUD(0, 1), OVEST(-1, 0);

		public final int dx, dz;

		Lato(int dx, int dz) {
			this.dx = dx;
			this.dz = dz;
		}

		public static Lato di(double dx, double dz) {
			return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? EST : OVEST : dz > 0 ? SUD : NORD;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What somebody knows: they have not gone that way, and why. */
	public record Fatto(Lato lato, int perche) {
	}

	/** The columns of each stretch, {x, y, z}, from the start to the end; how far each is along it. */
	private final List<List<int[]>> tratti;
	private final double[][] lungo;
	private final List<Fatto> fatti;

	private Ricerca(List<List<int[]>> legs, SplittableRandom rng) {
		tratti = legs;
		lungo = new double[legs.size()][];
		for (int k = 0; k < lungo.length; k++) {
			List<int[]> leg = legs.get(k);
			lungo[k] = new double[leg.size()];
			for (int n = 1; n < leg.size(); n++) {
				lungo[k][n] = lungo[k][n - 1] + Math.hypot(leg.get(n)[0] - leg.get(n - 1)[0], leg.get(n)[2] - leg.get(n - 1)[2]);
			}
		}
		List<Lato> others = new ArrayList<>(Arrays.asList(Lato.values()));
		others.remove(giusto());
		List<Integer> why = new ArrayList<>();
		for (int k = 0; k < PERCHE; k++) {
			why.add(k);
		}
		List<Fatto> out = new ArrayList<>();
		while (!others.isEmpty()) {
			out.add(new Fatto(others.remove(rng.nextInt(others.size())), why.remove(rng.nextInt(why.size()))));
		}
		fatti = List.copyOf(out);
	}

	/** Looks for a trail from a point, away from the street (wx, wz is the way to it); null where nobody can walk for long. */
	public static Ricerca di(Suolo ground, int x, int z, int wx, int wz, long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		if (ground.y(x, z) == NO) {
			return null;
		}
		for (int k = 0; k < 9; k++) {
			List<List<int[]>> legs = new ArrayList<>();
			int[] at = {x, ground.y(x, z), z};
			double way = Math.atan2(-wz, -wx) + (rng.nextDouble() - 0.5) * (1.2 + k * 0.6);
			while (legs.size() < TRATTI) {
				List<int[]> leg = tratto(ground, at, way);
				if (leg == null) {
					break;
				}
				legs.add(leg);
				int[] end = leg.getLast();
				// it winds: who is lost does not go straight
				way = Math.atan2(end[2] - at[2], end[0] - at[0]) + (rng.nextDouble() - 0.5) * 2.2;
				at = end;
			}
			if (legs.size() == TRATTI && Math.hypot(at[0] - x, at[2] - z) >= LONTANO) {
				return new Ricerca(legs, rng);
			}
		}
		return null;
	}

	/** A stretch from a point, towards a side as well as the ground lets: the shortest way on foot to where it ends. */
	private static List<int[]> tratto(Suolo ground, int[] from, double way) {
		int wide = 2 * RAGGIO + 1, start = RAGGIO * wide + RAGGIO;
		double[] cost = new double[wide * wide];
		int[] high = new int[wide * wide], back = new int[wide * wide];
		Arrays.fill(cost, Double.POSITIVE_INFINITY);
		Arrays.fill(high, NO + 1); // not asked yet
		Arrays.fill(back, -1);
		cost[start] = 0;
		high[start] = from[1];
		PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
		open.add(new double[] {0, start});
		int best = -1;
		double good = 0.62; // no more than so far aside of the way
		while (!open.isEmpty()) {
			double[] top = open.poll();
			int at = (int) top[1], i = at % wide, j = at / wide;
			if (top[0] > cost[at]) {
				continue;
			}
			double dx = i - RAGGIO, dz = j - RAGGIO, far = Math.hypot(dx, dz);
			if (cost[at] >= DA && far > DA * 0.7) {
				double towards = (dx * Math.cos(way) + dz * Math.sin(way)) / far + Math.min(0.2, (cost[at] - DA) * 0.012);
				if (towards > good && ground.fuorimano(from[0] + i - RAGGIO, from[2] + j - RAGGIO)) {
					good = towards;
					best = at;
				}
			}
			if (cost[at] >= A || i == 0 || j == 0 || i == wide - 1 || j == wide - 1) {
				continue;
			}
			for (int n = 0; n < 9; n++) {
				int di = n % 3 - 1, dj = n / 3 - 1;
				if (n == 4 || !passa(ground, from, high, wide, at, i, j, di, dj)) {
					continue;
				}
				int to = at + dj * wide + di;
				double c = cost[at] + Math.hypot(di, dj) + 0.7 * Math.abs(high[to] - high[at]);
				if (c < cost[to]) {
					cost[to] = c;
					back[to] = at;
					open.add(new double[] {c, to});
				}
			}
		}
		if (best < 0) {
			return null;
		}
		List<int[]> out = new ArrayList<>();
		for (int at = best; at >= 0; at = back[at]) {
			out.addFirst(new int[] {from[0] + at % wide - RAGGIO, high[at], from[2] + at / wide - RAGGIO});
		}
		return out;
	}

	/** Whether one goes from a column to the next: up or down a step at most, and never across the corner of something. */
	private static boolean passa(Suolo ground, int[] from, int[] high, int wide, int at, int i, int j, int di, int dj) {
		int y = quota(ground, from, high, wide, i + di, j + dj);
		if (y == NO || Math.abs(y - high[at]) > 1) {
			return false;
		}
		if (di == 0 || dj == 0) {
			return true;
		}
		int a = quota(ground, from, high, wide, i + di, j), b = quota(ground, from, high, wide, i, j + dj);
		return a != NO && b != NO && Math.abs(a - high[at]) <= 1 && Math.abs(b - high[at]) <= 1;
	}

	private static int quota(Suolo ground, int[] from, int[] high, int wide, int i, int j) {
		int k = j * wide + i;
		if (high[k] == NO + 1) {
			high[k] = ground.y(from[0] + i - RAGGIO, from[2] + j - RAGGIO);
		}
		return high[k];
	}

	// ------------------------------------------------------------------ what one asks it

	public List<List<int[]>> tratti() {
		return tratti;
	}

	/** Which side of the map is the right one: that of the end of the first stretch. */
	public Lato giusto() {
		int[] a = tratti.getFirst().getFirst(), b = tratti.getFirst().getLast();
		return Lato.di(b[0] - a[0], b[2] - a[2]);
	}

	public List<Fatto> fatti() {
		return fatti;
	}

	/** How long a stretch is; all of them. */
	public double lungo(int leg) {
		return lungo[leg][lungo[leg].length - 1];
	}

	public double tutto() {
		double sum = 0;
		for (int k = 0; k < lungo.length; k++) {
			sum += lungo(k);
		}
		return sum;
	}

	/** Where one is after so many steps of the whole trail: the stretch, and how far along it. */
	public double[] dove(double steps) {
		double left = Math.clamp(steps, 0, tutto());
		int k = 0;
		while (k < lungo.length - 1 && left > lungo(k)) {
			left -= lungo(k++);
		}
		return new double[] {k, left};
	}

	/** The point {x, y, z} so far along a stretch, with the corners rounded; the feet, in the middle of the way. */
	public double[] punto(int leg, double s) {
		List<int[]> way = tratti.get(leg);
		double at = Math.clamp(s, 0, lungo(leg)), x = 0, y = 0, z = 0;
		for (int n = -2; n <= 2; n++) { // the average of what is about: it does not turn on the spot
			double[] p = dritto(way, lungo[leg], Math.clamp(at + n * Math.min(1, Math.min(at, lungo(leg) - at) / 2), 0, lungo(leg)));
			x += p[0] / 5;
			y += p[1] / 5;
			z += p[2] / 5;
		}
		return new double[] {x, Math.max(y, dritto(way, lungo[leg], at)[1] - 0.2), z};
	}

	private static double[] dritto(List<int[]> way, double[] along, double s) {
		int k = 1;
		while (k < along.length - 1 && along[k] < s) {
			k++;
		}
		if (along.length < 2) {
			return new double[] {way.getFirst()[0] + 0.5, way.getFirst()[1], way.getFirst()[2] + 0.5};
		}
		int[] a = way.get(k - 1), b = way.get(k);
		double t = Math.clamp((s - along[k - 1]) / Math.max(1e-6, along[k] - along[k - 1]), 0, 1);
		return new double[] {a[0] + (b[0] - a[0]) * t + 0.5, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t + 0.5};
	}
}
