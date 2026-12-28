package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fronts of a building on the grid (TF-5, TF-6): the stretches of wall of each lot that stand in the open, column by
 * column along the side they look at. A wall that runs askew climbs the grid in steps; its front is still one, with a wall
 * cell for every column, so that windows, balconies and pilasters keep their order along it whatever the angle, and a step is
 * no corner.
 * <p>
 * Pure function of the outline and of what stands round it.
 */
public final class Fronts {
	/** A side of the blocks; {@code right} says which way the columns run, seen from the street: +1 to the right. */
	public enum Side {
		NORTH(0, -1, -1), SOUTH(0, 1, 1), WEST(-1, 0, 1), EAST(1, 0, -1);

		public final int dx, dz, right;
		public final String id = name().toLowerCase(java.util.Locale.ROOT);

		Side(int dx, int dz, int right) {
			this.dx = dx;
			this.dz = dz;
			this.right = right;
		}

		public Side opposite() {
			return switch (this) {
				case NORTH -> SOUTH;
				case SOUTH -> NORTH;
				case WEST -> EAST;
				case EAST -> WEST;
			};
		}

		/** Whether the columns of a front on this side are counted along x (else along z). */
		public boolean alongX() {
			return dx == 0;
		}
	}

	/** Whether nothing is built on a column. */
	public interface Free {
		boolean at(int x, int z);
	}

	/** A stretch of wall of one lot: {@link #length()} columns, each with its wall cell. */
	public static final class Front {
		public final int lot;
		public final Side side;
		/** The first column: x for a front to the north or to the south, z for the others. */
		public final int from;
		/** The other coordinate of the wall cell of each column. */
		private final int[] across;
		/** Whether there is room for a balcony before each column: a second free cell. */
		private final boolean[] room;
		/** The door of the lot, counted from {@link #from}, or -1. */
		public final int door;
		/** Whether it looks onto a courtyard and not onto a street. */
		public final boolean yard;
		/**
		 * The true line of the wall (phase 32-bis [NC2-12]): where it passes at the beginning and at the end of each column, by the coordinate across; NaN where the wall is as good as straight on the
		 * grid. It stands before the steps of the blocks and never behind them, by as much as walls of that slope may need: so two houses in a row on one line are on one plane.
		 */
		private final double[] prima, dopo;
		/** Whether the first step and the last have wedges too: where the walls are drawn on their true line. Elsewhere the world stays as it was, until the line is wanted everywhere. */
		private boolean capi;

		Front(int lot, Side side, int from, int[] across, boolean[] room, int door, boolean yard, double[] before, double[] after) {
			prima = before;
			dopo = after;
			this.lot = lot;
			this.side = side;
			this.from = from;
			this.across = across;
			this.room = room;
			this.door = door;
			this.yard = yard;
		}

		public int length() {
			return across.length;
		}

		public int x(int c) {
			return side.alongX() ? from + c : across[c];
		}

		public int z(int c) {
			return side.alongX() ? across[c] : from + c;
		}

		/** Whether the true line of the wall is known at a column, and is not the one of the grid. */
		public boolean storto(int c) {
			return c >= 0 && c < across.length && !Double.isNaN(prima[c]);
		}

		/** Where the face of the wall is at a column by the grid: the coordinate across of its plane. */
		public int faccia(int c) {
			return across[c] + (side.dx + side.dz > 0 ? 1 : 0);
		}

		/** The true line at the beginning of a column ({@code end} 0) or at its end (1); the plane of the grid where the wall is straight. */
		public double linea(int c, int end) {
			return !storto(c) ? faccia(c) : end == 0 ? prima[c] : dopo[c];
		}

		private int[] piedi;

		/** The height of the feet of whoever stands before a column. */
		int piede(int c) {
			int[] all = piedi;
			if (all == null) {
				all = new int[across.length];
				java.util.Arrays.fill(all, Integer.MIN_VALUE);
				piedi = all;
			}
			if (all[c] == Integer.MIN_VALUE) {
				all[c] = it.trapanimafia.world.CityTerrain.standY(x(c) + side.dx, z(c) + side.dz);
			}
			return all[c];
		}

