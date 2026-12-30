package it.trapanimafia.world.gen;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.monument.Monument;

import java.util.ArrayList;
import java.util.List;

/**
 * The Villa Margherita (TF-19), the public garden of Trapani, as OSM maps it bed by bed: everything that is not a bed is
 * avenue. Here are the ground of every column, the four gates in the fence where the avenues cross it, the palms of the
 * Viale delle Palme, and where the lamps, the benches and the busts on their pillars stand along the avenues. The theatre, the
 * little lake and the aviaries have plans of their own (gen/monument). The Villa Pepoli before the Annunziata is made the same way
 * (phase 14): eight beds on the map, hedges round them, and between them the avenues with their lamps and their benches. Pure, from
 * the city data alone.
 */
public final class VillaMargherita {
	private static final long PARK = 58288977L, PEPOLI = 105490997L, VIALE_DELLE_PALME = 58288980L, OVAL = 105144476L;
	/** The avenues with busts along them. */
	private static final long[] BUSTS = {105144470L, 105518001L, 58288978L};
	/** Half the width of a gate and how far from its middle its pillars stand. */
	private static final double GATE = 2.2, PILLAR = 3.2;

	public enum Ground {
		OUTSIDE, AVENUE, BED
	}

	/** A piece of furniture of the garden and the side it faces. */
	public record Piece(String id, int x, int z, String facing) {
	}

	private static final Derivato<VillaMargherita> KEPT = new Derivato<>((data, index) -> find(data, PARK)), OTHER = new Derivato<>((data, index) -> find(data, PEPOLI));

	private final Polygon2 park;
	/** Whether it is the Villa Pepoli: no fence and no gates, hedges of its own round the beds. */
	private final boolean pepoli;
	private final List<Polygon2> beds = new ArrayList<>();
	private final List<double[]> gates = new ArrayList<>();
	private final List<Piece> pieces = new ArrayList<>();
	private final List<int[]> palms = new ArrayList<>();
	private final List<Monument> plans = new ArrayList<>();
	/** The hedges of the map in the garden. */
	private final List<Polyline2> hedges = new ArrayList<>();

	/** The garden of the city data, or null when the data has none. */
	public static VillaMargherita of(CityData data) {
		return KEPT.of(data);
	}

	/** The garden of the convent, where the museum is, or null when the data has none. */
	public static VillaMargherita pepoli(CityData data) {
		return OTHER.of(data);
	}

	/** The one of the two that touches a rectangle of blocks, or null: they are far from each other. */
	static VillaMargherita near(CityData data, int x0, int z0, int x1, int z1) {
		VillaMargherita first = of(data), second = pepoli(data);
		return first != null && first.near(x0, z0, x1, z1) ? first : second != null && second.near(x0, z0, x1, z1) ? second : null;
	}

	private static VillaMargherita find(CityData data, long ref) {
		Polygon2 park = null;
		for (Area a : data.areas()) {
			park = a.osmRef() == ref ? a.shape() : park;
		}
		return park == null ? null : new VillaMargherita(data, park, ref == PEPOLI);
	}

