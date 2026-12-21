package it.trapanimafia.world.gen;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The shape of the old Mercato del Pesce of Trapani (Talotti, 1874; TF-19, docs/studi/TRAPANI_FEDELTA_VISIVA.md
 * section 4): an exedra of round arches on square pillars that embraces the square and its fountain, with a deep porch
 * behind the arches, the doors and windows of the rooms in the back wall, a cornice and a low parapet on top.
 * <p>
 * Everything comes from the outline of the building and the place of the fountain in OSM, so that every chunk builds the
 * same market: the arcade runs along the sides of the outline that look at the fountain, one after the other, divided
 * into bays of about four metres (ten on the curve and five along the western wing, as in the photographs). Heights are
 * in blocks above the ground; columns are block coordinates; lengths along the arcade are in blocks.
 */
public final class FishMarket {
	/** What a column of the building is. */
	public enum Part {
		/** Outside the building. */
		NONE,
		/** A pillar of the arcade. */
		PILLAR,
		/** Under an arch, between two pillars. */
		ARCH,
		/** The porch behind the arches. */
		PORCH,
		/** The wall between the porch and the rooms. */
		BACK_WALL,
		/** The outer walls on the other sides. */
		OUTER_WALL,
		/** Inside the rooms. */
		ROOM
	}

	/** What stands under the porch for the sale of the fish. */
	public enum Stall {
		COUNTER, CRATE
	}

	/** The top of the pillars, where the arches spring; the crown of the arches; the cornice; the parapet. */
	public static final int IMPOST = 5, CROWN = 7, CORNICE = 9, PARAPET = 10;
	/** About how wide a bay is, from the middle of a pillar to the next. */
	static final double BAY = 4.1;
	private static final double FRONT = 1.2, PORCH = 5.6, PILLAR_HALF = 0.55;

	/** One straight or curved run of the arcade between two corners, with its bays. */
	private record Run(List<double[]> line, double length, int bays, int first) {
		double pitch() {
			return length / bays;
		}
	}

	/** A column seen from the arcade: how far it is, where along which run, and whether it faces it squarely. */
	private record Place(double distance, Run run, double along, boolean square) {
	}

	private static final Derivato<FishMarket> KEPT = new Derivato<>((data, index) -> find(data));

	private final Polygon2 shape;
	private final double fountainX, fountainZ;
	private final List<Run> runs = new ArrayList<>();
	private final Map<Long, Part> parts = new HashMap<>();
	private final Set<Long> doors = new HashSet<>(), windows = new HashSet<>(), lanterns = new HashSet<>();
	private final List<int[]> bayCentres = new ArrayList<>();
	private final Map<Long, Stall> stalls = new HashMap<>();
	private double[] vendor;

	/** The market of the city data, or null if the building or its fountain is missing. */
	public static FishMarket of(CityData data) {
		return KEPT.of(data);
	}

	private static FishMarket find(CityData data) {
		for (Building b : data.buildings()) {
			if (b.landmark() != CityEnums.Landmark.MERCATO_PESCE) {
				continue;
			}
			double[] c = b.shape().centroid();
			Poi fountain = null;
			for (Poi p : data.pois()) {
				if (p.kind() == CityEnums.PoiKind.MONUMENT && Math.hypot(p.xDm() - c[0], p.zDm() - c[1]) < 400 && !b.shape().contains(p.xDm(), p.zDm())
						&& (fountain == null || Math.hypot(p.xDm() - c[0], p.zDm() - c[1]) < Math.hypot(fountain.xDm() - c[0], fountain.zDm() - c[1]))) {
					fountain = p;
				}
			}
			if (fountain == null) {
				return null;
			}
			FishMarket market = new FishMarket(b.shape(), fountain.xDm() / 10.0, fountain.zDm() / 10.0);
			return market.runs.isEmpty() ? null : market;
		}
		return null;
	}

	FishMarket(Polygon2 shape, double fountainX, double fountainZ) {
		this.shape = shape;
		this.fountainX = fountainX;
		this.fountainZ = fountainZ;
		arcade();
		if (!runs.isEmpty()) {
			columns();
			openings();
		}
	}

