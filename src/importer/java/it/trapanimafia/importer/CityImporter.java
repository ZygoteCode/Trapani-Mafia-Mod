package it.trapanimafia.importer;

import it.trapanimafia.importer.pbf.PbfReader;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Offline importer: OpenStreetMap PBF extract -> {@code trapani_city.tpcd} + coverage report.
 * <p>
 * Usage: {@code ./gradlew importCity} (see build.gradle) or
 * {@code CityImporter --pbf <file> --out <dir> --report <file.md> [--altezze <file.tpah>] [--carta <volumi.json>] [--impronte <file.csv.gz>]}.
 */
public final class CityImporter {
	/**
	 * Collection box (WGS84). It is intentionally larger than the Comune di Trapani so that ways crossing
	 * the boundary keep their geometry; the generated region is then derived from the comune boundary.
	 */
	static final double MIN_LAT = 37.78, MAX_LAT = 38.12, MIN_LON = 12.36, MAX_LON = 13.02;
	public static final String DATA_FILE = "trapani_city.tpcd";

	private CityImporter() {
	}

	public static void main(String[] args) throws IOException {
		Map<String, String> opts = new HashMap<>();
		for (int i = 0; i + 1 < args.length; i += 2) {
			opts.put(args[i], args[i + 1]);
		}
		Path pbf = Path.of(require(opts, "--pbf"));
		Path outDir = Path.of(require(opts, "--out"));
		Path report = Path.of(require(opts, "--report"));
		// the surveys are fetched apart (docs/CITY_DATA_SOURCES.md): without them the heights are estimated as they were
		Path map = opts.containsKey("--carta") && Files.isRegularFile(Path.of(opts.get("--carta"))) ? Path.of(opts.get("--carta")) : null;
		Path footprints = opts.containsKey("--impronte") && Files.isRegularFile(Path.of(opts.get("--impronte"))) ? Path.of(opts.get("--impronte")) : null;
		HeightGrid heights = opts.containsKey("--altezze") ? HeightGrid.read(Path.of(opts.get("--altezze"))) : null;
		System.out.println("Altezze misurate: " + (heights == null ? "mancano (tools/build_altezze.py)" : "sì") + "; carta tecnica 1:2000: " + (map == null ? "manca" : "sì"));
		if (!Files.isRegularFile(pbf)) {
			throw new IOException("Estratto OSM non trovato: " + pbf + " (vedi docs/CITY_DATA_SOURCES.md per scaricarlo)");
		}

		long t0 = System.nanoTime();
		OsmCollector collector = new OsmCollector(MIN_LAT, MIN_LON, MAX_LAT, MAX_LON);
		PbfReader.read(pbf, collector);
		long t1 = System.nanoTime();
		System.out.printf("PBF letto in %.1f s: %,d nodi, %,d way, %,d relazioni nel file; tenuti %,d nodi, %,d way, %,d relazioni, %,d nodi con tag%n",
				(t1 - t0) / 1e9, collector.nodesSeen, collector.waysSeen, collector.relationsSeen,
				collector.nodeCount(), collector.ways.size(), collector.relations.size(), collector.taggedNodes.size());

		CityBuilder builder = new CityBuilder(collector, heights, map, footprints);
		CityData data = builder.build();
		long t2 = System.nanoTime();
		System.out.printf("Città costruita in %.1f s: %,d edifici, %,d strade, %,d aree, %,d POI, %,d barriere%n",
				(t2 - t1) / 1e9, data.buildings().size(), data.roads().size(), data.areas().size(), data.pois().size(), data.barriers().size());

		Files.createDirectories(outDir);
		Path dataFile = outDir.resolve(DATA_FILE);
		try (OutputStream out = Files.newOutputStream(dataFile)) {
			CityDataIO.write(data, out);
		}
		// Round-trip check: the file must read back identically sized.
		CityData check;
		try (var in = Files.newInputStream(dataFile)) {
			check = CityDataIO.read(in);
		}
		if (check.buildings().size() != data.buildings().size() || check.roads().size() != data.roads().size()
				|| check.pois().size() != data.pois().size() || check.landMask().landArea() != data.landMask().landArea()) {
			throw new IOException("Verifica di rilettura fallita per " + dataFile);
		}
		System.out.printf("Scritto %s (%,d byte), rilettura verificata%n", dataFile, Files.size(dataFile));

		Path reportDir = report.toAbsolutePath().getParent();
		Files.createDirectories(reportDir);
		Files.writeString(report, CoverageReport.render(data, builder.stats, Files.size(dataFile), pbf.getFileName().toString()));
		System.out.println("Report di copertura: " + report);

		CityMapRenderer.render(data, reportDir.resolve("city-map-overview.png"), data.regionMinX(), data.regionMinZ(),
				data.regionMaxX(), data.regionMaxZ(), 8.0, "Regione importata (8 m/px)");
		CityMapRenderer.render(data, reportDir.resolve("city-map-centro.png"), -2000, -800, 1200, 900, 1.5,
				"Centro storico e porto (1,5 m/px)");
		System.out.println("Mappe di controllo scritte in " + reportDir);
	}

	private static String require(Map<String, String> opts, String key) {
		String v = opts.get(key);
		if (v == null) {
			throw new IllegalArgumentException("Argomento mancante " + key);
		}
		return v;
	}
}
