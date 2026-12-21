package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Bus stop poles at the real stops of OpenStreetMap ({@code highway=bus_stop}), and along the lines ({@link Linee}) where the map has none: the sign cell on the
 * sidewalk, its rotation towards the street and the numbers of the real lines that stop there. Pure function of the dataset,
 * unit-tested; the generator places the signs.
 */
public final class BusStops {
	/** A line serves a stop when one of its stops lies this close, in blocks. */
	public static final double SERVED_WITHIN = 25;

	/** A stop: where the sign stands, its rotation (0–15, sign rotation, 0 = facing south) and the lines. */
	public record Stop(int x, int z, int signX, int signZ, int rotation, List<String> lines) {
	}

	/**
	 * The stretch of the carriageway where the bus stops, before its pole: where it begins at the kerb, behind the bus, the way the bus goes, {ux, uz}, and the way from the
	 * kerb to the middle of the street, {nx, nz}. Nobody parks there.
	 */
	public record Zone(double x, double z, double ux, double uz, double nx, double nz) {
		public static final double LONG = 15, WIDE = 2.6;

		/** Whether a point is in it, or so near. */
		public boolean holds(double px, double pz, double more) {
			double along = (px - x) * ux + (pz - z) * uz, across = (px - x) * nx + (pz - z) * nz;
			return along > -more && along < LONG + more && across > -more - 1 && across < WIDE + more;
		}
	}

	private static final Derivato<List<Stop>> KEPT = new Derivato<>((data, index) -> List.copyOf(plan(data, index)));
	private static final Derivato<List<Zone>> ZONES = new Derivato<>((data, index) -> of(data, index).stream().map(s -> zone(data, index, s)).filter(java.util.Objects::nonNull).toList());

	private BusStops() {
	}

