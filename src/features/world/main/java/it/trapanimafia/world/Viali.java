package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The avenues of two carriageways, Via Fardella before all: OpenStreetMap draws each carriageway as a street of its own with its lanes;
 * the photographs show that the cars park along them and that between the two there are four metres of reservation, a bed of earth
 * within its kerb where the ficus grow. Two one-way streets of the same name that run side by side in opposite directions are one of
 * these avenues.
 * <p>
 * Pure function of the dataset; the importer uses {@link #widened} to give the carriageways their width.
 */
public final class Viali {
	/** How far apart the two axes may be, and the width of the reservation, in blocks. */
	private static final double LEAST = 8.5, MOST = 24, RESERVATION = 4;
	private static final int CELL = 32;

	/**
	 * A column between the two carriageways.
	 *
	 * @param off  how far it is from the middle of the reservation, in blocks
	 * @param half half the width of the reservation there
	 */
	public record Place(double off, double half) {
		/** Whether it is in the bed, a step within the kerb on each side. */
		public boolean bed() {
			return half >= 1.6 && Math.abs(off) <= half - 0.95;
		}
	}

	private static volatile CityData cachedFor;
	private static volatile Viali cached;

	private final CityData data;
	/** The carriageways that reach a square of the city. */
	private final Map<Long, List<Integer>> cells = new HashMap<>();
	/** How far each street is from its other carriageway, 0 for the ordinary ones. */
	private final double[] apart;

	private Viali(CityData data) {
		this.data = data;
		apart = apart(data.roads());
		for (int r = 0; r < apart.length; r++) {
			if (apart[r] > 0) {
				Polyline2 l = data.roads().get(r).line();
				int reach = (int) MOST;
				for (int cz = Math.floorDiv(Math.floorDiv(l.minZ, 10) - reach, CELL); cz <= Math.floorDiv(Math.floorDiv(l.maxZ, 10) + reach, CELL); cz++) {
					for (int cx = Math.floorDiv(Math.floorDiv(l.minX, 10) - reach, CELL); cx <= Math.floorDiv(Math.floorDiv(l.maxX, 10) + reach, CELL); cx++) {
						cells.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, k -> new ArrayList<>()).add(r);
					}
				}
			}
		}
	}

	public static Viali of(CityData data) {
		if (cachedFor != data) {
			synchronized (Viali.class) {
				if (cachedFor != data) {
					cached = new Viali(data);
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	/** Whether a street is one of the two carriageways of an avenue. */
	public boolean carriageway(int road) {
		return apart[road] > 0;
	}

	/** The carriageways there are, by their number in the data. */
	public List<Integer> carriageways() {
		List<Integer> out = new ArrayList<>();
		for (int r = 0; r < apart.length; r++) {
			if (apart[r] > 0) {
				out.add(r);
			}
		}
		return out;
	}

	/** Where column (x, z) is between two carriageways; null anywhere else, and on the carriageways themselves. */
	public Place at(int x, int z) {
		List<Integer> near = cells.get((long) Math.floorDiv(x, CELL) << 32 | Math.floorDiv(z, CELL) & 0xFFFFFFFFL);
		if (near == null) {
			return null;
		}
		double px = x + 0.5, pz = z + 0.5, least = MOST;
		int first = -1;
		double[] a = null;
		for (int r : near) {
			double[] q = nearest(data.roads().get(r).line(), px, pz);
			double d = Math.hypot(q[0] - px, q[1] - pz);
			if (d < least) {
				least = d;
				first = r;
				a = q;
			}
		}
		if (first < 0 || least < data.roads().get(first).widthDm() / 20.0) {
			return null;
		}
		double other = MOST;
		int second = -1;
		for (int r : near) {
			if (r == first || data.roads().get(r).name() != data.roads().get(first).name()) {
				continue;
			}
			double[] q = nearest(data.roads().get(r).line(), px, pz);
			double d = Math.hypot(q[0] - px, q[1] - pz);
			if (d < other && q[2] * a[2] + q[3] * a[3] < -0.8 && (q[0] - px) * (a[0] - px) + (q[1] - pz) * (a[1] - pz) < -0.8 * d * least) {
				other = d;
				second = r;
			}
		}
		if (second < 0 || other < data.roads().get(second).widthDm() / 20.0 || other + least > MOST) {
			return null;
		}
		double inner = least - data.roads().get(first).widthDm() / 20.0, outer = other - data.roads().get(second).widthDm() / 20.0, half = (inner + outer) / 2;
		return new Place(half - inner, half);
	}

	// ------------------------------------------------------------------ which streets

	/** For every street, how far its other carriageway is, in blocks; 0 for those that have none. */
	private static double[] apart(List<Road> roads) {
		double[] out = new double[roads.size()];
		Map<Integer, List<Integer>> named = new HashMap<>();
		for (int r = 0; r < out.length; r++) {
			if (candidate(roads.get(r))) {
				named.computeIfAbsent(roads.get(r).name(), k -> new ArrayList<>()).add(r);
			}
		}
		for (int r = 0; r < out.length; r++) {
			if (!candidate(roads.get(r))) {
				continue;
			}
			List<double[]> points = samples(roads.get(r).line());
			List<Double> far = new ArrayList<>();
			for (double[] p : points) {
				double d = twin(roads, named.get(roads.get(r).name()), r, p);
				if (d > 0) {
					far.add(d);
				}
			}
			if (!points.isEmpty() && far.size() >= points.size() * 0.6) {
				far.sort(null);
				out[r] = far.get(far.size() / 2);
			}
		}
		return out;
	}

	private static boolean candidate(Road r) {
		return r.name() >= 0 && r.hasFlag(CityEnums.FLAG_ONEWAY) && r.layer() == 0 && r.line().size() > 1 && r.kind().carriesCars() && r.kind() != RoadKind.SERVICE && r.kind() != RoadKind.TRACK
				&& r.kind() != RoadKind.MOTORWAY && r.kind() != RoadKind.TRUNK;
	}

	/** How far the street of the same name that comes the other way is from a point of a street; 0 for none. */
	private static double twin(List<Road> roads, List<Integer> named, int road, double[] p) {
		double best = 0, least = MOST, dx = p[0] * 10, dz = p[1] * 10, reach = MOST * 10;
		for (int o : named) {
			Polyline2 l = roads.get(o).line();
			if (o == road || l.minX > dx + reach || l.maxX < dx - reach || l.minZ > dz + reach || l.maxZ < dz - reach) {
				continue;
			}
			double[] q = nearest(l, p[0], p[1]);
			double d = Math.hypot(q[0] - p[0], q[1] - p[1]);
			// beside it, not further on along it
			if (d >= LEAST && d < least && q[2] * p[2] + q[3] * p[3] < -0.9 && Math.abs((q[0] - p[0]) * p[2] + (q[1] - p[1]) * p[3]) < 0.3 * d) {
				least = d;
				best = d;
			}
		}
		return best;
	}

	/**
	 * The same streets, the carriageways of the avenues as wide as they are: up to a reservation of four metres, no more than ten for the
	 * main streets and seven and a half, a lane and the parked cars, for those of the council estates.
	 */
	public static List<Road> widened(List<Road> roads) {
		double[] apart = apart(roads);
		List<Road> out = new ArrayList<>(roads);
		for (int r = 0; r < apart.length; r++) {
			Road road = roads.get(r);
			boolean main = road.kind() == RoadKind.PRIMARY || road.kind() == RoadKind.SECONDARY || road.kind() == RoadKind.TERTIARY;
			int width = Math.min(main ? 100 : 75, (int) Math.round((apart[r] - RESERVATION) * 10));
			if (apart[r] > 0 && width > road.widthDm()) {
				out.set(r, new Road(road.osmRef(), road.kind(), road.line(), width, road.surface(), road.name(), road.layer(), road.flags()));
			}
		}
		return out;
	}

	/** Points every eight blocks of a line with its direction there: {x, z, ux, uz}. */
	private static List<double[]> samples(Polyline2 l) {
		List<double[]> out = new ArrayList<>();
		double rest = 3;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
			for (; rest < len; rest += 8) {
				out.add(new double[] {ax + ux / len * rest, az + uz / len * rest, ux / len, uz / len});
			}
			rest -= len;
		}
		return out;
	}

	/** The point of a line nearest to another and the direction of the line there: {x, z, ux, uz}, in blocks. */
	private static double[] nearest(Polyline2 l, double px, double pz) {
		double least = Double.MAX_VALUE;
		double[] best = {l.x(0) / 10.0, l.z(0) / 10.0, 1, 0};
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len2 = ux * ux + uz * uz;
			if (len2 < 1e-9) {
				continue;
			}
			double t = Math.clamp(((px - ax) * ux + (pz - az) * uz) / len2, 0.0, 1.0), qx = ax + ux * t, qz = az + uz * t, d = (qx - px) * (qx - px) + (qz - pz) * (qz - pz);
			if (d < least) {
				least = d;
				double len = Math.sqrt(len2);
				best = new double[] {qx, qz, ux / len, uz / len};
			}
		}
		return best;
	}
}