		/** Whether two columns have their walls in line. */
		public boolean level(int c, int d) {
			return c >= 0 && d >= 0 && c < across.length && d < across.length && across[c] == across[d];
		}

		public boolean room(int c) {
			return room[c];
		}

		/**
		 * Whether a side of the wall cell of a column stands in the open: the wall steps back there, or the front ends. What fills
		 * a hole of the wall shows its flank, and an open shutter would hang in the air.
		 */
		public boolean bare(int c) {
			return bare(c, c - 1) || bare(c, c + 1);
		}

		private boolean bare(int c, int d) {
			return d < 0 || d >= across.length || (across[d] - across[c]) * (side.dx + side.dz) < 0;
		}

		/** Whether the wall runs straight on both sides of a column. */
		public boolean flat(int c) {
			return level(c, c - 1) && level(c, c + 1);
		}

		/** How a wedge closes the notch before a column of an askew wall: how long its step is, which of its blocks it is from the inner end, whether it is the mirror of the model (CuneoBlock). */
		public record Cuneo(int lungo, int quale, boolean specchio) {
		}

		/** The wedge that belongs before a column, or null: where the wall runs straight, ends, or turns back on itself. */
		public Cuneo cuneo(int c) {
			int a = c, b = c;
			while (a > 0 && across[a - 1] == across[c]) {
				a--;
			}
			while (b < across.length - 1 && across[b + 1] == across[c]) {
				b++;
			}
			if (a == 0 || b == across.length - 1) {
				return capo(c, a, b);
			}
			if (b - a >= it.trapanimafia.world.CuneoBlock.LUNGO) {
				return null;
			}
			int out = side.dx + side.dz, before = (across[a - 1] - across[c]) * out, after = (across[b + 1] - across[c]) * out;
			if (before + after != 0 || Math.abs(after) != 1) {
				return null;
			}
			// the models grow deeper towards the east for a wall that looks north; the other walls are the same turned
			boolean up = after == 1;
			return new Cuneo(b - a + 1, up ? c - a : b - c, up != (side == Side.NORTH || side == Side.EAST));
		}

		/**
		 * The wedge of a column of the first step of a front, or of the last, from {@code a} to {@code b}: a corner or the next house cuts that step short, and how long it would have been the true line
		 * says (phase 32-bis). It joins the wedge of the next step, and nearly always that of the next house.
		 */
		private Cuneo capo(int c, int a, int b) {
			if (!capi) {
				return null;
			}
			int out = side.dx + side.dz, last = across.length - 1, most = it.trapanimafia.world.CuneoBlock.LUNGO;
			double slope = 0;
			for (int i = a; i <= b; i++) { // more than one side of the house may go by here
				if (!storto(i)) {
					return null;
				}
				slope += (dopo[i] - prima[i]) * out / (b - a + 1);
			}
			boolean up = slope > 0; // deeper towards the higher columns
			int n = Math.max(b - a + 1, (int) Math.clamp(Math.round(1 / Math.abs(slope)), 1, most)), k;
			if (n > most) {
				return null;
			}
			if (b < last || a > 0) { // the step beside says where this one ends
				int beside = (across[b < last ? b + 1 : a - 1] - across[c]) * out;
				if (beside != (b < last == up ? 1 : -1)) {
					return null;
				}
				k = b < last ? up ? n - 1 - (b - c) : b - c : up ? c - a : n - 1 - (c - a);
			} else { // all the front is one step: as deep as the line is
				double middle = (prima[a] + dopo[b]) / 2 - faccia(c);
				int first = Math.clamp(Math.round(middle * out * n - (b - a + 1) / 2.0), 0, n - (b - a + 1));
				k = first + (up ? c - a : b - c);
			}
			return new Cuneo(n, k, up != (side == Side.NORTH || side == Side.EAST));
		}

