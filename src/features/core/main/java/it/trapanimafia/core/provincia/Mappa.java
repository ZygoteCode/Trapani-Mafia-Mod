package it.trapanimafia.core.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * The map of the province from OpenStreetMap, made simpler (phase 20 [PV-1, PV-7, PV-39]; {@code ./gradlew importProvincia}): the borders of the comuni, the roads
 * between the towns as a network one can look for a way on, the railway and its stations, the inhabited places. In blocks of the city: metres east and
 * south of the origin of Trapani. Pure.
 */
public final class Mappa {
	/**
	 * How fast one goes on the whole, in km an hour, lights, bends and queues of the towns included: fitted to the times a real router (OSRM on OpenStreetMap,
	 * without traffic) gives from Trapani to twelve towns, that are in the studies. The mean gap is about a tenth.
	 */
	private static final Map<String, Double> SPEED = Map.of("motorway", 90.0, "trunk", 75.0, "primary", 48.0, "secondary", 45.0, "tertiary", 42.0);
	/** From how far, in metres, one gets on to the network, and how fast. */
	private static final double REACH = 9_000, SLOW = 28;

	/** The borders of a comune: the largest piece first; the town hall, or the middle of the town. */
	public record Confini(String istat, String nome, int x, int z, List<int[]> anelli) {
	}

	/** An inhabited place: its name, city, town, village or hamlet, and its comune. */
	public record Localita(String nome, String tipo, int x, int z, String istat) {
	}

	/** A road between two junctions: its number or name, its length in metres, the points between the two ends. */
	public record Strada(int a, int b, String tipo, String nome, int metri, int[] punti) {
		public double minutes() {
			return metri / 1000.0 / SPEED.get(tipo) * 60;
		}
	}

	/** A way between two places: the roads in order, the minutes, the metres; what remains to the network at the two ends is in them. */
	public record Via(List<Integer> strade, double minuti, double metri) {
		/** The names of the roads along it, each once, in order, those for more than a kilometre. */
		public List<String> nomi(Mappa m) {
			Map<String, Integer> metres = new LinkedHashMap<>();
			for (int s : strade) {
				Strada r = m.strade.get(s);
				if (!r.nome().isBlank()) {
					metres.merge(r.nome(), r.metri(), Integer::sum);
				}
			}
			metres.values().removeIf(v -> v < 1_000);
			return List.copyOf(metres.keySet());
		}
	}

	private static volatile Mappa instance;
	public final List<Confini> confini;
	public final List<Localita> localita;
	public final List<Strada> strade;
	public final List<int[]> ferrovia;
	/** The land beyond the border: rings of the comuni of Palermo and Agrigento, rough. */
	public final List<int[]> oltre;
	public final List<Localita> stazioni;
	/** The junctions, x and z one after the other, and the roads at each. */
	public final int[] nodi;
	private final int[][] at;

	public static Mappa get() {
		Mappa m = instance;
		if (m == null) {
			synchronized (Mappa.class) {
				m = instance;
				if (m == null) {
					instance = m = new Mappa(Comuni.json("provincia"));
				}
			}
		}
		return m;
	}

	/** The whole line of a road, from the junction where it begins to the one where it ends: x, z, x, z... */
	public int[] linea(Strada s) {
		int[] out = new int[s.punti().length + 4];
		out[0] = nodi[2 * s.a()];
		out[1] = nodi[2 * s.a() + 1];
		System.arraycopy(s.punti(), 0, out, 2, s.punti().length);
		out[out.length - 2] = nodi[2 * s.b()];
		out[out.length - 1] = nodi[2 * s.b() + 1];
		return out;
	}

	private static int[] ints(JsonArray a) {
		int[] out = new int[a.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = a.get(i).getAsInt();
		}
		return out;
	}