	/** The sides of the outline that look at the fountain, joined into runs and divided into bays. */
	private void arcade() {
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		int n = xs.length;
		if (n > 1 && xs[0] == xs[n - 1] && zs[0] == zs[n - 1]) {
			n--;
		}
		boolean[] looks = new boolean[n];
		int start = -1;
		for (int k = 0; k < n; k++) {
			double ax = xs[k] / 10.0, az = zs[k] / 10.0, bx = xs[(k + 1) % n] / 10.0, bz = zs[(k + 1) % n] / 10.0, l = Math.hypot(bx - ax, bz - az);
			if (l == 0) {
				continue;
			}
			double nx = -(bz - az) / l, nz = (bx - ax) / l, mx = (ax + bx) / 2, mz = (az + bz) / 2;
			if (shape.contains((mx + nx * 0.2) * 10, (mz + nz * 0.2) * 10)) {
				nx = -nx;
				nz = -nz;
			}
			looks[k] = (fountainX - mx) * nx + (fountainZ - mz) * nz > 0;
		}
		for (int k = 0; k < n; k++) {
			if (looks[k] && !looks[(k - 1 + n) % n] && run(looks, k) > (start < 0 ? 0 : run(looks, start))) {
				start = k; // the longest chain of such sides
			}
		}
		if (start < 0) {
			return;
		}
		List<double[]> line = new ArrayList<>();
		line.add(new double[] {xs[start] / 10.0, zs[start] / 10.0});
		for (int k = start; looks[k % n]; k++) {
			double[] to = {xs[(k + 1) % n] / 10.0, zs[(k + 1) % n] / 10.0};
			double[] at = line.getLast();
			if (line.size() > 1) {
				double[] from = line.get(line.size() - 2);
				double ux = at[0] - from[0], uz = at[1] - from[1], vx = to[0] - at[0], vz = to[1] - at[1];
				// a corner between two wings, not the next stretch of a curve
				if ((ux * vx + uz * vz) / (Math.hypot(ux, uz) * Math.hypot(vx, vz)) < 0.7) {
					add(line);
					line = new ArrayList<>();
					line.add(at);
				}
			}
			line.add(to);
		}
		add(line);
	}

	private static int run(boolean[] looks, int from) {
		int c = 0;
		while (c < looks.length && looks[(from + c) % looks.length]) {
			c++;
		}
		return c;
	}

	private void add(List<double[]> line) {
		double length = 0;
		for (int k = 1; k < line.size(); k++) {
			length += Math.hypot(line.get(k)[0] - line.get(k - 1)[0], line.get(k)[1] - line.get(k - 1)[1]);
		}
		int bays = (int) Math.round(length / BAY);
		if (bays > 0) {
			runs.add(new Run(List.copyOf(line), length, bays, runs.isEmpty() ? 0 : runs.getLast().first() + runs.getLast().bays()));
		}
	}

	/** A point of a run at a length along it, moved {@code in} blocks into the building. */
	private double[] point(Run run, double along, double in) {
		double left = along;
		for (int k = 1; k < run.line().size(); k++) {
			double[] a = run.line().get(k - 1), b = run.line().get(k);
			double l = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (left <= l || k == run.line().size() - 1) {
				double t = l == 0 ? 0 : left / l, x = a[0] + t * (b[0] - a[0]), z = a[1] + t * (b[1] - a[1]);
				double nx = -(b[1] - a[1]) / l, nz = (b[0] - a[0]) / l;
				double side = shape.contains((x + nx * 0.5) * 10, (z + nz * 0.5) * 10) ? 1 : -1;
				return new double[] {x + nx * side * in, z + nz * side * in};
			}
			left -= l;
		}
		return new double[] {0, 0};
	}

	private Place place(int x, int z) {
		double px = x + 0.5, pz = z + 0.5;
		Place best = null;
		for (Run run : runs) {
			double before = 0;
			for (int k = 1; k < run.line().size(); k++) {
				double[] a = run.line().get(k - 1), b = run.line().get(k);
				double dx = b[0] - a[0], dz = b[1] - a[1], l = Math.hypot(dx, dz);
				double t = l == 0 ? 0 : ((px - a[0]) * dx + (pz - a[1]) * dz) / (l * l), c = Math.max(0, Math.min(1, t));
				double d = Math.hypot(a[0] + c * dx - px, a[1] + c * dz - pz);
				if (best == null || d < best.distance()) {
					// past the two ends of the whole arcade there is no porch: there the building closes with a wall
					boolean past = run == runs.getFirst() && k == 1 && t * l < -0.5
							|| run == runs.getLast() && k == run.line().size() - 1 && (t - 1) * l > 0.5;
					best = new Place(d, run, before + c * l, !past);
				}
				before += l;
			}
		}
		return best;
	}

