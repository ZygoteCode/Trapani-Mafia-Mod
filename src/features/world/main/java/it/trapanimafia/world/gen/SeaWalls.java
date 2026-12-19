package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.signals.BusStops;

/**
 * The city walls that face the sea, like the Mura di Tramontana: what lies on their sea side is shore, rocks and beach,
 * not town. A city wall is a <em>rampart</em> when the sea lies on one side of it, within {@link #REACH} blocks, for most
 * of its length. How high the promenade runs on top of them, and the steps up to it, is in
 * {@link it.trapanimafia.world.WallWalk}. Pure function of the dataset, unit-tested in {@code SeaWallsTest}.
 */
public final class SeaWalls {
	/** How far from a rampart the sea may be, and how deep the shore below it reaches, in blocks. */
	public static final double REACH = 40;
	/** Half the width of a city wall as the generator builds it (blocks): the cells within it are the wall. */
	public static final double HALF = 1.5;

	/**
	 * The ramparts: for every barrier, +1 when the sea lies on the left normal (-dz, dx) of its line, -1 on the right,
	 * 0 when it is not a rampart.
	 */
	public record Plan(byte[] seaSide) {
		public boolean rampart(int barrier) {
			return barrier >= 0 && barrier < seaSide.length && seaSide[barrier] != 0;
		}
	}

	private static volatile CityData cachedFor;
	private static volatile Plan cached;

	private SeaWalls() {
	}

