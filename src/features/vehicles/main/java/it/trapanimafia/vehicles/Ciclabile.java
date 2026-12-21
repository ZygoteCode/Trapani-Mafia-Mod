package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Lungomare;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.signals.Righe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The cycle and footpath of the Lungomare Dante Alighieri (phase 19 [UL-25]): its pieces along the walls of the seafront, inside the parapet on the
 * pavement of red tiles, in order from the old town to the north-east, and the four stations of the bike sharing on it, with the way to the street at each.
 * Read from the city data, no registry: the tests read it on the real seafront.
 */
public final class Ciclabile {
	static final String STREET = "Lungomare Dante Alighieri";
	static final int CYCLISTS = 2;

	/** How many more cyclists there are with the cycle lane of the avenue, at the hours there are any. */
	static final int LANE_CYCLISTS = 2;

	private static Object pathOf;
	private static boolean lanes;
	/** How many of the pieces are along the sea; the others, after them, are the lanes of the avenue, ridden one way only. */
	private static int sea;
	private static List<List<double[]>> pieces = List.of();
	/** The stations: {x, z, dx, dz, sx, sz}: the point, the heading of the path there, the way to the street. */
	private static List<double[]> stations = List.of();

	private Ciclabile() {
	}

	static synchronized void forget() {
		pathOf = null;
	}

	/** The pieces of the path along the walls of the Lungomare Dante Alighieri, in order along the coast, and the stations on them. */
	public static synchronized void paths(CityRepository.Loaded city) {
		if (pathOf == city.data() && lanes == Righe.cycle) {
			return;
		}
		pathOf = city.data();
		lanes = Righe.cycle;
		List<List<double[]>> out = new ArrayList<>();
		Map<List<double[]>, Integer> sides = new HashMap<>();
		for (Lungomare.Wall w : Lungomare.of(city.data()).walls()) {
			Road r = city.data().roads().get(w.road());
			if (!STREET.equals(city.data().string(r.name()))) {
				continue;
			}
			Polyline2 l = w.line();
			double[] xs = new double[l.size()], zs = new double[l.size()];
			for (int i = 0; i < l.size(); i++) {
				xs[i] = l.x(i) / 10.0;
				zs[i] = l.z(i) / 10.0;
			}
			List<double[]> p = BiciNoleggio.path(xs, zs, w.side());
			if (p.size() >= 2 && BiciNoleggio.length(p) >= 30) {
				out.add(p);
				sides.put(p, w.side());
			}
		}
		// from the old town towards the north-east, as the seafront goes
		out.sort(Comparator.comparingDouble(p -> p.getFirst()[0] * 0.76 - p.getFirst()[1] * 0.65));
		sea = out.size();
		pieces = List.copyOf(out);
		double total = 0;
		for (List<double[]> p : pieces) {
			total += BiciNoleggio.length(p);
		}
		List<double[]> at = new ArrayList<>();
		for (double f : BiciNoleggio.STATIONS) {
			double left = total * f;
			for (List<double[]> p : pieces) {
				double l = BiciNoleggio.length(p);
				if (left <= l) {
					double[] a = BiciNoleggio.at(p, left);
					int side = sides.get(p);
					// the left normal of the path is (-dz, dx), the sea is on side times it: the street on the other side
					at.add(new double[] {a[0], a[1], a[2], a[3], side * a[3], -side * a[2]});
					break;
				}
				left -= l;
			}
		}
		stations = List.copyOf(at);
		if (lanes) {
			out.addAll(avenue(city.data()));
			pieces = List.copyOf(out);
		}
	}

	/** The cycle lanes of the avenue (phase 19 [UL-46]), a piece for each stretch of a carriageway, the way its cars go. Pure. */
	static List<List<double[]>> avenue(CityData data) {
		List<List<double[]>> out = new ArrayList<>();
		for (int r = 0; r < data.roads().size(); r++) {
			if (!Righe.cycleLane(data, r)) {
				continue;
			}
			Polyline2 l = data.roads().get(r).line();
			double across = Righe.cyclePath(data, r);
			List<double[]> p = new ArrayList<>();
			for (int i = 0; i < l.size(); i++) {
				int a = Math.max(0, i - 1), b = Math.min(l.size() - 1, i + 1);
				double dx = l.x(b) - l.x(a), dz = l.z(b) - l.z(a), len = Math.hypot(dx, dz);
				if (len > 1e-6) {
					p.add(new double[] {l.x(i) / 10.0 - dz / len * across, l.z(i) / 10.0 + dx / len * across});
				}
			}
			if (p.size() >= 2 && BiciNoleggio.length(p) >= 30) {
				out.add(p);
			}
		}
		return out;
	}

	/** Whether a piece is a lane of the avenue: one rides it one way, and stops at the lights. */
	static boolean lane(int piece) {
		return piece >= sea;
	}

	/** The stations: {x, z, dx, dz, sx, sz}. */
	static List<double[]> stations() {
		return stations;
	}

	/** The pieces of the path. */
	static List<List<double[]>> pieces() {
		return pieces;
	}

	/** The stations as points, for the returns. */
	static List<double[]> points() {
		List<double[]> out = new ArrayList<>();
		for (double[] s : stations) {
			out.add(new double[] {s[0], s[1]});
		}
		return out;
	}

	/** How many cyclists ride the path at an hour: most early in the morning and late in the afternoon. Pure. */
	static int wanted(double hour) {
		return hour >= 6 && hour < 9 || hour >= 17 && hour < 20 ? CYCLISTS : hour >= 9 && hour < 17 ? 1 : 0;
	}

	/** The same with the cycle lane of the avenue painted or not: with it there are more. Pure. */
	static int wanted(double hour, boolean lane) {
		int n = wanted(hour);
		return n == 0 || !lane ? n : n + LANE_CYCLISTS;
	}

}
