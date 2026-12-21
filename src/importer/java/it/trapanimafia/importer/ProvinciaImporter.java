package it.trapanimafia.importer;

import it.trapanimafia.importer.pbf.PbfReader;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The map of the whole province (phase 20 [PV-1, PV-7, PV-39]) from the OpenStreetMap extract: the borders of the twenty-five comuni, the roads between the towns as
 * a network, the railway and its stations, the land beyond the border, the inhabited places. Everything in blocks of the city (one metre, x east and z south of the origin of
 * Trapani), made simpler to a few tens of metres: a map to read and to work out ways and times on, not a city to build. Three passes over the file.
 * {@code ./gradlew importProvincia}.
 */
public final class ProvinciaImporter {
	/** What the borders, the coast and the roads may move by when they are made simpler, in metres. */
	private static final double BORDER = 45, BEYOND = 220, ROAD = 22;
	/** How far east and south the land beyond the border is of use. */
	private static final double EAST = 66_000, SOUTH = 72_000;
	private static final double MIN_LAT = 36.6, MAX_LAT = 38.35, MIN_LON = 11.8, MAX_LON = 13.35;
	private static final Set<String> ROADS = Set.of("motorway", "trunk", "primary", "secondary", "tertiary", "motorway_link", "trunk_link", "primary_link");
	private static final Set<String> PLACES = Set.of("city", "town", "village", "hamlet");

	private record Way(long id, long[] refs, Map<String, String> tags) {
	}

	private record Comune(String istat, String name, List<double[][]> rings, double[] centre) {
	}

	private final Map<String, Map<String, String>> comuni = new TreeMap<>();
	/** The comuni of Palermo and Agrigento: the land beyond the border, for the map only. */
	private final Map<String, Map<String, String>> vicini = new TreeMap<>();
	private final Map<String, Long> centres = new HashMap<>();
	private final Set<Long> borderWays = new HashSet<>();
	private final Map<Long, Way> ways = new LinkedHashMap<>();
	private final Map<Long, double[]> nodes = new HashMap<>();
	private final List<Object[]> places = new ArrayList<>(), stations = new ArrayList<>();
	private final Map<String, List<Long>> members = new HashMap<>();

	public static void main(String[] args) throws Exception {
		new ProvinciaImporter().run(Path.of(args[0]), Path.of(args[1]));
	}

	private static Map<String, String> tags(String[] k, String[] v) {
		Map<String, String> out = new HashMap<>();
		for (int i = 0; i < k.length; i++) {
			out.put(k[i], v[i]);
		}
		return out;
	}

	private void run(Path pbf, Path out) throws IOException {
		PbfReader.read(pbf, new PbfReader.Handler() {
			@Override
			public void onNode(long id, int lat, int lon, String[] k, String[] v) {
			}

			@Override
			public void onWay(long id, long[] refs, String[] k, String[] v) {
			}

			@Override
			public void onRelation(long id, long[] ids, int[] types, String[] roles, String[] k, String[] v) {
				Map<String, String> t = tags(k, v);
				String istat = t.getOrDefault("ref:ISTAT", "");
				boolean near = istat.startsWith("082") || istat.startsWith("084");
				if (!"8".equals(t.get("admin_level")) || !istat.startsWith("081") && !near) {
					return;
				}
				(near ? vicini : comuni).put(istat, t);
				for (int i = 0; i < ids.length; i++) {
					if (types[i] == 1 && !"inner".equals(roles[i])) {
						borderWays.add(ids[i]);
						members.computeIfAbsent(istat, s -> new ArrayList<>()).add(ids[i]);
					} else if (types[i] == 0 && "admin_centre".equals(roles[i])) {
						centres.put(istat, ids[i]);
					}
				}
			}
		});
		System.out.println("comuni: " + comuni.size() + " " + comuni.values().stream().map(t -> t.get("name")).toList());
		Set<Long> needed = new HashSet<>(centres.values());
		PbfReader.read(pbf, new PbfReader.Handler() {
			@Override
			public void onNode(long id, int lat, int lon, String[] k, String[] v) {
			}

			@Override
			public void onWay(long id, long[] refs, String[] k, String[] v) {
				Map<String, String> t = tags(k, v);
				boolean rail = "rail".equals(t.get("railway")) && !t.containsKey("service");
				if (borderWays.contains(id) || ROADS.contains(t.getOrDefault("highway", "")) || rail || "coastline".equals(t.get("natural"))) {
					ways.put(id, new Way(id, refs, t));
				}
			}

			@Override
			public void onRelation(long id, long[] ids, int[] types, String[] roles, String[] k, String[] v) {
			}
		});
		for (Way w : ways.values()) {
			for (long r : w.refs) {
				needed.add(r);
			}
		}
		PbfReader.read(pbf, new PbfReader.Handler() {
			@Override
			public void onNode(long id, int lat, int lon, String[] k, String[] v) {
				double la = lat / 1e7, lo = lon / 1e7;
				if (la < MIN_LAT || la > MAX_LAT || lo < MIN_LON || lo > MAX_LON) {
					return;
				}
				double[] at = TrapaniGrid.toBlock(la, lo);
				if (needed.contains(id)) {
					nodes.put(id, at);
				}
				if (k.length > 0) {
					Map<String, String> t = tags(k, v);
					if (PLACES.contains(t.getOrDefault("place", "")) && t.containsKey("name")) {
						places.add(new Object[] {t.get("name"), t.get("place"), at});
					}
					if (("station".equals(t.get("railway")) || "halt".equals(t.get("railway"))) && t.containsKey("name")) {
						stations.add(new Object[] {t.get("name"), at});
					}
				}
			}

			@Override
			public void onWay(long id, long[] refs, String[] k, String[] v) {
			}

			@Override
			public void onRelation(long id, long[] ids, int[] types, String[] roles, String[] k, String[] v) {
			}
		});
		write(out);
	}

