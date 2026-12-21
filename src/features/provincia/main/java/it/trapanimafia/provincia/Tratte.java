package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The provincial, regional and state roads of the province cut into stretches of a few kilometres one can give a name to: «SP21, tra Marausa e Birgi» (phase 20
 * [PV-7]). The bulletin of the roads and the works of the Consorzio speak of these. Pure; the same list every time.
 */
public final class Tratte {
	/** How long a stretch is at most, unless a single piece of the map is longer, and at least. */
	private static final int LONG = 5_000, SHORT = 700;
	/** From how far a place gives its name to an end. */
	private static final int NEAR = 5_000;

	/**
	 * @param id     the road and a number: "SP21#2"
	 * @param da     the place near an end; {@code a} the one near the other, or empty when it is the same
	 * @param comune the comune its middle is in
	 * @param archi  its pieces, as numbers in {@link Mappa#strade}
	 */
	public record Tratta(String id, String strada, String da, String a, String comune, int x, int z, int metri, List<Integer> archi) {
		/** Whether the Consorzio looks after it. */
		public boolean provinciale() {
			return strada.startsWith("SP");
		}
	}

	private static volatile List<Tratta> all;
	private static volatile Map<String, Tratta> byId;

	private Tratte() {
	}

	public static List<Tratta> all() {
		List<Tratta> l = all;
		if (l == null) {
			synchronized (Tratte.class) {
				l = all;
				if (l == null) {
					l = cut(Mappa.get());
					Map<String, Tratta> m = new HashMap<>();
					l.forEach(t -> m.put(t.id(), t));
					byId = m;
					all = l;
				}
			}
		}
		return l;
	}

	public static Tratta of(String id) {
		all();
		return byId.get(id);
	}

	/** The pieces of the lines of the stretches by square of the map: the number of the stretch and the two ends of each. */
	private static volatile Map<Long, List<int[]>> grid;
	private static final int CELL = 512;

