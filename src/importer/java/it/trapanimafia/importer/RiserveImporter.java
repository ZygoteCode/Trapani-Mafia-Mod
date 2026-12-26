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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The nature reserves of the province and what else is protected on the map (phase 29 [AR-24]): their borders as OpenStreetMap has them, in blocks, made simpler, in {@code armi/riserve.json}. Three readings of the extract: what is protected, the
 * ways of its borders, the points of the ways. {@code ./gradlew importRiserve}.
 */
public final class RiserveImporter {
	/** The province with its islands, in degrees. */
	private static final double SOUTH = 36.6, NORTH = 38.3, WEST = 11.8, EAST = 13.15;
	/** What is protected on the map but is no place where hunting is forbidden as such, or is not of this province: the zones of the sea round the Egadi, the parks of the others. */
	private static final List<String> NO = List.of("Zona A", "Zona B", "Zona C", "Zona D", "perimetro zona di protezione B", "Riserva naturale marina Isole Egadi", "Riserva Naturale Capo Rama", "Parco dei Sicani", "Riserva naturale integrale Grotta di Entella");
	/** Those the map has no border of: their middle is the point of that name, and round it as many blocks as their hectares ask for. */
	private static final Map<String, String[]> A_MANO = Map.of("Riserva naturale integrale Grotta di Santa Ninfa", new String[] {"grotta di santa ninfa", "140"}, "Oasi di Capo Feto", new String[] {"capo feto", "150"});
	/** How far from the true border the simpler one may be, in blocks; the least area worth keeping, in square blocks. */
	private static final double TOLERANCE = 12, LEAST = 20_000;

	private record Zona(long id, String nome, String tipo, List<long[]> anelli) {
	}

	private RiserveImporter() {
	}

	private static String tag(String[] keys, String[] values, String key) {
		for (int k = 0; k < keys.length; k++) {
			if (keys[k].equals(key)) {
				return values[k];
			}
		}
		return "";
	}

	private static String tipo(String[] keys, String[] values) {
		String boundary = tag(keys, values, "boundary"), leisure = tag(keys, values, "leisure");
		return leisure.equals("nature_reserve") || boundary.equals("protected_area") || boundary.equals("national_park") ? tag(keys, values, "protect_class") + "|" + boundary + "|" + leisure + "|" + tag(keys, values, "protection_title") : null;
	}