		/**
		 * The plane of the front about a point of it, as the wedges make it: {how far out it is there, by the coordinate across; how much it goes out from one column to the next}. It touches the
		 * wall where the wall comes out most within {@code half} columns, so that what is laid on it is never buried.
		 *
		 * @param at a point along the front, in blocks from {@link #from}
		 */
		public double[] piano(double at, double half) {
			int n = across.length, out = side.dx + side.dz;
			double slope = n < 3 ? 0 : (across[n - 1] - across[0]) / (double) (n - 1), most = -Double.MAX_VALUE;
			for (double p = Math.max(0, at - half); p <= Math.min(n - 1e-3, at + half); p += 0.25) {
				int c = (int) Math.floor(p);
				Cuneo k = cuneo(c);
				double more = 0;
				if (k != null) {
					boolean up = k.specchio() != (side == Side.NORTH || side == Side.EAST);
					more = (k.quale() + (up ? p - c : c + 1 - p)) / k.lungo();
				}
				most = Math.max(most, (faccia(c) + out * more - slope * (p - at)) * out);
			}
			return new double[] {most * out, slope};
		}

		/** The column of a wall cell of this front. */
		public int column(int x, int z) {
			return (side.alongX() ? x : z) - from;
		}
	}

	private static final Side[] SIDES = Side.values();

	public final List<Front> all;
	/** By wall cell: the front on each side, in the order of {@link Side}. */
	private final Map<Long, Front[]> cells = new HashMap<>();

	private Fronts(List<Front> all) {
		this.all = all;
		for (Front f : all) {
			for (int c = 0; c < f.length(); c++) {
				cells.computeIfAbsent(key(f.x(c), f.z(c)), k -> new Front[4])[f.side.ordinal()] = f;
			}
		}
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}

	/** The front of the wall cell (x, z) on a side, or null: an inner cell, a party wall, the side of a step. */
	public Front at(int x, int z, Side side) {
		Front[] f = cells.get(key(x, z));
		return f == null ? null : f[side.ordinal()];
	}

	/** A wall cell of an outline, before the fronts are told apart. */
	private record Cell(Side side, int column, int across, int lot, boolean room, double before, double after) {
	}

	/** How much a wall goes out in a block, from which its true line counts: under it a step is longer than the longest wedge, and stays as it is. */
	public static final double STORTO = 0.2;