	private void columns() {
		Set<Long> open = new HashSet<>();
		for (int z = minZ(); z <= maxZ(); z++) {
			for (int x = minX(); x <= maxX(); x++) {
				if (!shape.containsBlock(x, z)) {
					continue;
				}
				Place p = place(x, z);
				if (p.square() && p.distance() < FRONT) {
					double pitch = p.run().pitch(), k = Math.rint(p.along() / pitch);
					parts.put(key(x, z), Math.abs(p.along() - k * pitch) <= PILLAR_HALF ? Part.PILLAR : Part.ARCH);
					open.add(key(x, z));
				} else if (p.square() && p.distance() < PORCH) {
					parts.put(key(x, z), Part.PORCH);
					open.add(key(x, z));
				}
			}
		}
		// on the block grid a pillar can fall between two columns: the nearest one carries it
		for (Run run : runs) {
			for (int k = 0; k <= run.bays(); k++) {
				double[] at = point(run, k * run.pitch(), FRONT / 2);
				int[] c = nearest(at[0], at[1], Part.PILLAR, Part.ARCH);
				if (c != null) {
					parts.put(key(c[0], c[1]), Part.PILLAR);
				}
			}
		}
		for (int z = minZ(); z <= maxZ(); z++) {
			for (int x = minX(); x <= maxX(); x++) {
				if (!shape.containsBlock(x, z) || open.contains(key(x, z))) {
					continue;
				}
				boolean outer = false, back = false;
				for (int dz = -1; dz <= 1; dz++) {
					for (int dx = -1; dx <= 1; dx++) {
						back |= open.contains(key(x + dx, z + dz));
						outer |= (dx == 0 || dz == 0) && !shape.containsBlock(x + dx, z + dz);
					}
				}
				parts.put(key(x, z), outer ? Part.OUTER_WALL : back ? Part.BACK_WALL : Part.ROOM);
			}
		}
	}

	/** In the back wall, behind each arch, a door and a window by turns; a lantern under the porch of every other bay. */
	private void openings() {
		for (Run run : runs) {
			for (int k = 0; k < run.bays(); k++) {
				double middle = (k + 0.5) * run.pitch();
				double[] front = point(run, middle, 2.6), wall = point(run, middle, PORCH + 0.5);
				int[] bay = nearest(front[0], front[1], Part.PORCH), hole = nearest(wall[0], wall[1], Part.BACK_WALL);
				bayCentres.add(bay);
				if (hole != null && Math.hypot(hole[0] + 0.5 - wall[0], hole[1] + 0.5 - wall[1]) < 2) {
					((run.first() + k) % 2 == 0 ? doors : windows).add(key(hole[0], hole[1]));
				}
				if (bay != null && k % 2 == 0) {
					lanterns.add(key(bay[0], bay[1]));
				}
			}
		}
		// the fish: in the exedra, every other bay has two counters side by side and a crate, all looking at the square;
		// the middle bay stays free, and in front of its arch is the place of whoever cries the fish
		int[] exedra = exedra();
		Run run = runs.stream().filter(r -> r.first() == exedra[0]).findFirst().orElseThrow();
		int mid = run.bays() / 2;
		for (int k = 1; k < run.bays(); k += 2) {
			int[] c = bayCentres.get(run.first() + k);
			if (c == null || k == mid) {
				continue;
			}
			int[] out = towardsSquare(c[0], c[1]);
			int ax = Math.abs(out[1]), az = Math.abs(out[0]);
			stall(c[0], c[1], Stall.COUNTER);
			stall(c[0] + ax, c[1] + az, Stall.COUNTER);
			stall(c[0] - ax, c[1] - az, Stall.CRATE);
		}
		double[] in = point(run, (mid + 0.5) * run.pitch(), 0), before = point(run, (mid + 0.5) * run.pitch(), -1.5);
		double l = Math.hypot(before[0] - in[0], before[1] - in[1]);
		vendor = new double[] {before[0], before[1], (before[0] - in[0]) / l, (before[1] - in[1]) / l};
	}

	private void stall(int x, int z, Stall what) {
		if (part(x, z) == Part.PORCH) {
			stalls.put(key(x, z), what);
		}
	}

	private int[] nearest(double px, double pz, Part... kinds) {
		int[] best = null;
		double bestD = Double.MAX_VALUE;
		for (int z = (int) pz - 5; z <= (int) pz + 5; z++) {
			for (int x = (int) px - 5; x <= (int) px + 5; x++) {
				double d = Math.hypot(x + 0.5 - px, z + 0.5 - pz);
				if (d < bestD && List.of(kinds).contains(part(x, z))) {
					bestD = d;
					best = new int[] {x, z};
				}
			}
		}
		return best;
	}