	public static void main(String[] args) throws Exception {
		Path pbf = Path.of(args[0]), out = Path.of(args[1]);
		List<Zona> zones = new ArrayList<>();
		Map<Long, long[]> ways = new HashMap<>();
		Set<Long> wantedWays = new HashSet<>();
		PbfReader.read(pbf, new Lettore() {
			@Override
			public void onWay(long id, long[] refs, String[] keys, String[] values) {
				String kind = tipo(keys, values);
				if (kind != null && !tag(keys, values, "name").isEmpty()) {
					zones.add(new Zona(id, tag(keys, values, "name"), kind, new ArrayList<>(List.of(refs))));
				}
			}

			@Override
			public void onRelation(long id, long[] members, int[] types, String[] roles, String[] keys, String[] values) {
				String kind = tipo(keys, values);
				if (kind != null && !tag(keys, values, "name").isEmpty()) {
					Zona z = new Zona(-id, tag(keys, values, "name"), kind, new ArrayList<>());
					for (int k = 0; k < members.length; k++) {
						if (types[k] == 1 && !roles[k].equals("inner")) {
							z.anelli.add(new long[] {members[k]});
							wantedWays.add(members[k]);
						}
					}
					zones.add(z);
				}
			}
		});
		PbfReader.read(pbf, new Lettore() {
			@Override
			public void onWay(long id, long[] refs, String[] keys, String[] values) {
				if (wantedWays.contains(id)) {
					ways.put(id, refs);
				}
			}
		});
		for (Zona z : zones) {
			if (z.id < 0) {
				List<long[]> pieces = new ArrayList<>();
				z.anelli.forEach(a -> {
					if (ways.containsKey(a[0])) {
						pieces.add(ways.get(a[0]));
					}
				});
				z.anelli.clear();
				z.anelli.addAll(cuci(pieces));
			}
		}
		zones.removeIf(z -> NO.contains(z.nome));
		Map<String, double[]> middle = new HashMap<>();
		Map<Long, double[]> points = new HashMap<>();
		zones.forEach(z -> z.anelli.forEach(a -> Arrays.stream(a).forEach(n -> points.put(n, null))));
		PbfReader.read(pbf, new Lettore() {
			@Override
			public void onNode(long id, int lat, int lon, String[] keys, String[] values) {
				String name = keys.length == 0 || lat < SOUTH * 1e7 || lat > NORTH * 1e7 || lon < WEST * 1e7 || lon > EAST * 1e7 ? "" : tag(keys, values, "name").toLowerCase(Locale.ROOT);
				for (Map.Entry<String, String[]> e : name.isEmpty() ? Map.<String, String[]>of().entrySet() : A_MANO.entrySet()) {
					if (name.equals(e.getValue()[0])) {
						double[] b = TrapaniGrid.toBlock(lat / 1e7, lon / 1e7);
						System.out.printf(Locale.ROOT, "  %s ? %s %s at %.0f,%.0f (%.4f %.4f)%n", e.getKey(), name, Arrays.toString(keys), b[0], b[1], lat / 1e7, lon / 1e7);
						middle.putIfAbsent(e.getKey(), b);
					}
				}
				if (points.containsKey(id)) {
					points.put(id, new double[] {lat / 1e7, lon / 1e7});
				}
			}
		});
		Map<String, JsonObject> made = new TreeMap<>();
		for (Zona z : zones) {
			JsonArray rings = new JsonArray();
			double area = 0;
			for (long[] ring : z.anelli) {
				List<double[]> line = new ArrayList<>();
				boolean inside = false;
				for (long n : ring) {
					double[] p = points.get(n);
					if (p != null) {
						inside |= p[0] > SOUTH && p[0] < NORTH && p[1] > WEST && p[1] < EAST;
						line.add(TrapaniGrid.toBlock(p[0], p[1]));
					}
				}
				if (!inside || line.size() < 4) {
					continue;
				}
				List<double[]> simple = semplice(line);
				double a = Math.abs(area(simple));
				if (a < LEAST) {
					continue;
				}
				area += a;
				JsonArray flat = new JsonArray();
				for (double[] p : simple) {
					flat.add((int) Math.round(p[0]));
					flat.add((int) Math.round(p[1]));
				}
				rings.add(flat);
			}
			if (rings.isEmpty()) {
				continue;
			}
			JsonObject o = new JsonObject();
			o.addProperty("nome", z.nome);
			o.addProperty("osm", z.id);
			o.addProperty("tipo", z.tipo);
			o.addProperty("ettari", Math.round(area / 10_000));
			o.add("anelli", rings);
			made.put(z.nome + " " + z.id, o);
			System.out.printf(Locale.ROOT, "%s (%d) %s, %d ha, %d rings, %d points%n", z.nome, z.id, z.tipo, Math.round(area / 10_000), rings.size(), rings.asList().stream().mapToInt(r -> r.getAsJsonArray().size() / 2).sum());
		}
		middle.forEach((name, at) -> {
			double r = Math.sqrt(Double.parseDouble(A_MANO.get(name)[1]) * 10_000 / Math.PI);
			JsonArray flat = new JsonArray(), rings = new JsonArray();
			for (int k = 0; k < 16; k++) {
				flat.add((int) Math.round(at[0] + r * Math.cos(k * Math.PI / 8)));
				flat.add((int) Math.round(at[1] + r * Math.sin(k * Math.PI / 8)));
			}
			rings.add(flat);
			JsonObject o = new JsonObject();
			o.addProperty("nome", name);
			o.addProperty("a_mano", true);
			o.addProperty("ettari", Integer.parseInt(A_MANO.get(name)[1]));
			o.add("anelli", rings);
			made.put(name, o);
		});
		JsonArray all = new JsonArray();
		made.values().forEach(all::add);
		JsonObject root = new JsonObject();
		root.addProperty("_", "Le riserve naturali della provincia (fase 29 [AR-24]): i confini sono quelli di OpenStreetMap, semplificati, in blocchi. «a_mano»: la mappa ha solo il punto, il confine e' un cerchio grande quanto dicono gli ettari. Scritto da ./gradlew importRiserve.");
		root.addProperty("fonte", "© OpenStreetMap contributors, ODbL 1.0, estratto Geofabrik del 12 dicembre 2026");
		root.add("riserve", all);
		Files.writeString(out, new GsonBuilder().disableHtmlEscaping().create().toJson(root));
		System.out.println(made.size() + " zones -> " + out);
	}

