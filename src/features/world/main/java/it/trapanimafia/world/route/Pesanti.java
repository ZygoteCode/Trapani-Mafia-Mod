package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The way of the heavy vehicles through the town (phase 19 [UL-27]): between the port, the industrial zone and the end of the motorway, by the large streets,
 * never by the old town but for the streets along the port, never by the seafront of the bathers. The signs say it to those who drive: at every turn an
 * arrow with a lorry, and now and then one on the straight. Which streets is a choice of the game over the real map, not an ordinance of the Comune. Pure.
 */
public final class Pesanti {
	/** The streets along the port, that the lorries take though they are in the old town. */
	static final Set<String> PORT = Set.of("Via Ammiraglio Staiti", "Viale Regina Elena");
	static final Set<String> SEAFRONT = Set.of("Lungomare Dante Alighieri");
	/** The gate of the quay of the ferries and the end of the motorway, in blocks. */
	public static final int[] QUAY = {-540, 376}, MOTORWAY = {4812, 1175};

	/** Which way a sign points; or that no lorry goes in there. */
	public enum Verso {
		SINISTRA, DESTRA, DRITTO, DIVIETO
	}

	/** A sign of the way: where on the carriageway one reads it, which way one goes there, which way it points. */
	public record Cartello(double x, double z, double dx, double dz, Verso verso) {
	}

	private Pesanti() {
	}

	/** Whether the heavy vehicles may take a street. */
	public static boolean allowed(CityData data, Road r) {
		String name = r.name() < 0 ? "" : data.string(r.name());
		if (r.kind() == RoadKind.LIVING_STREET || r.kind() == RoadKind.PEDESTRIAN || SEAFRONT.contains(name)) {
			return false;
		}
		return !r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE) || PORT.contains(name);
	}

	/** How much worse a street is for a lorry than for a car: the small ones only when there is no other way. */
	static double worse(Road r) {
		return (r.kind() == RoadKind.RESIDENTIAL ? 2.4 : r.kind() == RoadKind.SERVICE ? 2 : r.kind() == RoadKind.UNCLASSIFIED ? 1.15 : 1) * (r.widthDm() < 58 ? 1.8 : 1);
	}

	/** The way between two places, as points for who drives; empty when there is none. */
	public static List<double[]> route(CityData data, CityIndex index, int[] from, int[] to) {
		StreetGraph.Path p = StreetGraph.heavy(data, index).walk(from[0], from[1], to[0], to[1]);
		List<double[]> out = new ArrayList<>();
		for (int i = 0; p != null && i < p.size(); i++) {
			double x = p.x()[i], z = p.z()[i];
			if (out.isEmpty() || Math.hypot(out.getLast()[0] - x, out.getLast()[1] - z) > 0.5) {
				out.add(new double[] {x, z});
			}
		}
		return out;
	}

	/** The point at a distance along a way, with the heading there: {x, z, dx, dz}. */
	public static double[] at(List<double[]> way, double s) {
		double left = Math.max(0, s);
		for (int i = 1; i < way.size(); i++) {
			double[] a = way.get(i - 1), b = way.get(i);
			double seg = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (left <= seg || i == way.size() - 1) {
				double t = seg < 1e-9 ? 0 : Math.min(1, left / seg);
				return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, (b[0] - a[0]) / Math.max(seg, 1e-9), (b[1] - a[1]) / Math.max(seg, 1e-9)};
			}
			left -= seg;
		}
		return new double[] {way.getFirst()[0], way.getFirst()[1], 0, 1};
	}

	/** How far along a way the point nearest to a place is, and how far from it: {s, distance}. */
	public static double[] nearest(List<double[]> way, double x, double z) {
		double best = Double.MAX_VALUE, at = 0, gone = 0;
		for (int i = 1; i < way.size(); i++) {
			double[] a = way.get(i - 1), b = way.get(i);
			double ux = b[0] - a[0], uz = b[1] - a[1], len2 = ux * ux + uz * uz, seg = Math.sqrt(len2);
			double t = len2 < 1e-9 ? 0 : Math.clamp(((x - a[0]) * ux + (z - a[1]) * uz) / len2, 0.0, 1.0), d = Math.hypot(a[0] + ux * t - x, a[1] + uz * t - z);
			if (d < best) {
				best = d;
				at = gone + seg * t;
			}
			gone += seg;
		}
		return new double[] {at, best};
	}

	/** The signs at the mouth of the streets a way passes by and the lorries may not take: nine metres in, for who would turn there; never two close together. */
	public static List<Cartello> closed(CityData data, CityIndex index, List<double[]> way) {
		List<Cartello> out = new ArrayList<>();
		for (double[] p : way) {
			for (int r : index.roads((int) p[0] - 3, (int) p[1] - 3, (int) p[0] + 3, (int) p[1] + 3)) {
				Road road = data.roads().get(r);
				if (!RouteFinder.drivable(road) || road.kind() == RoadKind.SERVICE || allowed(data, road) || road.line().size() < 2) {
					continue;
				}
				Polyline2 l = road.line();
				boolean oneWay = road.hasFlag(CityEnums.FLAG_ONEWAY);
				for (int v = 0; v < l.size(); v++) {
					if (Math.hypot(l.x(v) / 10.0 - p[0], l.z(v) / 10.0 - p[1]) > 2) {
						continue;
					}
					for (int d = 1; d >= (oneWay ? 1 : -1); d -= 2) {
						if (v + d < 0 || v + d >= l.size()) {
							continue;
						}
						double ux = (l.x(v + d) - l.x(v)) / 10.0, uz = (l.z(v + d) - l.z(v)) / 10.0, len = Math.hypot(ux, uz);
						double x = p[0] + ux / Math.max(len, 1e-6) * 9, z = p[1] + uz / Math.max(len, 1e-6) * 9;
						if (len >= 12 && nearest(way, x, z)[1] > 6 && out.stream().noneMatch(c -> Math.hypot(c.x - x, c.z - z) < 90)) {
							out.add(new Cartello(x, z, ux / len, uz / len, Verso.DIVIETO));
						}
					}
				}
			}
		}
		return out;
	}

	/** The signs along a way: sixteen metres before each turn, and on the straight every so often. */
	public static List<Cartello> signs(List<double[]> way) {
		List<Cartello> out = new ArrayList<>();
		double total = RouteFinder.length(way), last = -200;
		for (double s = 24; s < total - 60; s += 4) {
			double[] here = at(way, s), after = at(way, s + 34);
			double cross = here[2] * after[3] - here[3] * after[2], dot = here[2] * after[2] + here[3] * after[3], turn = Math.toDegrees(Math.atan2(cross, dot));
			boolean corner = Math.abs(turn) > 42;
			if (corner && s - last > 60 || !corner && s - last > 420) {
				// east is +x and south +z: a turn to the right has a positive cross
				out.add(new Cartello(here[0], here[1], here[2], here[3], !corner ? Verso.DRITTO : turn > 0 ? Verso.DESTRA : Verso.SINISTRA));
				last = s;
			}
		}
		return out;
	}
}