	// ------------------------------------------------------------------ the shapes

	private double[][] points(long[] refs) {
		List<double[]> out = new ArrayList<>();
		for (long r : refs) {
			double[] p = nodes.get(r);
			if (p != null) {
				out.add(p);
			}
		}
		return out.toArray(double[][]::new);
	}

	/** Douglas and Peucker, the ends kept. */
	static double[][] simple(double[][] p, double tolerance) {
		if (p.length < 3) {
			return p;
		}
		boolean[] keep = new boolean[p.length];
		keep[0] = keep[p.length - 1] = true;
		ArrayDeque<int[]> todo = new ArrayDeque<>();
		todo.add(new int[] {0, p.length - 1});
		while (!todo.isEmpty()) {
			int[] s = todo.poll();
			double dx = p[s[1]][0] - p[s[0]][0], dz = p[s[1]][1] - p[s[0]][1], len = Math.hypot(dx, dz), worst = tolerance;
			int at = -1;
			for (int i = s[0] + 1; i < s[1]; i++) {
				double ox = p[i][0] - p[s[0]][0], oz = p[i][1] - p[s[0]][1];
				double d = len < 1e-6 ? Math.hypot(ox, oz) : Math.abs(ox * dz - oz * dx) / len;
				if (d > worst) {
					worst = d;
					at = i;
				}
			}
			if (at >= 0) {
				keep[at] = true;
				todo.add(new int[] {s[0], at});
				todo.add(new int[] {at, s[1]});
			}
		}
		List<double[]> out = new ArrayList<>();
		for (int i = 0; i < p.length; i++) {
			if (keep[i]) {
				out.add(p[i]);
			}
		}
		return out.toArray(double[][]::new);
	}

	private static double area(double[][] r) {
		double a = 0;
		for (int i = 0; i < r.length; i++) {
			double[] p = r[i], q = r[(i + 1) % r.length];
			a += p[0] * q[1] - q[0] * p[1];
		}
		return Math.abs(a) / 2;
	}

	private static boolean inside(double[][] r, double x, double z) {
		boolean in = false;
		for (int i = 0, j = r.length - 1; i < r.length; j = i++) {
			if (r[i][1] > z != r[j][1] > z && x < (r[j][0] - r[i][0]) * (z - r[i][1]) / (r[j][1] - r[i][1]) + r[i][0]) {
				in = !in;
			}
		}
		return in;
	}

	private static String comuneAt(List<Comune> all, double x, double z) {
		for (Comune c : all) {
			for (double[][] r : c.rings) {
				if (inside(r, x, z)) {
					return c.istat;
				}
			}
		}
		return null;
	}

	private static void line(StringBuilder s, double[][] p) {
		s.append('[');
		for (int i = 0; i < p.length; i++) {
			s.append(i == 0 ? "" : ",").append(Math.round(p[i][0])).append(',').append(Math.round(p[i][1]));
		}
		s.append(']');
	}

	private static String quoted(String v) {
		return '"' + v.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
	}

	// ------------------------------------------------------------------ the roads as a network

	/** A road between two junctions. */
	private static final class Tratto {
		long a, b;
		final String kind, ref;
		List<Long> refs;

		Tratto(long a, long b, String kind, String ref, List<Long> refs) {
			this.a = a;
			this.b = b;
			this.kind = kind;
			this.ref = ref;
			this.refs = refs;
		}
	}