	private static Map<Long, List<int[]>> grid() {
		Map<Long, List<int[]>> g = grid;
		if (g == null) {
			g = new HashMap<>();
			Mappa m = Mappa.get();
			List<Tratta> l = all();
			for (int i = 0; i < l.size(); i++) {
				for (int e : l.get(i).archi()) {
					int[] p = m.linea(m.strade.get(e));
					for (int k = 0; k + 3 < p.length; k += 2) {
						int[] piece = {i, p[k], p[k + 1], p[k + 2], p[k + 3]};
						for (int cx = Math.floorDiv(Math.min(p[k], p[k + 2]) - 64, CELL); cx <= Math.floorDiv(Math.max(p[k], p[k + 2]) + 64, CELL); cx++) {
							for (int cz = Math.floorDiv(Math.min(p[k + 1], p[k + 3]) - 64, CELL); cz <= Math.floorDiv(Math.max(p[k + 1], p[k + 3]) + 64, CELL); cz++) {
								g.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, key -> new ArrayList<>()).add(piece);
							}
						}
					}
				}
			}
			grid = g;
		}
		return g;
	}

	/** The stretch a point of a road is on: the nearest one within so many blocks (at most 64), or null. */
	public static Tratta vicina(double x, double z, double within) {
		int best = -1;
		double least = within;
		for (int[] p : grid().getOrDefault((long) Math.floorDiv((int) Math.floor(x), CELL) << 32 | Math.floorDiv((int) Math.floor(z), CELL) & 0xFFFFFFFFL, List.of())) {
			double dx = p[3] - p[1], dz = p[4] - p[2], len = dx * dx + dz * dz, t = len < 1e-6 ? 0 : Math.clamp(((x - p[1]) * dx + (z - p[2]) * dz) / len, 0, 1);
			double d = Math.hypot(p[1] + dx * t - x, p[2] + dz * t - z);
			if (d < least) {
				least = d;
				best = p[0];
			}
		}
		return best < 0 ? null : all().get(best);
	}

	private static List<Tratta> cut(Mappa m) {
		Map<String, List<Integer>> roads = new TreeMap<>();
		for (int i = 0; i < m.strade.size(); i++) {
			String name = m.strade.get(i).nome();
			if (name.matches("(SP|SS|SR)\\s?\\d.*")) {
				roads.computeIfAbsent(name, k -> new ArrayList<>()).add(i);
			}
		}
		List<Tratta> out = new ArrayList<>();
		for (Map.Entry<String, List<Integer>> road : roads.entrySet()) {
			Map<Integer, List<Integer>> at = new LinkedHashMap<>();
			for (int e : road.getValue()) {
				at.computeIfAbsent(m.strade.get(e).a(), k -> new ArrayList<>()).add(e);
				at.computeIfAbsent(m.strade.get(e).b(), k -> new ArrayList<>()).add(e);
			}
			Set<Integer> done = new HashSet<>();
			int number = 1;
			// from the ends and the forks first, then what is left (a ring)
			for (int pass = 0; pass < 2; pass++) {
				for (Map.Entry<Integer, List<Integer>> n : at.entrySet()) {
					if (pass == 0 && n.getValue().size() == 2) {
						continue;
					}
					for (int first : n.getValue()) {
						if (!done.contains(first)) {
							for (List<Integer> piece : walk(m, at, done, n.getKey(), first)) {
								Tratta t = name(m, road.getKey(), number, piece);
								if (t != null) {
									out.add(t);
									number++;
								}
							}
						}
					}
				}
			}
		}
		return List.copyOf(out);
	}

	/** Along the road from a node until a fork or its end, cut where it gets long. */
	private static List<List<Integer>> walk(Mappa m, Map<Integer, List<Integer>> at, Set<Integer> done, int node, int first) {
		List<List<Integer>> out = new ArrayList<>();
		List<Integer> now = new ArrayList<>();
		int metres = 0, edge = first;
		while (edge >= 0) {
			done.add(edge);
			Mappa.Strada s = m.strade.get(edge);
			if (metres > 0 && metres + s.metri() > LONG) {
				out.add(now);
				now = new ArrayList<>();
				metres = 0;
			}
			now.add(edge);
			metres += s.metri();
			node = s.a() == node ? s.b() : s.a();
			edge = -1;
			if (at.get(node).size() == 2) {
				for (int e : at.get(node)) {
					edge = done.contains(e) ? edge : e;
				}
			}
		}
		out.add(now);
		return out;
	}

	private static Tratta name(Mappa m, String road, int number, List<Integer> piece) {
		int metres = piece.stream().mapToInt(e -> m.strade.get(e).metri()).sum();
		if (metres < SHORT) {
			return null;
		}
		// the two ends: the node of the first piece the second does not touch, and so for the last
		Mappa.Strada f = m.strade.get(piece.getFirst()), l = m.strade.get(piece.getLast());
		int from = f.a(), to = l.b();
		if (piece.size() > 1) {
			Mappa.Strada g = m.strade.get(piece.get(1)), k = m.strade.get(piece.get(piece.size() - 2));
			from = f.a() == g.a() || f.a() == g.b() ? f.b() : f.a();
			to = l.b() == k.a() || l.b() == k.b() ? l.a() : l.b();
		}
		String a = place(m, m.nodi[2 * from], m.nodi[2 * from + 1], ""), b = place(m, m.nodi[2 * to], m.nodi[2 * to + 1], a);
		if (a.isEmpty() && b.isEmpty()) {
			return null;
		}
		int[] middle = middle(m, piece, metres);
		String istat = m.comuneAt(middle[0], middle[1]);
		Comuni.Profilo c = istat == null ? null : Comuni.byIstat(istat);
		return c == null ? null : new Tratta(road + "#" + number, road, a.isEmpty() ? b : a, a.isEmpty() ? "" : b, c.id(), middle[0], middle[1], metres, List.copyOf(piece));
	}

	private static int[] middle(Mappa m, List<Integer> piece, int metres) {
		int half = metres / 2;
		for (int e : piece) {
			Mappa.Strada s = m.strade.get(e);
			if (half <= s.metri()) {
				int[] p = s.punti();
				if (p.length >= 2) {
					int k = Math.min(p.length / 2 - 1, (int) ((long) half * (p.length / 2) / Math.max(1, s.metri())));
					return new int[] {p[2 * k], p[2 * k + 1]};
				}
				return new int[] {(m.nodi[2 * s.a()] + m.nodi[2 * s.b()]) / 2, (m.nodi[2 * s.a() + 1] + m.nodi[2 * s.b() + 1]) / 2};
			}
			half -= s.metri();
		}
		int n = m.strade.get(piece.getFirst()).a();
		return new int[] {m.nodi[2 * n], m.nodi[2 * n + 1]};
	}

	/** The nearest place to a point that is not a given one; empty when there is none near. */
	private static String place(Mappa m, int x, int z, String not) {
		String best = "";
		double least = NEAR;
		for (Mappa.Localita l : m.localita) {
			double d = Math.hypot(l.x() - x, l.z() - z);
			if (d < least && !l.nome().equals(not)) {
				least = d;
				best = l.nome();
			}
		}
		return best;
	}
}