	public static List<Stop> of(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	/** Where the buses stop along the streets, a stretch for each pole that has one. */
	public static List<Zone> zones(CityData data, CityIndex index) {
		return ZONES.of(data, index);
	}

	private static Zone zone(CityData data, CityIndex index, Stop s) {
		Road r = Linee.terminal(s.x, s.z) ? null : SignalPlan.nearestCarRoad(data, index, s.signX + 0.5, s.signZ + 0.5);
		if (r == null || r.layer() != 0) {
			return null;
		}
		double[] q = nearestPoint(r, s.signX + 0.5, s.signZ + 0.5), axis = SignalPlan.tangent(r.line(), q[0], q[1]);
		double half = r.widthDm() / 20.0, d = Math.hypot(s.signX + 0.5 - q[0], s.signZ + 0.5 - q[1]);
		if (d > half + 4 || d < 0.5) {
			return null;
		}
		// the pole is on the right of who drives: that says which way the bus goes
		double side = Math.signum(-axis[1] * (s.signX + 0.5 - q[0]) + axis[0] * (s.signZ + 0.5 - q[1]));
		double ux = r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY) ? axis[0] : axis[0] * side, uz = r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY) ? axis[1] : axis[1] * side;
		double nx = axis[1] * side, nz = -axis[0] * side;
		return new Zone(q[0] - nx * half - ux * (Zone.LONG - 2), q[1] - nz * half - uz * (Zone.LONG - 2), ux, uz, nx, nz);
	}

	public static List<Stop> plan(CityData data, CityIndex index) {
		List<Stop> out = new ArrayList<>();
		add(out, data, index, Linee.TERMINAL_X, Linee.TERMINAL_Z); // the board of the departures
		// the stops of the coaches in the towns of the province (phase 20 [PV-6])
		List<it.trapanimafia.core.provincia.Fermate.Fermata> coaches = it.trapanimafia.core.provincia.Fermate.all().stream()
				.filter(f -> f.mezzo() == it.trapanimafia.core.provincia.Fermate.Mezzo.CORRIERA && data.inRegion(f.x(), f.z())).toList();
		for (var f : coaches) {
			add(out, data, index, f.x(), f.z());
		}
		for (Poi p : data.pois()) {
			if (p.kind() != PoiKind.BUS_STOP || coaches.stream().anyMatch(f -> Math.hypot(f.x() - p.blockX(), f.z() - p.blockZ()) < 16)) {
				continue;
			}
			int x = p.blockX(), z = p.blockZ();
			add(out, data, index, x, z);
		}
		for (Linee.Linea l : Linee.all()) {
			for (Linee.Fermata f : l.stops) {
				if (out.stream().noneMatch(s -> Math.hypot(s.x() - f.x(), s.z() - f.z()) < 32)) {
					// on the right of who drives, over the kerb
					double[] a = point(l, f.way() - 3), b = point(l, f.way() + 3);
					double dx = b[0] - a[0], dz = b[1] - a[1], d = Math.max(1e-6, Math.hypot(dx, dz));
					Road road = SignalPlan.nearestCarRoad(data, index, f.x() + 0.5, f.z() + 0.5);
					double out2 = (road == null ? 3 : Math.max(1, road.widthDm() / 20.0)) + 1.4;
					add(out, data, index, (int) Math.floor(f.x() + 0.5 - dz / d * out2), (int) Math.floor(f.z() + 0.5 + dx / d * out2));
				}
			}
		}
		return out;
	}

	private static double[] point(Linee.Linea l, double way) {
		double walked = 0;
		for (int i = 1; i < l.route.size(); i++) {
			double[] a = l.route.get(i - 1), b = l.route.get(i);
			double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (walked + d >= way && d > 1e-6) {
				double t = Math.clamp((way - walked) / d, 0, 1);
				return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
			}
			walked += d;
		}
		return l.route.getLast();
	}

	private static void add(List<Stop> out, CityData data, CityIndex index, int x, int z) {
		int[] cell = signCell(data, index, x, z);
		if (cell != null) {
			Road road = SignalPlan.nearestCarRoad(data, index, cell[0] + 0.5, cell[1] + 0.5);
			int rotation = 0;
			if (road != null) {
				double[] q = nearestPoint(road, cell[0] + 0.5, cell[1] + 0.5);
				double yaw = Math.toDegrees(Math.atan2(-(q[0] - cell[0] - 0.5), q[1] - cell[1] - 0.5));
				rotation = Math.floorMod((int) Math.round(yaw / 22.5), 16);
			}
			out.add(new Stop(x, z, cell[0], cell[1], rotation, linesAt(x, z)));
		}
	}

	/** Labels of the real lines with a stop near (x, z), in numeric order. */
	static List<String> linesAt(int x, int z) {
		if (Linee.terminal(x, z)) {
			return Linee.all().stream().map(l -> l.label).toList();
		}
		TreeSet<String> labels = new TreeSet<>((a, b) -> {
			int na = number(a), nb = number(b);
			return na != nb ? Integer.compare(na, nb) : a.compareTo(b);
		});
		for (Linee.Linea l : Linee.all()) {
			if (l.stops.stream().anyMatch(f -> Math.hypot(f.x() - x, f.z() - z) < SERVED_WITHIN)) {
				labels.add(l.label);
			}
		}
		var coach = it.trapanimafia.core.provincia.Fermate.near(x + 0.5, z + 0.5, 4);
		if (coach != null) {
			labels.addAll(coach.giri().keySet());
		}
		return List.copyOf(labels);
	}

	private static int number(String s) {
		StringBuilder d = new StringBuilder();
		for (char c : s.toCharArray()) {
			if (Character.isDigit(c)) {
				d.append(c);
			} else {
				break;
			}
		}
		return d.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(d.toString());
	}

	/** The stop's own cell, or the nearest cell within 3 blocks that is neither inside a building nor on the carriageway. */
	private static int[] signCell(CityData data, CityIndex index, int x, int z) {
		for (int r = 0; r <= 3; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int cx = x + dx, cz = z + dz;
					if (!insideBuilding(data, index, cx, cz) && offCarriageway(data, index, cx + 0.5, cz + 0.5)) {
						return new int[]{cx, cz};
					}
				}
			}
		}
		return null;
	}

	public static boolean insideBuilding(CityData data, CityIndex index, int x, int z) {
		for (int b : index.buildings(x - 1, z - 1, x + 1, z + 1)) {
			Building bd = data.buildings().get(b);
			if (bd.shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	public static boolean offCarriageway(CityData data, CityIndex index, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		for (int ri : index.roads(bx - 10, bz - 10, bx + 10, bz + 10)) {
			Road r = data.roads().get(ri);
			if (!r.kind().carriesCars() || r.layer() != 0) {
				continue;
			}
			if (Math.sqrt(SignalPlan.distanceSq(r.line(), x, z)) < Math.max(1.0, r.widthDm() / 20.0) + 0.6) {
				return false;
			}
		}
		return true;
	}

	static double[] nearestPoint(Road road, double x, double z) {
		double best = Double.MAX_VALUE;
		double[] q = {x, z};
		var l = road.line();
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
			double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
			double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0.0, 1.0);
			double px = ax + t * dx, pz = az + t * dz;
			double d = (px - x) * (px - x) + (pz - z) * (pz - z);
			if (d < best) {
				best = d;
				q = new double[]{px, pz};
			}
		}
		return q;
	}
}