	private static class Lettore implements PbfReader.Handler {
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

	/** The ways of a border one after the other, as long as they meet. */
	private static List<long[]> cuci(List<long[]> pieces) {
		List<long[]> left = new ArrayList<>(pieces), out = new ArrayList<>();
		while (!left.isEmpty()) {
			List<Long> line = new ArrayList<>();
			Arrays.stream(left.removeFirst()).forEach(line::add);
			boolean more = true;
			while (more && !line.getFirst().equals(line.getLast())) {
				more = false;
				for (int k = 0; k < left.size(); k++) {
					long[] w = left.get(k);
					boolean onwards = w[0] == line.getLast(), back = w[w.length - 1] == line.getLast();
					if (onwards || back) {
						for (int i = 1; i < w.length; i++) {
							line.add(onwards ? w[i] : w[w.length - 1 - i]);
						}
						left.remove(k);
						more = true;
						break;
					}
				}
			}
			out.add(line.stream().mapToLong(Long::longValue).toArray());
		}
		return out;
	}

	private static double area(List<double[]> ring) {
		double a = 0;
		for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
			a += (ring.get(j)[0] - ring.get(i)[0]) * (ring.get(j)[1] + ring.get(i)[1]) / 2;
		}
		return a;
	}

	/** Fewer points, none farther from the line than {@link #TOLERANCE} (Douglas and Peucker). */
	private static List<double[]> semplice(List<double[]> line) {
		boolean[] keep = new boolean[line.size()];
		keep[0] = keep[line.size() - 1] = true;
		int far = 0; // a closed line has its two ends in one point: it is cut where it is farthest from it
		for (int k = 1; k < line.size(); k++) {
			if (Math.hypot(line.get(k)[0] - line.get(0)[0], line.get(k)[1] - line.get(0)[1]) > Math.hypot(line.get(far)[0] - line.get(0)[0], line.get(far)[1] - line.get(0)[1])) {
				far = k;
			}
		}
		keep[far] = true;
		taglia(line, 0, far, keep);
		taglia(line, far, line.size() - 1, keep);
		List<double[]> out = new ArrayList<>();
		for (int k = 0; k < line.size() - 1; k++) {
			if (keep[k]) {
				out.add(line.get(k));
			}
		}
		return out;
	}

	private static void taglia(List<double[]> line, int a, int b, boolean[] keep) {
		double most = 0;
		int at = -1;
		double[] p = line.get(a), q = line.get(b);
		double dx = q[0] - p[0], dz = q[1] - p[1], len = Math.hypot(dx, dz);
		for (int k = a + 1; k < b; k++) {
			double[] r = line.get(k);
			double d = len < 1e-6 ? Math.hypot(r[0] - p[0], r[1] - p[1]) : Math.abs((r[0] - p[0]) * dz - (r[1] - p[1]) * dx) / len;
			if (d > most) {
				most = d;
				at = k;
			}
		}
		if (most > TOLERANCE) {
			keep[at] = true;
			taglia(line, a, at, keep);
			taglia(line, at, b, keep);
		}
	}
}
