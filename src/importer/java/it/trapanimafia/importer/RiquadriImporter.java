package it.trapanimafia.importer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.importer.pbf.PbfReader;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * The rest of the province, a square of eight kilometres at a time (phase 20 [PV-2, PV-38]): each is a set of data like the one of the city, with its streets, houses, fields and
 * coast from OpenStreetMap and the houses Microsoft has recognised where OSM has none, so that the generator builds them with the same hand. The squares overlap by some
 * tens of blocks, and nobody sees where one ends. The country, with its fields and its farms, is of the technical map 1:10.000 of the Region ({@link Campagna}). The houses of the towns, and how high they are, come from the technical map 1:2000 of the Region (tools/scarica_volumi_provincia.py).
 * <p>
 * {@code ./gradlew importRiquadri}, or for some only {@code -Priquadri="-1_3,0_3"}. Files: {@code data/trapani_mafia/provincia/r_<column>_<row>.tpcd}.
 */
public final class RiquadriImporter {
	/** The side of a square, and how far beyond its sides its data goes, in blocks. */
	public static final int LATO = 8192, MARGINE = 64;
	/** What is kept of what is just beyond, when the ways are gathered, in degrees. */
	private static final double AROUND = 0.012;

	private RiquadriImporter() {
	}

	public static void main(String[] args) throws IOException {
		Path pbf = Path.of(args[0]), comuni = Path.of(args[1]), footprints = Path.of(args[2]), out = Path.of(args[3]), maps2000 = Path.of(args[4]), maps10000 = Path.of(args[5]);
		Set<String> only = args.length > 6 && !args[6].isBlank() ? new HashSet<>(List.of(args[6].split(","))) : Set.of();
		JsonObject map = JsonParser.parseString(Files.readString(comuni.resolve("provincia.json"))).getAsJsonObject();
		// which squares: those with land of the province
		Set<Long> squares = new TreeSet<>();
		List<double[][]> rings = new ArrayList<>();
		for (JsonElement c : map.getAsJsonArray("comuni")) {
			for (JsonElement r : c.getAsJsonObject().getAsJsonArray("anelli")) {
				JsonArray a = r.getAsJsonArray();
				double[][] ring = new double[a.size() / 2][];
				for (int i = 0; i < ring.length; i++) {
					ring[i] = new double[] {a.get(2 * i).getAsDouble(), a.get(2 * i + 1).getAsDouble()};
				}
				rings.add(ring);
			}
		}
		for (double[][] ring : rings) {
			double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
			for (double[] p : ring) {
				x0 = Math.min(x0, p[0]);
				x1 = Math.max(x1, p[0]);
				z0 = Math.min(z0, p[1]);
				z1 = Math.max(z1, p[1]);
			}
			for (double x = x0; x <= x1; x += 256) {
				for (double z = z0; z <= z1; z += 256) {
					if (inside(ring, x, z)) {
						squares.add(key((int) Math.floorDiv((long) x, LATO), (int) Math.floorDiv((long) z, LATO)));
					}
				}
			}
			for (double[] p : ring) {
				squares.add(key((int) Math.floorDiv((long) p[0], LATO), (int) Math.floorDiv((long) p[1], LATO)));
			}
		}
		// the old middles of the towns
		List<Zones.Towns.Town> towns = new ArrayList<>();
		JsonObject styles = JsonParser.parseString(Files.readString(comuni.resolve("stili.json"))).getAsJsonObject().getAsJsonObject("stili");
		for (JsonElement e : map.getAsJsonArray("comuni")) {
			JsonObject c = e.getAsJsonObject();
			try (Stream<Path> files = Files.list(comuni)) {
				for (Path f : files.toList()) {
					JsonObject p = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
					if (p.has("istat") && p.get("istat").equals(c.get("istat"))) {
						JsonObject old = p.getAsJsonObject("centro_antico");
						towns.add(new Zones.Towns.Town(c.getAsJsonArray("centro").get(0).getAsDouble(), c.getAsJsonArray("centro").get(1).getAsDouble(), old.get("raggio").getAsInt(), old.get("medievale").getAsBoolean(),
								styles.getAsJsonObject(p.get("stile").getAsString()).get("coppi").getAsDouble()));
					}
				}
			}
		}
		Zones.towns = new Zones.Towns(towns);
		System.out.println(squares.size() + " riquadri di " + LATO + " m, " + towns.size() + " centri");

		long t = System.nanoTime();
		OsmCollector all = new OsmCollector(37.40, 11.92, 38.26, 13.22);
		PbfReader.read(pbf, all);
		OsmCollector island = new OsmCollector(36.70, 11.90, 36.87, 12.10);
		PbfReader.read(pbf, island);
		System.out.printf("OSM: %,d nodi, %,d way, %,d relazioni in %.0f s%n", all.nodeCount(), all.ways.size(), all.relations.size(), (System.nanoTime() - t) / 1e9);
		Map<Long, List<String>> outlines = outlines(footprints);
		Files.createDirectories(out);
		java.util.concurrent.atomic.AtomicLong bytes = new java.util.concurrent.atomic.AtomicLong();
		String threads = System.getenv("TRAPANI_FILI");
		List<java.util.concurrent.Future<?>> works = new ArrayList<>();
		try (java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads == null ? 4 : Integer.parseInt(threads))) {
			for (long k : squares) {
				if (only.isEmpty() || only.contains((int) (k >> 32) + "_" + (int) k)) {
					works.add(pool.submit(() -> {
						bytes.addAndGet(square(k, all, island, maps2000, maps10000, outlines, out, towns));
						return null;
					}));
				}
			}
			for (java.util.concurrent.Future<?> w : works) {
				w.get();
			}
		} catch (InterruptedException | java.util.concurrent.ExecutionException e) {
			throw new IOException(e);
		}
		System.out.printf("in tutto %,d kB in %.0f s%n", bytes.get() / 1024, (System.nanoTime() - t) / 1e9);
	}

	/** Makes a square and writes it. @return how long its file is */
	private static long square(long k, OsmCollector all, OsmCollector island, Path maps2000, Path maps10000, Map<Long, List<String>> outlines, Path out, List<Zones.Towns.Town> towns) throws IOException {
		int cx = (int) (k >> 32), cz = (int) k;
		String name = cx + "_" + cz;
		long t = System.nanoTime();
		int x0 = cx * LATO - MARGINE, z0 = cz * LATO - MARGINE, x1 = (cx + 1) * LATO + MARGINE - 1, z1 = (cz + 1) * LATO + MARGINE - 1;
		double[] a = TrapaniGrid.toLatLon(x0, z0), b = TrapaniGrid.toLatLon(x1, z1), c = TrapaniGrid.toLatLon(x0, z1), d = TrapaniGrid.toLatLon(x1, z0);
		OsmCollector here = (cz > 10 ? island : all).within(Math.min(b[0], c[0]) - AROUND, Math.min(a[1], c[1]) - AROUND, Math.max(a[0], d[0]) + AROUND, Math.max(b[1], d[1]) + AROUND);
		Path volumes = maps2000.resolve("r_" + name + ".json.gz");
		CityBuilder builder = CityBuilder.square(here, x0, z0, x1, z1, Files.exists(volumes) ? volumes : null, Campagna.read(maps10000.resolve("r_" + name + ".json.gz")), outlines.getOrDefault(k, List.of()));
		CityData data = builder.build();
		Path file = out.resolve("r_" + name + ".tpcd");
		try (OutputStream o = Files.newOutputStream(file)) {
			CityDataIO.write(data, o);
		}
		if (System.getenv("TRAPANI_MAPPE") != null) { // to look at what came out: the whole square, and the middle of each town in it
			Path maps = Path.of("build/anteprime-provincia/mappe");
			Files.createDirectories(maps);
			CityMapRenderer.render(data, maps.resolve("r_" + name + ".png"), x0, z0, x1, z1, 5, "Riquadro " + name);
			for (Zones.Towns.Town w : towns) {
				if (w.x() > x0 && w.x() < x1 && w.z() > z0 && w.z() < z1) {
					CityMapRenderer.render(data, maps.resolve("centro_" + name + "_" + (int) w.x() + ".png"), (int) w.x() - 700, (int) w.z() - 500, (int) w.x() + 700, (int) w.z() + 500, 1.1, "Centro " + name);
				}
			}
		}
		System.out.printf("RIQUADRO %s: %,d edifici (%,d dalla carta 1:2000, %,d dalla 1:10.000, %,d riconosciuti), %,d strade, %,d aree, %,d POI, terra %.0f%%, %,d kB, %.1f s%n", name, data.buildings().size(), builder.stats.mapHouses, builder.stats.drawnHouses, builder.stats.recognised, data.roads().size(), data.areas().size(),
				data.pois().size(), 100.0 * data.landMask().landArea() / ((double) (x1 - x0 + 1) * (z1 - z0 + 1)), Files.size(file) / 1024, (System.nanoTime() - t) / 1e9);
		return Files.size(file);
	}

	private static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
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

	/** The outlines of Microsoft by the square they are in, and by the one beside it for those near its side. */
	private static Map<Long, List<String>> outlines(Path folder) throws IOException {
		Map<Long, List<String>> out = new HashMap<>();
		int n = 0;
		try (Stream<Path> files = Files.list(folder)) {
			for (Path f : files.filter(p -> p.toString().endsWith(".csv.gz")).sorted().toList()) {
				try (BufferedReader in = new BufferedReader(new InputStreamReader(new GZIPInputStream(Files.newInputStream(f)), StandardCharsets.UTF_8))) {
					for (String line; (line = in.readLine()) != null; ) {
						int at = line.indexOf("[[["), comma = at < 0 ? -1 : line.indexOf(',', at), end = comma < 0 ? -1 : line.indexOf(']', comma);
						if (end < 0) {
							continue;
						}
						double lon = Double.parseDouble(line.substring(at + 3, comma).trim()), lat = Double.parseDouble(line.substring(comma + 1, end).trim());
						if (lat < 36.70 || lat > 38.26 || lon < 11.90 || lon > 13.22) {
							continue;
						}
						double[] p = TrapaniGrid.toBlock(lat, lon);
						n++;
						Set<Long> in2 = new HashSet<>();
						for (int dx = -1; dx <= 1; dx++) {
							for (int dz = -1; dz <= 1; dz++) {
								in2.add(key((int) Math.floorDiv((long) p[0] + dx * 100L, LATO), (int) Math.floorDiv((long) p[1] + dz * 100L, LATO)));
							}
						}
						for (long k : in2) {
							out.computeIfAbsent(k, q -> new ArrayList<>()).add(line);
						}
					}
				}
			}
		}
		System.out.printf("impronte di Microsoft: %,d%n", n);
		return out;
	}
}