	private VillaMargherita(CityData data, Polygon2 park, boolean pepoli) {
		this.park = park;
		this.pepoli = pepoli;
		if (pepoli) {
			for (Area a : data.areas()) {
				double[] middle = a.shape().centroid();
				if (a.kind() == AreaKind.GARDEN && park.contains(middle[0], middle[1])) {
					beds.add(a.shape());
				}
			}
			beds.forEach(this::round);
			return;
		}
		for (Area a : data.areas()) {
			double[] middle = a.shape().centroid();
			if ((a.kind() == AreaKind.GRASS || a.kind() == AreaKind.ORCHARD) && park.contains(middle[0], middle[1])) {
				beds.add(a.shape());
			}
		}
		for (Monument m : Monument.all(data)) {
			if (m.minX() >= minX() - 2 && m.maxX() <= maxX() + 2 && m.minZ() >= minZ() - 2 && m.maxZ() <= maxZ() + 2) {
				plans.add(m);
			}
		}
		for (it.trapanimafia.world.city.CityFeatures.Barrier b : data.barriers()) {
			if (b.kind() == it.trapanimafia.world.city.CityEnums.BarrierKind.HEDGE && b.line().maxX >= park.minX && b.line().minX <= park.maxX && b.line().maxZ >= park.minZ && b.line().minZ <= park.maxZ) {
				hedges.add(b.line());
			}
		}
		for (Road r : data.roads()) {
			crossings(r.line());
		}
		for (Road r : data.roads()) {
			if (r.osmRef() == VIALE_DELLE_PALME) {
				avenue(r.line());
			} else if (r.osmRef() == OVAL) {
				along(r.line(), 16, 6, "lampione_storico", 1);
				along(r.line(), 16, 10, "lampione_storico", -1);
				along(r.line(), 16, 14, "panchina_villa", -1);
				along(r.line(), 32, 18, "panchina_villa", 1);
			}
			for (long b : BUSTS) {
				if (r.osmRef() == b) {
					along(r.line(), 17, 8, "busto_pietra", 1);
					along(r.line(), 24, 14, "lampione_storico", -1);
				}
			}
		}
	}

	public int minX() {
		return Math.floorDiv(park.minX, 10);
	}

	public int maxX() {
		return Math.floorDiv(park.maxX, 10);
	}

	public int minZ() {
		return Math.floorDiv(park.minZ, 10);
	}

	public int maxZ() {
		return Math.floorDiv(park.maxZ, 10);
	}

	/** Whether a column of a bed is its edge, where the hedge goes: only where the map has no hedges of its own. */
	public boolean rim(int x, int z) {
		return pepoli && ground(x, z) == Ground.BED && (ground(x - 1, z) == Ground.AVENUE || ground(x + 1, z) == Ground.AVENUE || ground(x, z - 1) == Ground.AVENUE || ground(x, z + 1) == Ground.AVENUE);
	}

	/** Lamps and benches in turn round a bed, two steps from its hedge, turned to the avenue; none where the next bed is too near to walk by. */
	private void round(Polygon2 bed) {
		int[] xs = bed.ringX(0), zs = bed.ringZ(0);
		double carry = 5, turn = 0;
		for (int k = 0; k < xs.length; k++) {
			int n = (k + 1) % xs.length;
			double ax = xs[k] / 10.0, az = zs[k] / 10.0, dx = xs[n] / 10.0 - ax, dz = zs[n] / 10.0 - az, len = Math.hypot(dx, dz);
			for (; carry < len; carry += 9) {
				double px = ax + dx * carry / len, pz = az + dz * carry / len, ox = dz / len, oz = -dx / len;
				if (bed.contains((px + ox) * 10, (pz + oz) * 10)) {
					ox = -ox;
					oz = -oz;
				}
				int x = (int) Math.floor(px + ox * 1.2), z = (int) Math.floor(pz + oz * 1.2);
				boolean room = true;
				for (double far = 0; far <= 3; far += 0.5) {
					room &= ground((int) Math.floor(px + ox * (1.2 + far)), (int) Math.floor(pz + oz * (1.2 + far))) == Ground.AVENUE;
				}
				if (room && pieces.stream().noneMatch(p -> Math.hypot(p.x() - x, p.z() - z) < 5)) {
					String facing = Math.abs(ox) >= Math.abs(oz) ? ox > 0 ? "east" : "west" : oz > 0 ? "south" : "north";
					pieces.add(new Piece(turn++ % 2 == 0 ? "panchina_villa" : "lampione_storico", x, z, facing));
				}
			}
			carry -= len;
		}
	}

	/** Whether a rectangle of blocks touches the garden. */
	public boolean near(int x0, int z0, int x1, int z1) {
		return minX() - 4 <= x1 && maxX() + 4 >= x0 && minZ() - 4 <= z1 && maxZ() + 4 >= z0;
	}

	public Ground ground(int x, int z) {
		if (!park.containsBlock(x, z)) {
			return Ground.OUTSIDE;
		}
		for (Polygon2 bed : beds) {
			if (bed.containsBlock(x, z)) {
				return Ground.BED;
			}
		}
		return Ground.AVENUE;
	}