	private List<Tratto> network(List<Comune> all) {
		Map<Long, Integer> uses = new HashMap<>();
		List<Way> roads = new ArrayList<>();
		for (Way w : ways.values()) {
			if (!ROADS.contains(w.tags.getOrDefault("highway", "")) || Arrays.stream(w.refs).anyMatch(r -> !nodes.containsKey(r))) {
				continue;
			}
			// a road of the province, or that touches it
			boolean near = false;
			for (int i = 0; i < w.refs.length && !near; i += Math.max(1, w.refs.length / 4)) {
				double[] p = nodes.get(w.refs[i]);
				near = comuneAt(all, p[0], p[1]) != null;
			}
			if (!near) {
				continue;
			}
			roads.add(w);
			for (int i = 0; i < w.refs.length; i++) {
				uses.merge(w.refs[i], i == 0 || i == w.refs.length - 1 ? 1 : 2, Integer::sum);
			}
		}
		List<Tratto> out = new ArrayList<>();
		for (Way w : roads) {
			String kind = w.tags.get("highway").replace("_link", ""), ref = w.tags.getOrDefault("ref", w.tags.getOrDefault("name", ""));
			List<Long> run = new ArrayList<>();
			for (int i = 0; i < w.refs.length; i++) {
				run.add(w.refs[i]);
				if (i > 0 && (i == w.refs.length - 1 || uses.get(w.refs[i]) > 2)) {
					out.add(new Tratto(run.getFirst(), w.refs[i], kind, ref, run));
					run = new ArrayList<>(List.of(w.refs[i]));
				}
			}
		}
		// two pieces of the same road that meet where nobody else comes in are one
		Map<Long, List<Tratto>> at = new HashMap<>();
		for (Tratto t : out) {
			at.computeIfAbsent(t.a, k -> new ArrayList<>()).add(t);
			at.computeIfAbsent(t.b, k -> new ArrayList<>()).add(t);
		}
		Set<Tratto> gone = new HashSet<>();
		for (Map.Entry<Long, List<Tratto>> e : at.entrySet()) {
			List<Tratto> two = e.getValue();
			if (two.size() != 2 || two.get(0) == two.get(1) || !two.get(0).ref.equals(two.get(1).ref) || !two.get(0).kind.equals(two.get(1).kind)) {
				continue;
			}
			Tratto x = two.get(0), y = two.get(1);
			long n = e.getKey();
			List<Long> left = new ArrayList<>(x.refs), right = new ArrayList<>(y.refs);
			if (x.b != n) {
				Collections.reverse(left);
			}
			if (y.a != n) {
				Collections.reverse(right);
			}
			long far = right.getLast();
			if (left.getFirst() == far) {
				continue; // a ring
			}
			left.addAll(right.subList(1, right.size()));
			x.a = left.getFirst();
			x.b = far;
			x.refs = left;
			gone.add(y);
			List<Tratto> there = at.get(far);
			there.remove(y);
			there.add(x);
			List<Tratto> here = at.get(x.a);
			if (!here.contains(x)) {
				here.add(x);
			}
			two.clear();
		}
		out.removeAll(gone);
		return out;
	}

	/** The outer rings of a comune, made simpler, the largest first. */
	private List<double[][]> shapes(String istat, double tolerance, int[] unclosed) {
		List<long[]> pieces = new ArrayList<>();
		for (long id : members.getOrDefault(istat, List.of())) {
			Way w = ways.get(id);
			if (w != null) {
				pieces.add(w.refs);
			}
		}
		RingAssembler.Result rings = RingAssembler.assemble(pieces);
		unclosed[0] = rings.unclosedChains();
		List<double[][]> out = new ArrayList<>();
		for (long[] ring : rings.rings()) {
			double[][] p = points(ring);
			if (p.length > 3 && area(p) > 60_000) {
				out.add(simple(p, tolerance));
			}
		}
		out.sort((a, b) -> Double.compare(area(b), area(a)));
		return out;
	}

