package it.trapanimafia.sanita;

import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.RouteFinder;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * How an ambulance gets to somebody (phase 27 [OS-4]): the nearest street it fits in, along which streets it comes from the side of its post, where it stops, a little past who waits so that the doors behind are by them; and the way on from
 * there. From the map alone, so that it can be looked for aside. Pure.
 *
 * @param arrivo   the streets it comes by, along their middle, to where it stops
 * @param corsia   how far to the right of the middle it keeps
 * @param stop     where it stands: x, z, yaw
 * @param stretto  whether nobody can pass beside it
 * @param partenza the streets on to where it goes next, empty when they are not on this map
 * @param metri    how long that way is; as the crow flies and a third more when it is not on this map
 */
public record Accesso(List<double[]> arrivo, double corsia, double[] stop, boolean stretto, List<double[]> partenza, double metri, String via) {
	/** The narrowest street it goes into, in decimetres; how many blocks past who waits it stops. */
	static final int STRETTA = 34;
	private static final double OLTRE = 4.5;
	/** From how near to how far a street is looked for: one is carried farther out of an alley than out of a door. */
	private static final double[] RAGGI = {12, 26, 48, 90, 150};

	/** @param from where it comes from; {@code to} where it goes next, {x, z}, or null for nowhere */
	public static Accesso cerca(CityRepository.Loaded data, double x, double z, double[] from, double[] to, long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		for (double within : RAGGI) {
			StreetHit hit = strada(data, x, z, within);
			Accesso found = hit == null ? null : presso(data, hit, x, z, from, to, rng);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static Accesso presso(CityRepository.Loaded data, StreetHit hit, double x, double z, double[] from, double[] to, SplittableRandom rng) {
		Road road = hit.road();
		double[] park = RoadWalk.park(road, (int) Math.floor(x), (int) Math.floor(z));
		if (park == null) {
			return null;
		}
		double wide = road.widthDm() / 20.0, off = Math.max(0, Math.max(2.2, wide) - 1.4), ax = park[0] + park[4] * off, az = park[1] - park[3] * off;
		List<double[]> way = Posto.strada(data, ax, az, new int[] {(int) from[0], (int) from[1]}, rng);
		if (way.size() < 2) {
			return null;
		}
		way = new ArrayList<>(way);
		double[] a = way.get(way.size() - 2), b = way.getLast();
		double n = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), hx = (b[0] - a[0]) / n, hz = (b[1] - a[1]) / n;
		double[] past = RoadWalk.along(road, b[0], b[1], hx, hz, OLTRE);
		if (Math.hypot(past[0] - b[0], past[1] - b[1]) > OLTRE - 1.5 && RouteFinder.drivable(road)) {
			way.add(new double[] {past[0], past[1]});
			hx = (past[0] - b[0]) / Math.hypot(past[0] - b[0], past[1] - b[1]);
			hz = (past[1] - b[1]) / Math.hypot(past[0] - b[0], past[1] - b[1]);
		}
		double[] end = way.getLast();
		double lane = Math.clamp(wide - 1.35, 0.2, 1.9);
		List<double[]> on = List.of();
		double metres = 0;
		if (to != null) {
			metres = Math.hypot(to[0] - x, to[1] - z) * 1.35;
			if (data.data().inRegion((int) to[0], (int) to[1])) {
				List<double[]> next = RouteFinder.drive(data.data(), data.index(), (int) Math.floor(end[0]), (int) Math.floor(end[1]), (int) to[0], (int) to[1]);
				if (next.size() >= 2) {
					on = List.copyOf(next);
					metres = RouteFinder.length(next);
				}
			}
		}
		return new Accesso(List.copyOf(way), lane, new double[] {end[0] - hz * lane, end[1] + hx * lane, Math.toDegrees(Math.atan2(-hx, hz))}, road.widthDm() < 62, on, metres, hit.name());
	}

	/** The nearest street an ambulance fits in; null when none is so near. */
	static StreetHit strada(CityRepository.Loaded data, double x, double z, double within) {
		StreetHit best = null;
		int r = (int) Math.ceil(within);
		for (int k : data.index().roads((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
			Road road = data.data().roads().get(k);
			if (!RouteFinder.drivable(road) || road.widthDm() < STRETTA) {
				continue;
			}
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, dx = l.x(s) / 10.0 - ax, dz = l.z(s) / 10.0 - az, len = dx * dx + dz * dz;
				double t = len == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len, 0, 1), qx = ax + t * dx, qz = az + t * dz, d = Math.hypot(qx - x, qz - z);
				if (d <= within && (best == null || d < best.distance())) {
					String name = data.data().string(road.name());
					best = new StreetHit(name == null ? "" : name, d, (int) Math.floor(qx), (int) Math.floor(qz), road);
				}
			}
		}
		return best;
	}

	/** The last blocks of the way in, for who comes back into sight near the end of it. */
	public List<double[]> ultimi(double blocks) {
		List<double[]> out = new ArrayList<>();
		double left = blocks;
		out.add(arrivo.getLast());
		for (int k = arrivo.size() - 2; k >= 0 && left > 0; k--) {
			double[] a = arrivo.get(k), b = arrivo.get(k + 1);
			double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
			out.addFirst(d > left ? new double[] {b[0] + (a[0] - b[0]) * left / d, b[1] + (a[1] - b[1]) * left / d} : a);
			left -= d;
		}
		return out;
	}
}