	/** Where the avenues cross the fence: {x, z} of the middle of each gate, in blocks, and the direction of the fence there. */
	public List<double[]> gates() {
		return List.copyOf(gates);
	}

	/** 1 in the opening of a gate, 2 on one of its two pillars, 0 elsewhere. */
	public int gate(int x, int z) {
		for (double[] g : gates) {
			double dx = x + 0.5 - g[0], dz = z + 0.5 - g[1], along = dx * g[2] + dz * g[3], across = Math.abs(dz * g[2] - dx * g[3]);
			if (across < 1.6 && Math.abs(along) <= GATE) {
				return 1;
			}
		}
		for (double[] g : gates) {
			for (int side = -1; side <= 1; side += 2) {
				if (x == (int) Math.floor(g[0] + side * PILLAR * g[2]) && z == (int) Math.floor(g[1] + side * PILLAR * g[3])) {
					return 2;
				}
			}
		}
		return 0;
	}

	/** The lamps, the benches and the busts. */
	public List<Piece> pieces() {
		return List.copyOf(pieces);
	}

	/** The palms of the avenue that has their name: {x, z}. */
	public List<int[]> palms() {
		return List.copyOf(palms);
	}

	private void crossings(Polyline2 line) {
		int[] xs = park.ringX(0), zs = park.ringZ(0);
		for (int s = 1; s < line.size(); s++) {
			double ax = line.x(s - 1), az = line.z(s - 1), bx = line.x(s), bz = line.z(s);
			for (int k = 0; k < xs.length; k++) {
				int n = (k + 1) % xs.length;
				double ex = xs[n] - xs[k], ez = zs[n] - zs[k], dx = bx - ax, dz = bz - az, det = dx * ez - dz * ex;
				if (Math.abs(det) < 1e-6) {
					continue;
				}
				double t = ((xs[k] - ax) * ez - (zs[k] - az) * ex) / det, u = ((xs[k] - ax) * dz - (zs[k] - az) * dx) / det;
				if (t < 0 || t > 1 || u < 0 || u > 1) {
					continue;
				}
				double gx = (ax + t * dx) / 10, gz = (az + t * dz) / 10, len = Math.hypot(ex, ez);
				// the short side between two long ones takes the direction of the fence round it
				int before = (k + xs.length - 1) % xs.length;
				if (len < 40) {
					ex = xs[n] - xs[before];
					ez = zs[n] - zs[before];
					len = Math.hypot(ex, ez);
				}
				boolean known = false;
				for (double[] g : gates) {
					known |= Math.hypot(g[0] - gx, g[1] - gz) < 5;
				}
				if (!known) {
					gates.add(new double[] {gx, gz, ex / len, ez / len});
				}
			}
		}
	}

	/** The Viale delle Palme: palms in the beds on both sides, lamps and benches in turn along the hedges. */
	private void avenue(Polyline2 line) {
		walk(line, 7, 3.5, (k, x, z, dx, dz) -> {
			for (int side = -1; side <= 1; side += 2) {
				int[] bed = outwards(x, z, -dz * side, dx * side, Ground.BED);
				if (bed != null) {
					int px = (int) Math.floor(bed[0] + 0.5 - dz * side * 1.6), pz = (int) Math.floor(bed[1] + 0.5 + dx * side * 1.6);
					if (ground(px, pz) == Ground.BED) {
						palms.add(new int[] {px, pz});
					}
				}
			}
		});
		along(line, 14, 3, "lampione_storico", 1);
		along(line, 14, 3, "lampione_storico", -1);
		along(line, 14, 10, "panchina_villa", 1);
		along(line, 14, 10, "panchina_villa", -1);
	}

