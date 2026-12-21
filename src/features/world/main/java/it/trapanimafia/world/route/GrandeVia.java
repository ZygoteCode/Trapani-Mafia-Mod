package it.trapanimafia.world.route;

import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.route.Directions.Kind;
import it.trapanimafia.world.route.Directions.Step;
import it.trapanimafia.world.route.Directions.Turn;
import it.trapanimafia.world.route.Directions.Way;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The way from a town to another (phase 20 [PV-38]): from where one is along the streets to the network of the roads of the province ({@link Mappa}), along that by the
 * quickest way, round the roads that are closed today, and along the streets again to the place. One says what to do where the road changes its name or turns, not at every
 * crossing it goes by. It may read the squares of the two ends: not on the thread of the screen.
 */
public final class GrandeVia {
	/** Farther apart than this two places want the big roads, also inside the same data. */
	public static final double FAR = 6_500;
	/** A road that lasts less than this is part of the crossing; how sharp a bend of the same road is worth telling, in degrees. */
	private static final double CRUMB = 250, BEND = 62;

	/** The roads of the network that are closed today: the province that lives knows. */
	public static volatile Supplier<Set<Integer>> closed = Set::of;

	/** The points and the things to do. */
	public record Lunga(StreetGraph.Path path, List<Step> steps) {
	}

	private GrandeVia() {
	}

	/** A part of the way: its points, what to do along it, in metres from its beginning. */
	private record Pezzo(List<double[]> points, List<Step> steps) {
	}

	/** The way between two places far apart, or null where no road goes (the islands). */
	public static Lunga of(double fx, double fz, double tx, double tz, boolean car) {
		Mappa map = Mappa.get();
		Mappa.Via via = map.via(fx, fz, tx, tz, closed.get());
		if (via == null || via.strade().isEmpty()) {
			return null;
		}
		List<double[]> line = new ArrayList<>();
		List<String> names = new ArrayList<>(); // of the leg that leaves each point
		int at = map.nearest(fx, fz);
		for (int s : via.strade()) {
			Mappa.Strada r = map.strade.get(s);
			boolean ahead = r.a() == at;
			int from = ahead ? r.a() : r.b(), to = ahead ? r.b() : r.a();
			add(line, names, map.nodi[2 * from], map.nodi[2 * from + 1], r.nome());
			int n = r.punti().length / 2;
			for (int i = 0; i < n; i++) {
				int k = ahead ? i : n - 1 - i;
				add(line, names, r.punti()[2 * k], r.punti()[2 * k + 1], r.nome());
			}
			at = to;
			add(line, names, map.nodi[2 * to], map.nodi[2 * to + 1], r.nome());
		}
		Pezzo first = streets(fx, fz, line.getFirst()[0], line.getFirst()[1], car), last = streets(line.getLast()[0], line.getLast()[1], tx, tz, car);
		return join(first, along(line, names), last);
	}

	private static void add(List<double[]> line, List<String> names, double x, double z, String name) {
		if (!line.isEmpty() && Math.hypot(line.getLast()[0] - x, line.getLast()[1] - z) < 0.5) {
			names.set(names.size() - 1, name); // the junction belongs to the road that leaves it
			return;
		}
		line.add(new double[] {x, z});
		names.add(name);
	}

	/** Along the streets of a town, to the network or from it; straight across where there are none. */
	private static Pezzo streets(double fx, double fz, double tx, double tz, boolean car) {
		CityRepository.Loaded city = CityRepository.over((int) Math.min(fx, tx), (int) Math.min(fz, tz), (int) Math.max(fx, tx), (int) Math.max(fz, tz));
		StreetGraph.Path p = city == null || Math.hypot(tx - fx, tz - fz) < 4 ? null : (car ? StreetGraph.driving(city.data(), city.index()) : StreetGraph.of(city.data(), city.index())).walk(fx, fz, tx, tz);
		List<double[]> points = new ArrayList<>();
		if (p == null || p.size() < 2) {
			points.add(new double[] {fx, fz});
			points.add(new double[] {tx, tz});
			double d = Math.hypot(tx - fx, tz - fz);
			return new Pezzo(points, List.of(new Step(Turn.START, new Way(null, Kind.OPEN), 0, d, 0, fx, fz, false), new Step(Turn.ARRIVE, new Way(null, Kind.OPEN), d, 0, 1, tx, tz, false)));
		}
		for (int i = 0; i < p.size(); i++) {
			points.add(new double[] {p.x()[i], p.z()[i]});
		}
		return new Pezzo(points, Directions.of(p, city.data(), CityTerrain::streetY));
	}