	/** What the column is. */
	public Part part(int x, int z) {
		return parts.getOrDefault(key(x, z), Part.NONE);
	}

	/**
	 * How many blocks over the top of the pillars an arch is open in a column under it: two in the middle of the bay, one
	 * at the sides, where the curve comes down (the block over it is a step upside down, against the pillar).
	 */
	public int archRise(int x, int z) {
		Place p = place(x, z);
		double pitch = p.run().pitch(), off = Math.abs(p.along() - (Math.floor(p.along() / pitch) + 0.5) * pitch);
		return off <= 0.75 ? 2 : 1;
	}

	/** From a column under an arch, the side the nearer pillar is on, {dx, dz}: the thick side of the step that rounds the arch. */
	public int[] towardsPillar(int x, int z) {
		Place p = place(x, z);
		double pitch = p.run().pitch(), middle = (Math.floor(p.along() / pitch) + 0.5) * pitch;
		double[] here = point(p.run(), p.along(), 0), there = point(p.run(), Math.max(0, Math.min(p.run().length(), p.along() + (p.along() < middle ? -1 : 1))), 0);
		double dx = there[0] - here[0], dz = there[1] - here[1];
		return Math.abs(dx) >= Math.abs(dz) ? new int[] {dx > 0 ? 1 : -1, 0} : new int[] {0, dz > 0 ? 1 : -1};
	}

	/** The side of a column that looks at the square, {dx, dz}. */
	public int[] towardsSquare(int x, int z) {
		Place p = place(x, z);
		double[] out = point(p.run(), p.along(), -1), in = point(p.run(), p.along(), 1);
		double dx = out[0] - in[0], dz = out[1] - in[1];
		return Math.abs(dx) > Math.abs(dz) ? new int[] {dx > 0 ? 1 : -1, 0} : new int[] {0, dz > 0 ? 1 : -1};
	}

	/** Whether a door of the rooms opens in the column of the back wall. */
	public boolean door(int x, int z) {
		return doors.contains(key(x, z));
	}

	/** Whether the back wall has a window in the column. */
	public boolean window(int x, int z) {
		return windows.contains(key(x, z));
	}

	/** What stands under the porch in the column for the sale of the fish, or null. */
	public Stall stall(int x, int z) {
		return stalls.get(key(x, z));
	}

	/** The number of counters and crates under the porch. */
	public int stalls() {
		return stalls.size();
	}

	/** The place of whoever cries the fish, in front of the middle arch, and the way they look: {x, z, dx, dz}. */
	public double[] vendor() {
		return vendor.clone();
	}

	/** How high the stone crest over the middle of the exedra rises above the parapet in a column of the front: 2, 1 or 0. */
	public int crest(int x, int z) {
		Place p = place(x, z);
		if (p.run().first() != exedra()[0]) {
			return 0;
		}
		double off = Math.abs(p.along() - p.run().length() / 2);
		return off <= 0.8 ? 2 : off <= 2 ? 1 : 0;
	}

	/** Whether a lantern hangs under the porch over the column. */
	public boolean lantern(int x, int z) {
		return lanterns.contains(key(x, z));
	}

	/** The number of arches of each run of the arcade, in order. */
	public List<Integer> bays() {
		return runs.stream().map(Run::bays).toList();
	}

	/** The column in the middle of the porch of each bay, {x, z}. */
	public List<int[]> bayCentres() {
		return Collections.unmodifiableList(bayCentres);
	}

	/** The longest run, the exedra, by the index of its first bay and its number of bays. */
	public int[] exedra() {
		Run longest = runs.getFirst();
		for (Run r : runs) {
			longest = r.length() > longest.length() ? r : longest;
		}
		return new int[] {longest.first(), longest.bays()};
	}

	/** The column of the fountain in the middle of the square, {x, z}. */
	public int[] fountain() {
		return new int[] {(int) Math.floor(fountainX), (int) Math.floor(fountainZ)};
	}

	public int minX() {
		return Math.floorDiv(shape.minX, 10);
	}

	public int maxX() {
		return Math.floorDiv(shape.maxX, 10);
	}

	public int minZ() {
		return Math.floorDiv(shape.minZ, 10);
	}

	public int maxZ() {
		return Math.floorDiv(shape.maxZ, 10);
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
