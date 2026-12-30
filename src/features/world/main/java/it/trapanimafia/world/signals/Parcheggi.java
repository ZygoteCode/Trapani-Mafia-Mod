package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.RouteFinder;

import java.util.ArrayList;
import java.util.List;

/**
 * The car parks of the map and how their stalls lie: rows five metres deep on the two sides of lanes six metres wide, back to back with those of the next lane,
 * along the longest side of the park or along the lane the map has in it, whichever finds room for more cars. Pure function of the dataset: the paint (Righe) and
 * the cars (ParkingSpots) read the same stalls.
 */
public final class Parcheggi {
	/** The size of a stall, the width of a lane, in metres; how small a car park may be, in square metres. */
	public static final double WIDE = 2.5, DEEP = 5, LANE = 6;
	private static final double SMALLEST = 85, MODULE = 2 * DEEP + LANE;

	/**
	 * A stall: its middle, the way from the lane to its far end, {ux, uz}.
	 *
	 * @param backed whether there is another one behind it
	 */
	public record Stall(double x, double z, double ux, double uz, boolean backed) {
	}

	/** A car park: its area in the dataset, its stalls, the box that holds them. */
	public record Lot(int area, List<Stall> stalls, int x0, int z0, int x1, int z1) {
	}

	private static final Derivato<List<Lot>> KEPT = new Derivato<>(Parcheggi::plan);

	private Parcheggi() {
	}