	private void write(Path out) throws IOException {
		List<Comune> all = new ArrayList<>();
		for (Map.Entry<String, Map<String, String>> e : comuni.entrySet()) {
			int[] unclosed = new int[1];
			List<double[][]> shapes = shapes(e.getKey(), BORDER, unclosed);
			Long c = centres.get(e.getKey());
			double[] centre = c == null ? null : nodes.get(c);
			all.add(new Comune(e.getKey(), e.getValue().get("name"), shapes, centre));
			System.out.printf("%s %s: %d anelli, %.1f km2, %d punti, centro %s, non chiusi %d%n", e.getKey(), e.getValue().get("name"), shapes.size(), shapes.stream().mapToDouble(ProvinciaImporter::area).sum() / 1e6,
					shapes.stream().mapToInt(s -> s.length).sum(), centre == null ? "-" : Math.round(centre[0]) + "," + Math.round(centre[1]), unclosed[0]);
		}
		StringBuilder s = new StringBuilder("{\"_\":\"La provincia di Trapani da OpenStreetMap (© OpenStreetMap contributors, ODbL 1.0), semplificata; metri a est e a sud dell'origine della citta'. ./gradlew importProvincia\",\n\"comuni\":[");
		for (int i = 0; i < all.size(); i++) {
			Comune c = all.get(i);
			s.append(i == 0 ? "\n" : ",\n").append("{\"istat\":\"").append(c.istat).append("\",\"nome\":").append(quoted(c.name));
			if (c.centre != null) {
				s.append(",\"centro\":[").append(Math.round(c.centre[0])).append(',').append(Math.round(c.centre[1])).append(']');
			}
			s.append(",\"anelli\":[");
			for (int k = 0; k < c.rings.size(); k++) {
				s.append(k == 0 ? "" : ",");
				line(s, c.rings.get(k));
			}
			s.append("]}");
		}
		s.append("],\n\"vicini\":[");
		int beyond = 0;
		for (String istat : vicini.keySet()) {
			for (double[][] r : shapes(istat, BEYOND, new int[1])) {
				if (Arrays.stream(r).anyMatch(p -> p[0] < EAST && p[1] < SOUTH)) {
					s.append(beyond++ == 0 ? "\n" : ",\n");
					line(s, r);
				}
			}
		}
		System.out.println("oltre il confine: " + beyond + " anelli");
		s.append("],\n\"localita\":[");
		int n = 0;
		for (Object[] p : places) {
			double[] at = (double[]) p[2];
			String where = comuneAt(all, at[0], at[1]);
			if (where != null) {
				s.append(n++ == 0 ? "\n" : ",\n").append("[").append(quoted((String) p[0])).append(",\"").append(p[1]).append("\",").append(Math.round(at[0])).append(',').append(Math.round(at[1])).append(",\"").append(where).append("\"]");
			}
		}
		System.out.println("localita': " + n);
		List<Tratto> net = network(all);
		Map<Long, Integer> index = new LinkedHashMap<>();
		for (Tratto t : net) {
			index.putIfAbsent(t.a, index.size());
			index.putIfAbsent(t.b, index.size());
		}
		s.append("],\n\"nodi\":[");
		n = 0;
		for (long id : index.keySet()) {
			double[] p = nodes.get(id);
			s.append(n++ == 0 ? "" : ",").append(Math.round(p[0])).append(',').append(Math.round(p[1]));
		}
		s.append("],\n\"strade\":[");
		n = 0;
		double km = 0;
		Map<String, Double> kinds = new TreeMap<>();
		for (Tratto t : net) {
			double[][] p = points(t.refs.stream().mapToLong(Long::longValue).toArray());
			double len = 0;
			for (int i = 1; i < p.length; i++) {
				len += Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
			}
			km += len / 1000;
			kinds.merge(t.kind, len / 1000, Double::sum);
			double[][] q = simple(p, ROAD);
			s.append(n++ == 0 ? "\n" : ",\n").append("[").append(index.get(t.a)).append(',').append(index.get(t.b)).append(",\"").append(t.kind).append("\",").append(quoted(t.ref)).append(',').append(Math.round(len)).append(',');
			line(s, q.length > 2 ? Arrays.copyOfRange(q, 1, q.length - 1) : new double[0][]);
			s.append(']');
		}
		System.out.printf("strade: %d tratti, %d nodi, %.0f km %s%n", n, index.size(), km, kinds);
		s.append("],\n\"ferrovia\":[");
		n = 0;
		for (Way w : ways.values()) {
			if ("rail".equals(w.tags.get("railway"))) {
				double[][] p = simple(points(w.refs), ROAD);
				if (p.length > 1 && (comuneAt(all, p[0][0], p[0][1]) != null || comuneAt(all, p[p.length - 1][0], p[p.length - 1][1]) != null)) {
					s.append(n++ == 0 ? "\n" : ",\n");
					line(s, p);
				}
			}
		}
		s.append("],\n\"stazioni\":[");
		n = 0;
		for (Object[] p : stations) {
			double[] at = (double[]) p[1];
			String where = comuneAt(all, at[0], at[1]);
			if (where != null) {
				s.append(n++ == 0 ? "\n" : ",\n").append("[").append(quoted((String) p[0])).append(',').append(Math.round(at[0])).append(',').append(Math.round(at[1])).append(",\"").append(where).append("\"]");
			}
		}
		System.out.println("stazioni: " + n);
		s.append("]}\n");
		Files.createDirectories(out.getParent());
		Files.writeString(out, s.toString(), StandardCharsets.UTF_8);
		System.out.println(out + " " + s.length() / 1024 + " kB");
	}
}
