package it.trapanimafia.importer;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.importer.pbf.PbfReader;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The pitches of the province one by one (phase 32 [NC3-101]): what is played on each, where its middle is, which way it lies, how long and how wide it is. The map of the city keeps that there is a pitch and forgets which: the sport is here, in
 * {@code quotidiano/campi.json}, and the city's own files stay as they are. Those the map gives no sport to are left out: nobody guesses. {@code ./gradlew importCampi}.
 */
public final class CampiImporter {
	/** The province with its islands, in degrees. */
	private static final double SOUTH = 36.6, NORTH = 38.3, WEST = 11.8, EAST = 13.15;
	/** What the map calls them, and what they are here; the first of a list that is known counts. */
	private static final Map<String, String> SPORT = Map.ofEntries(Map.entry("basketball", "basket"), Map.entry("streetball", "basket"), Map.entry("padel", "padel"), Map.entry("paddle_tennis", "padel"), Map.entry("tennis", "tennis"),
			Map.entry("beachvolleyball", "beach"), Map.entry("volleyball", "volley"), Map.entry("boules", "bocce"), Map.entry("bocce", "bocce"), Map.entry("bowls", "bocce"), Map.entry("soccer", "calcio"), Map.entry("futsal", "calcio"),
			Map.entry("five-a-side", "calcio"), Map.entry("athletics", "atletica"), Map.entry("running", "atletica"));

	private record Trovato(long id, String sport, String detto, long[] refs, String nome, String fondo, boolean luce) {
	}

	private CampiImporter() {
	}

	private static String tag(String[] keys, String[] values, String key) {
		for (int k = 0; k < keys.length; k++) {
			if (keys[k].equals(key)) {
				return values[k];
			}
		}
		return "";
	}

	public static void main(String[] args) throws Exception {
		Path pbf = Path.of(args[0]), out = Path.of(args[1]);
		List<Trovato> found = new ArrayList<>();
		Map<String, Integer> without = new TreeMap<>();
		Map<Long, double[]> points = new HashMap<>();
		PbfReader.read(pbf, new Handler() {
			@Override
			public void onWay(long id, long[] refs, String[] keys, String[] values) {
				String leisure = tag(keys, values, "leisure");
				if (!leisure.equals("pitch") && !leisure.equals("track") || refs.length < 4) {
					return;
				}
				String said = tag(keys, values, "sport").toLowerCase(Locale.ROOT), kind = null;
				for (String s : said.split("[;, ]+")) {
					kind = kind == null ? SPORT.get(s) : kind;
				}
				if (leisure.equals("track") && kind != null && !kind.equals("atletica")) {
					return;
				}
				found.add(new Trovato(id, kind, said, refs, tag(keys, values, "name"), tag(keys, values, "surface"), tag(keys, values, "lit").equals("yes")));
				Arrays.stream(refs).forEach(n -> points.put(n, null));
			}
		});
		PbfReader.read(pbf, new Handler() {
			@Override
			public void onNode(long id, int lat, int lon, String[] keys, String[] values) {
				if (points.containsKey(id)) {
					points.put(id, new double[] {lat / 1e7, lon / 1e7});
				}
			}
		});
		List<JsonObject> made = new ArrayList<>();
		Map<String, Integer> count = new TreeMap<>();
		for (Trovato t : found) {
			List<double[]> ring = new ArrayList<>();
			boolean inside = true;
			for (long n : t.refs) {
				double[] p = points.get(n);
				if (p != null) {
					inside &= p[0] > SOUTH && p[0] < NORTH && p[1] > WEST && p[1] < EAST;
					ring.add(TrapaniGrid.toBlock(p[0], p[1]));
				}
			}
			if (!inside || ring.size() < 4) {
				continue;
			}
			if (t.sport == null) {
				without.merge(t.detto.isEmpty() ? "(niente)" : t.detto, 1, Integer::sum);
				continue;
			}
			double[] r = rettangolo(ring);
			JsonObject o = new JsonObject();
			o.addProperty("id", "w" + t.id);
			o.addProperty("sport", t.sport);
			o.addProperty("x", tondo(r[0], 100));
			o.addProperty("z", tondo(r[1], 100));
			o.addProperty("ax", tondo(r[2], 10_000));
			o.addProperty("az", tondo(r[3], 10_000));
			o.addProperty("mezzo", tondo(r[4], 100));
			o.addProperty("largo", tondo(r[5], 100));
			// how much of the rectangle the outline fills: a pitch is nearly all of it
			o.addProperty("pieno", tondo(Math.abs(area(ring)) / Math.max(1, 4 * r[4] * r[5]), 100));
			if (!t.fondo.isEmpty()) {
				o.addProperty("fondo", t.fondo);
			}
			if (t.luce) {
				o.addProperty("luce", true);
			}
			if (!t.nome.isEmpty()) {
				o.addProperty("nome", t.nome);
			}
			made.add(o);
			count.merge(t.sport, 1, Integer::sum);
		}
		made.sort(Comparator.comparing((JsonObject o) -> o.get("sport").getAsString()).thenComparing(o -> o.get("id").getAsString()));
		JsonArray all = new JsonArray();
		made.forEach(all::add);
		JsonObject root = new JsonObject();
		root.addProperty("_", "I campi sportivi della provincia uno per uno (fase 32 [NC3-101]): sport, centro in blocchi, direzione del lato lungo, meta' lunghezza e meta' larghezza, quanto del rettangolo e' pieno. Scritto da ./gradlew importCampi: "
				+ "non cambiarlo a mano. Quelli a cui la mappa non da' uno sport non ci sono.");
		root.addProperty("fonte", "© OpenStreetMap contributors, ODbL 1.0, estratto Geofabrik del 12 dicembre 2026");
		root.add("campi", all);
		Files.writeString(out, new GsonBuilder().disableHtmlEscaping().create().toJson(root) + "\n");
		System.out.println(made.size() + " pitches -> " + out + " " + count);
		System.out.println("without a sport we know: " + without);
	}