	private Mappa(JsonObject o) {
		List<Confini> borders = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("comuni")) {
			JsonObject c = e.getAsJsonObject();
			List<int[]> rings = new ArrayList<>();
			c.getAsJsonArray("anelli").forEach(r -> rings.add(ints(r.getAsJsonArray())));
			int[] centre = ints(c.getAsJsonArray("centro"));
			borders.add(new Confini(c.get("istat").getAsString(), c.get("nome").getAsString(), centre[0], centre[1], List.copyOf(rings)));
		}
		confini = List.copyOf(borders);
		List<Localita> places = new ArrayList<>(), stops = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("localita")) {
			JsonArray p = e.getAsJsonArray();
			places.add(new Localita(p.get(0).getAsString(), p.get(1).getAsString(), p.get(2).getAsInt(), p.get(3).getAsInt(), p.get(4).getAsString()));
		}
		localita = List.copyOf(places);
		for (JsonElement e : o.getAsJsonArray("stazioni")) {
			JsonArray p = e.getAsJsonArray();
			stops.add(new Localita(p.get(0).getAsString(), "station", p.get(1).getAsInt(), p.get(2).getAsInt(), p.get(3).getAsString()));
		}
		stazioni = List.copyOf(stops);
		nodi = ints(o.getAsJsonArray("nodi"));
		List<Strada> roads = new ArrayList<>();
		int[] degree = new int[nodi.length / 2];
		for (JsonElement e : o.getAsJsonArray("strade")) {
			JsonArray r = e.getAsJsonArray();
			Strada s = new Strada(r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsString(), r.get(3).getAsString(), r.get(4).getAsInt(), ints(r.get(5).getAsJsonArray()));
			roads.add(s);
			degree[s.a()]++;
			degree[s.b()]++;
		}
		strade = List.copyOf(roads);
		at = new int[degree.length][];
		for (int i = 0; i < degree.length; i++) {
			at[i] = new int[degree[i]];
		}
		for (int s = 0; s < roads.size(); s++) {
			at[roads.get(s).a()][--degree[roads.get(s).a()]] = s;
			at[roads.get(s).b()][--degree[roads.get(s).b()]] = s;
		}
		List<int[]> rail = new ArrayList<>();
		o.getAsJsonArray("ferrovia").forEach(r -> rail.add(ints(r.getAsJsonArray())));
		ferrovia = List.copyOf(rail);
		List<int[]> beyond = new ArrayList<>();
		o.getAsJsonArray("vicini").forEach(r -> beyond.add(ints(r.getAsJsonArray())));
		oltre = List.copyOf(beyond);
	}

	/** The borders of a comune by its ISTAT code. */
	public Confini confini(String istat) {
		for (Confini c : confini) {
			if (c.istat().equals(istat)) {
				return c;
			}
		}
		return null;
	}

	private static boolean inside(int[] ring, double x, double z) {
		boolean in = false;
		int n = ring.length / 2;
		for (int i = 0, j = n - 1; i < n; j = i++) {
			double xi = ring[2 * i], zi = ring[2 * i + 1], xj = ring[2 * j], zj = ring[2 * j + 1];
			if (zi > z != zj > z && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
				in = !in;
			}
		}
		return in;
	}

	/** The ISTAT code of the comune at a point, or null. The enclaves are pieces of their own comune: the smallest ring that holds the point says it. */
	public String comuneAt(double x, double z) {
		String best = null;
		double least = Double.MAX_VALUE;
		for (Confini c : confini) {
			for (int[] ring : c.anelli()) {
				if (inside(ring, x, z)) {
					double a = area(ring);
					if (a < least) {
						least = a;
						best = c.istat();
					}
				}
			}
		}
		return best;
	}

	/** The area of a ring, in square metres. */
	public static double area(int[] ring) {
		double a = 0;
		int n = ring.length / 2;
		for (int i = 0, j = n - 1; i < n; j = i++) {
			a += (double) ring[2 * j] * ring[2 * i + 1] - (double) ring[2 * i] * ring[2 * j + 1];
		}
		return Math.abs(a) / 2;
	}

	/** The nearest junction to a point, or -1 beyond the reach of the network (the islands). */
	public int nearest(double x, double z) {
		int best = -1;
		double least = REACH;
		for (int i = 0; i < at.length; i++) {
			double d = at[i].length == 0 ? Double.MAX_VALUE : Math.hypot(nodi[2 * i] - x, nodi[2 * i + 1] - z);
			if (d < least) {
				least = d;
				best = i;
			}
		}
		return best;
	}

	/** The quickest ways from a point to everywhere, without the roads that are closed: worked out once, asked many times. */
	public final class Albero {
		private final int from;
		private final double fx, fz;
		private final double[] time;
		private final int[] by;

		private Albero(double fx, double fz, Set<Integer> closed) {
			this.fx = fx;
			this.fz = fz;
			from = nearest(fx, fz);
			time = new double[at.length];
			by = new int[at.length];
			Arrays.fill(time, Double.MAX_VALUE);
			Arrays.fill(by, -1);
			if (from < 0) {
				return;
			}
			time[from] = 0;
			PriorityQueue<double[]> queue = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
			queue.add(new double[] {0, from});
			while (!queue.isEmpty()) {
				double[] head = queue.poll();
				int u = (int) head[1];
				if (head[0] > time[u]) {
					continue;
				}
				for (int s : at[u]) {
					if (closed.contains(s)) {
						continue;
					}
					Strada r = strade.get(s);
					int v = r.a() == u ? r.b() : r.a();
					double t = head[0] + r.minutes();
					if (t < time[v]) {
						time[v] = t;
						by[v] = s;
						queue.add(new double[] {t, v});
					}
				}
			}
		}

		/** The way to a point, or null where there is none. */
		public Via via(double tx, double tz) {
			int to = nearest(tx, tz);
			if (from < 0 || to < 0 || time[to] == Double.MAX_VALUE) {
				return null;
			}
			List<Integer> way = new ArrayList<>();
			double metres = 0;
			for (int u = to; u != from; ) {
				Strada r = strade.get(by[u]);
				way.add(by[u]);
				metres += r.metri();
				u = r.a() == u ? r.b() : r.a();
			}
			Collections.reverse(way);
			double ends = Math.hypot(nodi[2 * from] - fx, nodi[2 * from + 1] - fz) + Math.hypot(nodi[2 * to] - tx, nodi[2 * to + 1] - tz);
			return new Via(List.copyOf(way), time[to] + ends / 1000 / SLOW * 60, metres + ends);
		}

		public Via via(Comuni.Profilo to) {
			Confini t = confini(to.istat());
			return via(t.x(), t.z());
		}
	}

	/** The quickest ways from a point to everywhere. */
	public Albero albero(double x, double z, Set<Integer> closed) {
		return new Albero(x, z, closed);
	}

	/** The quickest ways from the middle of a comune to everywhere. */
	public Albero albero(Comuni.Profilo from, Set<Integer> closed) {
		Confini f = confini(from.istat());
		return new Albero(f.x(), f.z(), closed);
	}

	/** The quickest way between two points, without the roads that are closed; null where there is none. */
	public Via via(double fx, double fz, double tx, double tz, Set<Integer> closed) {
		return albero(fx, fz, closed).via(tx, tz);
	}

	/** The way between two comuni, from one middle to the other. */
	public Via via(Comuni.Profilo a, Comuni.Profilo b, Set<Integer> closed) {
		return albero(a, closed).via(b);
	}

	private final Map<String, Set<String>> near = new java.util.concurrent.ConcurrentHashMap<>();

	/** Which comuni touch one: those with a border point within a hundred metres of its own. */
	public Set<String> vicini(String istat) {
		return near.computeIfAbsent(istat, this::touching);
	}

	private Set<String> touching(String istat) {
		Set<String> out = new HashSet<>();
		Confini mine = confini(istat);
		for (Confini o : confini) {
			if (o == mine) {
				continue;
			}
			search:
			for (int[] r : mine.anelli()) {
				for (int i = 0; i < r.length; i += 2) {
					for (int[] q : o.anelli()) {
						for (int j = 0; j < q.length; j += 2) {
							if (Math.hypot(r[i] - q[j], r[i + 1] - q[j + 1]) < 100) {
								out.add(o.istat());
								break search;
							}
						}
					}
				}
			}
		}
		return out;
	}
}