	public static Plan of(CityData data, CityIndex index) {
		if (cachedFor != data) {
			synchronized (SeaWalls.class) {
				if (cachedFor != data) {
					cached = plan(data);
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	static Plan plan(CityData data) {
		byte[] side = new byte[data.barriers().size()];
		for (int w = 0; w < side.length; w++) {
			side[w] = (byte) seaSide(data, data.barriers().get(w));
		}
		return new Plan(side);
	}

	/** Barriers within {@link #REACH} of the area that are ramparts: the candidates for {@link #seaward}. */
	public static int[] near(CityIndex index, Plan plan, int x0, int z0, int x1, int z1) {
		int r = (int) Math.ceil(REACH) + 1;
		return java.util.Arrays.stream(index.barriers(x0 - r, z0 - r, x1 + r, z1 + r)).filter(plan::rampart).toArray();
	}

	/**
	 * Signed distance of (x, z) from the nearest rampart, positive towards the sea; NaN when no rampart is within
	 * {@link #REACH} blocks or (x, z) lies beyond the ends of the nearest one.
	 */
	public static double seaward(CityData data, CityIndex index, Plan plan, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return seaward(data, plan, near(index, plan, bx, bz, bx, bz), x, z);
	}

	public static double seaward(CityData data, Plan plan, int[] ramparts, double x, double z) {
		double best = REACH, signed = Double.NaN;
		for (int w : ramparts) {
			double[] m = measure(data.barriers().get(w).line(), plan.seaSide()[w], x, z);
			if (m != null && m[0] <= best) {
				best = m[0];
				signed = m[1];
			}
		}
		return signed;
	}

	/**
	 * True on the land between a rampart and the sea, the rocks and the beach: not the wall itself, nor a building, nor a
	 * street that cars use.
	 */
	public static boolean foreshore(CityData data, CityIndex index, Plan plan, int x, int z) {
		if (!data.landMask().isLand(x, z) || BusStops.insideBuilding(data, index, x, z) || barrierCell(data, index, x, z)
				|| carRoadCell(data, index, x, z)) {
			return false;
		}
		double s = seaward(data, index, plan, x + 0.5, z + 0.5);
		return s > HALF;
	}

	/** True where the generator builds a barrier: within {@link #HALF} blocks of a city wall, half a block of the rest. */
	static boolean barrierCell(CityData data, CityIndex index, int x, int z) {
		for (int w : index.barriers(x - 2, z - 2, x + 2, z + 2)) {
			Barrier b = data.barriers().get(w);
			double half = b.kind() == BarrierKind.CITY_WALL ? HALF : 0.5;
			if (b.line().size() >= 2 && distance(b.line(), x + 0.5, z + 0.5) <= half) {
				return true;
			}
		}
		return false;
	}

	/** True on the carriageway of a street that cars use, as the generator rasterizes it. */
	static boolean carRoadCell(CityData data, CityIndex index, int x, int z) {
		for (int ri : index.roads(x - 8, z - 8, x + 8, z + 8)) {
			Road r = data.roads().get(ri);
			if (r.kind().carriesCars() && r.line().size() >= 2 && distance(r.line(), x + 0.5, z + 0.5) <= r.widthDm() / 20.0 + 0.5) {
				return true;
			}
		}
		return false;
	}

	private static int seaSide(CityData data, Barrier b) {
		if (b.kind() != BarrierKind.CITY_WALL || b.line().size() < 2) {
			return 0;
		}
		Polyline2 l = b.line();
		int total = 0, left = 0, right = 0;
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
			double len = Math.hypot(bx - ax, bz - az);
			if (len < 1e-6) {
				continue;
			}
			double ux = (bx - ax) / len, uz = (bz - az) / len;
			for (double t = 2; t < len; t += 4) {
				double px = ax + ux * t, pz = az + uz * t;
				total++;
				if (seaWithin(data, px, pz, -uz, ux)) {
					left++;
				}
				if (seaWithin(data, px, pz, uz, -ux)) {
					right++;
				}
			}
		}
		if (total == 0) {
			return 0;
		}
		if (left >= 0.6 * total && right <= 0.1 * total) {
			return 1;
		}
		if (right >= 0.6 * total && left <= 0.1 * total) {
			return -1;
		}
		return 0;
	}

	private static boolean seaWithin(CityData data, double px, double pz, double nx, double nz) {
		for (int k = 2; k <= REACH; k++) {
			if (!data.landMask().isLand((int) Math.floor(px + nx * k), (int) Math.floor(pz + nz * k))) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The cardinal direction towards the sea from a point on top of a rampart (within 3 blocks of its line), as
	 * {dx, dz}; null elsewhere.
	 */
	public static int[] towardsSea(CityData data, CityIndex index, Plan plan, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		for (int w : index.barriers(bx - 4, bz - 4, bx + 4, bz + 4)) {
			if (plan.rampart(w) && distance(data.barriers().get(w).line(), x, z) <= 3) {
				double[] n = seaNormal(data.barriers().get(w).line(), plan.seaSide()[w], x, z);
				if (n != null) {
					return cardinal(n);
				}
			}
		}
		return null;
	}

	private static int[] cardinal(double[] n) {
		return Math.abs(n[0]) >= Math.abs(n[1]) ? new int[]{n[0] > 0 ? 1 : -1, 0} : new int[]{0, n[1] > 0 ? 1 : -1};
	}

	/** The unit normal of the rampart's line towards the sea, at the segment nearest to (x, z). */
	private static double[] seaNormal(Polyline2 l, int side, double x, double z) {
		double best = Double.MAX_VALUE;
		double[] n = null;
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
			double len = Math.hypot(bx - ax, bz - az);
			if (len < 1e-6) {
				continue;
			}
			double d = segment(ax, az, bx, bz, x, z);
			if (d < best) {
				best = d;
				n = new double[]{-(bz - az) / len * side, (bx - ax) / len * side};
			}
		}
		return n;
	}

	/**
	 * {distance, signed distance towards the sea} of (x, z) from the line; the signed one is NaN beyond the ends of
	 * the line. At a corner the side is taken from the two segments that meet there.
	 */
	static double[] measure(Polyline2 l, int side, double x, double z) {
		int n = l.size();
		double best = Double.MAX_VALUE, bt = 0, qx = 0, qz = 0;
		int seg = -1;
		for (int i = 1; i < n; i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
			double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
			double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0.0, 1.0);
			double px = ax + t * dx, pz = az + t * dz, d = Math.hypot(px - x, pz - z);
			if (d < best) {
				best = d;
				seg = i;
				bt = t;
				qx = px;
				qz = pz;
			}
		}
		if (seg < 0) {
			return null;
		}
		if ((seg == 1 && bt <= 0) || (seg == n - 1 && bt >= 1)) {
			return new double[]{best, Double.NaN};
		}
		double[] nn = normal(l, seg);
		if (bt <= 0 || bt >= 1) {
			double[] other = normal(l, bt <= 0 ? seg - 1 : seg + 1);
			nn = new double[]{nn[0] + other[0], nn[1] + other[1]};
		}
		double dot = (x - qx) * nn[0] + (z - qz) * nn[1];
		return new double[]{best, (dot >= 0 ? best : -best) * side};
	}

	private static double[] normal(Polyline2 l, int i) {
		double dx = (l.x(i) - l.x(i - 1)) / 10.0, dz = (l.z(i) - l.z(i - 1)) / 10.0;
		double len = Math.hypot(dx, dz);
		return len < 1e-9 ? new double[]{0, 0} : new double[]{-dz / len, dx / len};
	}

	static double distance(Polyline2 l, double x, double z) {
		double best = Double.MAX_VALUE;
		for (int i = 1; i < l.size(); i++) {
			best = Math.min(best, segment(l.x(i - 1) / 10.0, l.z(i - 1) / 10.0, l.x(i) / 10.0, l.z(i) / 10.0, x, z));
		}
		return best;
	}

	private static double segment(double ax, double az, double bx, double bz, double x, double z) {
		double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
		double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0.0, 1.0);
		return Math.hypot(ax + t * dx - x, az + t * dz - z);
	}
}