	private abstract static class Handler implements PbfReader.Handler {
		@Override
		public void onNode(long id, int latE7, int lonE7, String[] keys, String[] values) {
		}

		@Override
		public void onWay(long id, long[] refs, String[] keys, String[] values) {
		}

		@Override
		public void onRelation(long id, long[] memberIds, int[] memberTypes, String[] roles, String[] keys, String[] values) {
		}
	}

	private static double tondo(double v, int by) {
		return Math.round(v * by) / (double) by;
	}

	private static double area(List<double[]> ring) {
		double a = 0;
		for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
			a += (ring.get(j)[0] - ring.get(i)[0]) * (ring.get(j)[1] + ring.get(i)[1]) / 2;
		}
		return a;
	}

	/** The smallest rectangle round some points, whichever way it lies: {middle x, middle z, the long way x, z, half of the length, half of the width}. */
	static double[] rettangolo(List<double[]> points) {
		List<double[]> hull = guscio(points);
		double[] best = null;
		double least = Double.MAX_VALUE;
		for (int k = 0; k < hull.size(); k++) {
			double[] a = hull.get(k), b = hull.get((k + 1) % hull.size());
			double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz);
			if (len < 1e-6) {
				continue;
			}
			dx /= len;
			dz /= len;
			double u0 = Double.MAX_VALUE, u1 = -Double.MAX_VALUE, v0 = Double.MAX_VALUE, v1 = -Double.MAX_VALUE;
			for (double[] p : hull) {
				double u = p[0] * dx + p[1] * dz, v = p[1] * dx - p[0] * dz;
				u0 = Math.min(u0, u);
				u1 = Math.max(u1, u);
				v0 = Math.min(v0, v);
				v1 = Math.max(v1, v);
			}
			double size = (u1 - u0) * (v1 - v0);
			if (size < least) {
				least = size;
				double u = (u0 + u1) / 2, v = (v0 + v1) / 2;
				boolean along = u1 - u0 >= v1 - v0;
				double ax = along ? dx : -dz, az = along ? dz : dx;
				if (ax < 0 || ax == 0 && az < 0) { // the same way of telling it, from whichever side one began
					ax = -ax;
					az = -az;
				}
				best = new double[] {u * dx - v * dz, u * dz + v * dx, ax, az, Math.max(u1 - u0, v1 - v0) / 2, Math.min(u1 - u0, v1 - v0) / 2};
			}
		}
		return best;
	}

	/** The outline of some points with no hollows (Andrew's chain). */
	private static List<double[]> guscio(List<double[]> points) {
		List<double[]> p = new ArrayList<>(points);
		p.sort(Comparator.<double[]>comparingDouble(a -> a[0]).thenComparingDouble(a -> a[1]));
		List<double[]> out = new ArrayList<>();
		for (int pass = 0; pass < 2; pass++) {
			int from = out.size();
			for (double[] q : p) {
				while (out.size() >= from + 2 && svolta(out.get(out.size() - 2), out.getLast(), q) <= 0) {
					out.removeLast();
				}
				out.add(q);
			}
			out.removeLast();
			p = p.reversed();
		}
		return out;
	}

	private static double svolta(double[] a, double[] b, double[] c) {
		return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
	}
}