	/**
	 * Puts a piece every {@code step} metres of an avenue, {@code from} metres from its start, at the edge of the paving on
	 * the side {@code side} (1 right, -1 left), turned to the avenue.
	 */
	private void along(Polyline2 line, double step, double from, String id, int side) {
		walk(line, step, from, (k, x, z, dx, dz) -> {
			double ox = -dz * side, oz = dx * side;
			int[] at = outwards(x, z, ox, oz, Ground.AVENUE);
			if (at == null) {
				return;
			}
			String facing = Math.abs(ox) >= Math.abs(oz) ? ox > 0 ? "west" : "east" : oz > 0 ? "north" : "south";
			for (Piece p : pieces) {
				if (Math.abs(p.x() - at[0]) + Math.abs(p.z() - at[1]) < 4) {
					return; // two avenues meet here
				}
			}
			if (free(at[0], at[1])) {
				pieces.add(new Piece(id, at[0], at[1], facing));
			}
		});
	}

	/** Whether one of the hedges of the map takes a column: every one its line goes through, as the generator draws them (CityChunkBuilder.line). */
	public boolean hedge(int x, int z) {
		double px = x * 10.0 + 5, pz = z * 10.0 + 5;
		for (Polyline2 l : hedges) {
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s), length = Math.hypot(bx - ax, bz - az);
				if (Polygon2.segmentDistance(px, pz, ax, az, bx, bz) <= (length > 0 ? 5 * (Math.abs(bx - ax) + Math.abs(bz - az)) / length : 5)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether a tree the map says nothing about is one of the palms of the avenue that has their name. */
	public boolean palm(int x, int z) {
		for (int[] p : palms) {
			if (Math.abs(p[0] - x) <= 5 && Math.abs(p[1] - z) <= 5) {
				return true;
			}
		}
		return false;
	}

	/** Not on the ground of the theatre, the lake or the aviaries, nor right beside them. */
	private boolean free(int x, int z) {
		for (Monument m : plans) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dx = -1; dx <= 1; dx++) {
					if (m.covers(x + dx, z + dz)) {
						return false;
					}
				}
			}
		}
		return gate(x, z) == 0;
	}

	/**
	 * From a point on an avenue to the side: the last column of paving before the bed, or the first one of the bed; null
	 * when no bed comes within nine metres.
	 */
	private int[] outwards(double x, double z, double ox, double oz, Ground wanted) {
		int[] last = null;
		for (double d = 0; d <= 9; d += 0.5) {
			int bx = (int) Math.floor(x + ox * d), bz = (int) Math.floor(z + oz * d);
			switch (ground(bx, bz)) {
				case OUTSIDE -> {
					return null;
				}
				case BED -> {
					// the hedge stands on the edge of the bed, half on the paving: the piece keeps a block from it, and off any other hedge
					double back = 1.2;
					while (back < 3.4 && back < d && hedge((int) Math.floor(x + ox * (d - back)), (int) Math.floor(z + oz * (d - back)))) {
						back += 0.5;
					}
					int[] piece = {(int) Math.floor(x + ox * (d - back)), (int) Math.floor(z + oz * (d - back))};
					if (wanted == Ground.AVENUE && hedge(piece[0], piece[1])) {
						return null;
					}
					return wanted == Ground.BED ? new int[] {bx, bz} : d < 2.2 || last == null || ground(piece[0], piece[1]) != Ground.AVENUE ? null : piece;
				}
				default -> last = new int[] {bx, bz};
			}
		}
		return null;
	}

	private interface Stop {
		void at(int k, double x, double z, double dx, double dz);
	}

	/** Walks a line and stops every {@code step} metres. */
	private static void walk(Polyline2 line, double step, double from, Stop stop) {
		double next = from, done = 0;
		int k = 0;
		for (int s = 1; s < line.size(); s++) {
			double ax = line.x(s - 1) / 10.0, az = line.z(s - 1) / 10.0, bx = line.x(s) / 10.0, bz = line.z(s) / 10.0, len = Math.hypot(bx - ax, bz - az);
			while (len > 0 && next <= done + len) {
				double t = (next - done) / len;
				stop.at(k++, ax + t * (bx - ax), az + t * (bz - az), (bx - ax) / len, (bz - az) / len);
				next += step;
			}
			done += len;
		}
	}
}