	/** What to do along the big roads: where the name changes, where the same road turns sharply. */
	private static Pezzo along(List<double[]> line, List<String> names) {
		double[] s = new double[line.size()];
		for (int i = 1; i < s.length; i++) {
			s[i] = s[i - 1] + Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[1] - line.get(i - 1)[1]);
		}
		List<Step> out = new ArrayList<>();
		String now = null;
		for (int i = 0; i + 1 < line.size(); i++) {
			String name = names.get(i);
			if (i > 0 && name.equals(now)) {
				if (Math.abs(turn(line, s, i)) > BEND && s[i] - out.getLast().at() > 120) {
					out.add(step(turnOf(turn(line, s, i)), name, s[i], i, line));
				}
				continue;
			}
			// how long it goes on with this name
			int j = i;
			while (j + 1 < line.size() && names.get(j).equals(name)) {
				j++;
			}
			if (i > 0 && s[j] - s[i] < CRUMB && j + 1 < line.size()) {
				continue; // a few metres between two roads
			}
			out.add(step(i == 0 ? Turn.STRAIGHT : turnOf(turn(line, s, i)), name, s[i], i, line));
			now = name;
		}
		return new Pezzo(line, out);
	}

	private static Step step(Turn turn, String name, double at, int point, List<double[]> line) {
		return new Step(turn, new Way(name == null || name.isBlank() ? null : name, Kind.STREET), at, 0, point, line.get(point)[0], line.get(point)[1], false);
	}

	/** How much the road turns at a point, looking forty blocks each way: to the right it is more than nothing. */
	private static double turn(List<double[]> line, double[] s, int i) {
		double[] a = point(line, s, s[i] - 40), b = line.get(i), c = point(line, s, s[i] + 40);
		double turn = Math.toDegrees(Math.atan2(c[1] - b[1], c[0] - b[0]) - Math.atan2(b[1] - a[1], b[0] - a[0]));
		return ((turn % 360) + 540) % 360 - 180;
	}

	private static double[] point(List<double[]> line, double[] s, double at) {
		int i = 1;
		while (i < s.length - 1 && s[i] < at) {
			i++;
		}
		double d = s[i] - s[i - 1], t = d < 1e-6 ? 0 : Math.clamp((at - s[i - 1]) / d, 0, 1);
		return new double[] {line.get(i - 1)[0] + (line.get(i)[0] - line.get(i - 1)[0]) * t, line.get(i - 1)[1] + (line.get(i)[1] - line.get(i - 1)[1]) * t};
	}

	private static Turn turnOf(double turn) {
		double size = Math.abs(turn);
		boolean right = turn > 0;
		return size < 25 ? Turn.STRAIGHT : size < 52 ? right ? Turn.SLIGHT_RIGHT : Turn.SLIGHT_LEFT : size < 130 ? right ? Turn.RIGHT : Turn.LEFT : right ? Turn.SHARP_RIGHT : Turn.SHARP_LEFT;
	}

	private static Lunga join(Pezzo... parts) {
		List<double[]> points = new ArrayList<>();
		List<Step> steps = new ArrayList<>();
		double gone = 0;
		for (int k = 0; k < parts.length; k++) {
			Pezzo p = parts[k];
			int first = points.size();
			for (Step s : p.steps) {
				// one arrives only once, and sets off only once
				if (s.turn().arrival() && k < parts.length - 1 || s.turn() == Turn.START && k > 0 && !steps.isEmpty() && java.util.Objects.equals(steps.getLast().way().name(), s.way().name())) {
					continue;
				}
				steps.add(new Step(s.turn() == Turn.START && k > 0 ? Turn.STRAIGHT : s.turn(), s.way(), gone + s.at(), 0, first + s.point(), s.x(), s.z(), s.ring()));
			}
			for (int i = 0; i < p.points.size(); i++) {
				if (i > 0) {
					gone += Math.hypot(p.points.get(i)[0] - p.points.get(i - 1)[0], p.points.get(i)[1] - p.points.get(i - 1)[1]);
				}
				points.add(p.points.get(i));
			}
			if (k + 1 < parts.length) { // from the end of a part to the beginning of the next
				double[] a = points.getLast(), b = parts[k + 1].points.getFirst();
				gone += Math.hypot(b[0] - a[0], b[1] - a[1]);
			}
		}
		for (int k = 0; k < steps.size(); k++) {
			Step a = steps.get(k);
			steps.set(k, new Step(a.turn(), a.way(), a.at(), (k + 1 < steps.size() ? steps.get(k + 1).at() : gone) - a.at(), a.point(), a.x(), a.z(), a.ring()));
		}
		int n = points.size();
		double[] x = new double[n], z = new double[n];
		int[] way = new int[Math.max(0, n - 1)];
		java.util.Arrays.fill(way, StreetGraph.OFF);
		for (int i = 0; i < n; i++) {
			x[i] = points.get(i)[0];
			z[i] = points.get(i)[1];
		}
		return new Lunga(new StreetGraph.Path(x, z, way, new boolean[n], gone), List.copyOf(steps));
	}
}