	/** @param free whether no building stands on a column, this one included */
	public static Fronts of(Building b, Free free) {
		Polygon2 p = b.shape();
		List<Front> out = new ArrayList<>();
		for (int r = 0; r < p.ringCount(); r++) {
			int[] xs = p.ringX(r), zs = p.ringZ(r);
			List<Cell> ring = new ArrayList<>();
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				edge(b, free, xs[j], zs[j], xs[i], zs[i], ring);
			}
			split(b, ring, r > 0 && hole(p, r), out);
		}
		if (Linea.tocca(b)) {
			out.forEach(f -> f.capi = true);
		}
		return new Fronts(List.copyOf(out));
	}

	/** Whether a ring is a courtyard: its first side has the building outside of it. */
	private static boolean hole(Polygon2 p, int ring) {
		Polygon2 outer = new Polygon2(new int[][] {p.ringX(0)}, new int[][] {p.ringZ(0)});
		return outer.contains(p.ringX(ring)[0] + 0.1, p.ringZ(ring)[0] + 0.1);
	}

	/** The wall cells along one edge of an outline, in the order one walks it. */
	private static void edge(Building b, Free free, double ax, double az, double bx, double bz, List<Cell> out) {
		Polygon2 p = b.shape();
		double ux = bx - ax, uz = bz - az, l = Math.hypot(ux, uz);
		if (l < 3) {
			return;
		}
		double nx = -uz / l, nz = ux / l;
		if (p.contains((ax + bx) / 2 + nx * 1.5, (az + bz) / 2 + nz * 1.5)) {
			nx = -nx;
			nz = -nz;
		}
		boolean alongX = Math.abs(nz) >= Math.abs(nx);
		Side side = alongX ? nz > 0 ? Side.SOUTH : Side.NORTH : nx > 0 ? Side.EAST : Side.WEST;
		double a = alongX ? ax : az, e = alongX ? bx : bz; // along the columns
		int first = (int) Math.ceil((Math.min(a, e) - 5) / 10), last = (int) Math.ceil((Math.max(a, e) - 5) / 10) - 1;
		double slope = (alongX ? uz : ux) / (e - a), shift = (0.5 + 0.5 * Math.abs(slope)) * (side.dx + side.dz); // the farthest a corner of the steps can stand before the line
		List<Cell> here = new ArrayList<>();
		for (int c = first; c <= last; c++) {
			double t = (c * 10.0 + 5 - a) / (e - a), q = alongX ? az + t * uz : ax + t * ux;
			boolean up = side == Side.SOUTH || side == Side.EAST; // the inside lies on the lower coordinates
			int w = up ? (int) Math.ceil((q - 5) / 10) - 1 : (int) Math.floor((q - 5) / 10) + 1;
			// a column whose middle falls on the wall itself may be counted in or out
			int out1 = side.dx + side.dz;
			if (p.containsBlock(alongX ? c : w + out1, alongX ? w + out1 : c)) {
				w += out1;
			} else if (!p.containsBlock(alongX ? c : w, alongX ? w : c)) {
				w -= out1;
			}
			int x = alongX ? c : w, z = alongX ? w : c;
			if (!p.containsBlock(x, z) || !free.at(x + side.dx, z + side.dz)) {
				continue;
			}
			double line = Math.abs(slope) < STORTO ? Double.NaN : ((alongX ? az : ax) + (c * 10.0 - a) * slope) / 10 + shift;
			here.add(new Cell(side, c, w, b.lotAt(x, z), free.at(x + 2 * side.dx, z + 2 * side.dz), line, line + slope));
		}
		if (e < a) {
			java.util.Collections.reverse(here);
		}
		out.addAll(here);
	}

	/** Tells the fronts apart: the same lot, the same side, one column after the other, never more than a step between them. */
	private static void split(Building b, List<Cell> ring, boolean yard, List<Front> out) {
		// the side of a jog of less than a block between two stretches that go on one after the other is no front
		for (int k = ring.size() - 2; k > 0; k--) {
			if (ring.get(k).side != ring.get(k - 1).side && joined(ring.get(k - 1), ring.get(k + 1))) {
				ring.remove(k);
			}
		}
		int n = ring.size();
		if (n == 0) {
			return;
		}
		int start = 0;
		for (int k = 0; k < n; k++) {
			if (!joined(ring.get((k + n - 1) % n), ring.get(k))) {
				start = k;
				break;
			}
		}
		List<Cell> run = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			Cell c = ring.get((start + k) % n);
			if (!run.isEmpty() && (!joined(run.getLast(), c) || run.size() > 1 && c.column == run.get(run.size() - 2).column)) {
				front(b, run, yard, out);
				run = new ArrayList<>();
			}
			run.add(c);
		}
		front(b, run, yard, out);
	}

	private static boolean joined(Cell a, Cell b) {
		return a.side == b.side && a.lot == b.lot && Math.abs(a.column - b.column) == 1 && Math.abs(a.across - b.across) <= 1;
	}

	private static void front(Building b, List<Cell> run, boolean yard, List<Front> out) {
		boolean back = run.size() > 1 && run.get(1).column < run.get(0).column;
		int n = run.size(), from = back ? run.getLast().column : run.getFirst().column, door = -1;
		int[] across = new int[n];
		boolean[] room = new boolean[n];
		double[] before = new double[n], after = new double[n];
		Lot lot = b.lots().isEmpty() ? null : b.lots().get(run.getFirst().lot);
		Side side = run.getFirst().side;
		for (int c = 0; c < n; c++) {
			Cell cell = run.get(back ? n - 1 - c : c);
			across[c] = cell.across;
			room[c] = cell.room;
			before[c] = cell.before;
			after[c] = cell.after;
			if (lot != null && (side.alongX() ? lot.doorX() == cell.column && lot.doorZ() == cell.across : lot.doorZ() == cell.column && lot.doorX() == cell.across)) {
				door = c;
			}
		}
		// where two stretches of the outline meet the line bends and does not break, unless the wall has a real jog there
		for (int c = 1; c < n; c++) {
			if (!Double.isNaN(after[c - 1]) && !Double.isNaN(before[c]) && Math.abs(after[c - 1] - before[c]) < 0.45) {
				after[c - 1] = before[c] = side.dx + side.dz > 0 ? Math.max(after[c - 1], before[c]) : Math.min(after[c - 1], before[c]);
			}
		}
		out.add(new Front(run.getFirst().lot, side, from, across, room, door, yard, before, after));
	}
}