	public static List<Lot> of(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	private static List<Lot> plan(CityData data, CityIndex index) {
		// each by itself, several at a time: there are hundreds of them, and the world waits for them when it opens
		return java.util.stream.IntStream.range(0, data.areas().size()).parallel().filter(a -> {
			Area area = data.areas().get(a);
			// where the buses stand there are no cars
			return area.kind() == AreaKind.PARKING && area.shape().areaSquareMetres() >= SMALLEST && !area.shape().contains(Linee.BAYS[1][0] * 10, Linee.BAYS[1][1] * 10);
		}).mapToObj(a -> lot(data, index, a)).filter(lot -> !lot.stalls.isEmpty()).toList();
	}

	/** The same for the thread of the game, that never waits: none, until they are known. */
	public static List<Lot> pronti(CityData data, CityIndex index, int x0, int z0, int x1, int z1) {
		return KEPT.oppure(data, index, List.of()).stream().filter(l -> l.x0 <= x1 && l.x1 >= x0 && l.z0 <= z1 && l.z1 >= z0).toList();
	}

	/** The car parks that touch a rectangle. */
	public static List<Lot> in(CityData data, CityIndex index, int x0, int z0, int x1, int z1) {
		return of(data, index).stream().filter(l -> l.x0 <= x1 && l.x1 >= x0 && l.z0 <= z1 && l.z1 >= z0).toList();
	}

	private static Lot lot(CityData data, CityIndex index, int a) {
		Polygon2 shape = data.areas().get(a).shape();
		int x0 = Math.floorDiv(shape.minX, 10) - 1, z0 = Math.floorDiv(shape.minZ, 10) - 1, x1 = Math.floorDiv(shape.maxX, 10) + 1, z1 = Math.floorDiv(shape.maxZ, 10) + 1;
		List<Road> lanes = new ArrayList<>();
		double[] along = null;
		double longest = 0;
		for (int r : index.roads(x0, z0, x1, z1)) {
			Road road = data.roads().get(r);
			if (!RouteFinder.drivable(road) || road.layer() != 0) {
				continue;
			}
			lanes.add(road);
			Polyline2 l = road.line();
			for (int i = 1; i < l.size(); i++) {
				double dx = (l.x(i) - l.x(i - 1)) / 10.0, dz = (l.z(i) - l.z(i - 1)) / 10.0, d = Math.hypot(dx, dz);
				if (d > longest && shape.contains((l.x(i) + l.x(i - 1)) / 2.0, (l.z(i) + l.z(i - 1)) / 2.0)) {
					longest = d;
					along = new double[] {dx / d, dz / d};
				}
			}
		}
		double[] side = null;
		longest = 0;
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		for (int i = 0; i < xs.length; i++) {
			int j = (i + 1) % xs.length;
			double dx = (xs[j] - xs[i]) / 10.0, dz = (zs[j] - zs[i]) / 10.0, d = Math.hypot(dx, dz);
			if (d > longest) {
				longest = d;
				side = new double[] {dx / d, dz / d};
			}
		}
		List<Stall> best = List.of();
		for (double[] way : new double[][] {side, side == null ? null : new double[] {-side[1], side[0]}, along, along == null ? null : new double[] {-along[1], along[0]}}) {
			if (way == null) {
				continue;
			}
			for (double phase = 0; phase < MODULE; phase += 1) {
				List<Stall> found = rows(shape, lanes, data, index, way[0], way[1], phase);
				// along the side that is longest, unless another way has clearly more
				if (found.size() > best.size() * (best.isEmpty() ? 1 : 1.02)) {
					best = found;
				}
			}
		}
		return new Lot(a, List.copyOf(best), x0, z0, x1, z1);
	}

	/** The stalls of the rows along a direction, the first row so far from the edge. */
	private static List<Stall> rows(Polygon2 shape, List<Road> lanes, CityData data, CityIndex index, double ux, double uz, double phase) {
		double vx = -uz, vz = ux, u0 = Double.MAX_VALUE, u1 = -Double.MAX_VALUE, v0 = Double.MAX_VALUE, v1 = -Double.MAX_VALUE;
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		for (int i = 0; i < xs.length; i++) {
			double x = xs[i] / 10.0, z = zs[i] / 10.0, u = x * ux + z * uz, v = x * vx + z * vz;
			u0 = Math.min(u0, u);
			u1 = Math.max(u1, u);
			v0 = Math.min(v0, v);
			v1 = Math.max(v1, v);
		}
		List<Stall> out = new ArrayList<>();
		int across = (int) ((u1 - u0 - 0.4) / WIDE);
		double first = u0 + (u1 - u0 - across * WIDE) / 2;
		for (double v = v0 + 0.3 - phase; v < v1; v += MODULE) {
			for (int k = 0; k < across; k++) {
				double u = first + (k + 0.5) * WIDE;
				boolean near = fits(shape, lanes, data, index, ux, uz, vx, vz, u, v + DEEP / 2), far = fits(shape, lanes, data, index, ux, uz, vx, vz, u, v + DEEP * 1.5 + LANE);
				if (near) {
					boolean backed = fits(shape, lanes, data, index, ux, uz, vx, vz, u, v - DEEP / 2);
					out.add(new Stall(u * ux + (v + DEEP / 2) * vx, u * uz + (v + DEEP / 2) * vz, -vx, -vz, backed));
				}
				if (far) {
					boolean backed = fits(shape, lanes, data, index, ux, uz, vx, vz, u, v + MODULE + DEEP / 2);
					out.add(new Stall(u * ux + (v + DEEP * 1.5 + LANE) * vx, u * uz + (v + DEEP * 1.5 + LANE) * vz, vx, vz, backed));
				}
			}
		}
		return out;
	}

	/** Whether a stall with its middle there is whole within the park, off the lanes of the map and out of the buildings. */
	private static boolean fits(Polygon2 shape, List<Road> lanes, CityData data, CityIndex index, double ux, double uz, double vx, double vz, double u, double v) {
		for (int c = 0; c < 4; c++) {
			double a = u + (c % 2 == 0 ? -1 : 1) * (WIDE / 2 - 0.15), b = v + (c < 2 ? -1 : 1) * (DEEP / 2 - 0.15);
			if (!shape.contains((a * ux + b * vx) * 10, (a * uz + b * vz) * 10)) {
				return false;
			}
		}
		double x = u * ux + v * vx, z = u * uz + v * vz;
		for (Road r : lanes) {
			double half = Math.max(2, r.widthDm() / 20.0);
			for (double b : new double[] {-DEEP / 2 + 0.4, 0, DEEP / 2 - 0.4}) {
				if (r.line().distance((x + b * vx) * 10, (z + b * vz) * 10) / 10 < half + WIDE / 2 - 0.3) {
					return false;
				}
			}
		}
		return !BusStops.insideBuilding(data, index, (int) Math.floor(x), (int) Math.floor(z));
	}
}
