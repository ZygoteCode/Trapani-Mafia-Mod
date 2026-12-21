package it.trapanimafia.importer;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * The country in a square of the province (phase 20 [PV-2]): what the technical map 1:10.000 of the Region says of the fields, the farms, the walls, the streams, the
 * trees and the names of the contrade, as tools/prepara_campagna.py writes it.
 */
final class Campagna {
	/** The references of what comes from here, by the order of the file: they are the same every time the square is made. */
	private static final long REF = 4_000_000_000_000_000L;
	/** The smallest thing worth drawing, in square metres. */
	private static final double FIELD = 120, RUIN = 14, POOL = 12;

	/** An outline of a building: the code of the map says what it is. */
	record Outline(String code, Polygon2 shape) {
	}

	record Point(String what, int xDm, int zDm) {
	}

	record Name(String code, String text, int xDm, int zDm) {
	}

	record Row(String species, Polyline2 line) {
	}

	final List<Area> areas = new ArrayList<>();
	final List<Barrier> barriers = new ArrayList<>();
	final List<Outline> buildings = new ArrayList<>();
	final List<Point> trees = new ArrayList<>(), points = new ArrayList<>();
	final List<Row> rows = new ArrayList<>();
	final List<Name> names = new ArrayList<>();

	/** The country of a square; an empty one when the file is not there. */
	static Campagna read(Path file) throws IOException {
		Campagna c = new Campagna();
		if (!Files.exists(file)) {
			return c;
		}
		JsonObject o;
		try (InputStreamReader in = new InputStreamReader(new GZIPInputStream(Files.newInputStream(file)), StandardCharsets.UTF_8)) {
			o = new Gson().fromJson(in, JsonObject.class);
		}
		long ref = REF;
		for (JsonArray a : list(o, "aree")) {
			AreaKind kind = switch (a.get(0).getAsString()) {
				case "vigneto" -> AreaKind.VINEYARD;
				case "oliveto" -> AreaKind.OLIVE_GROVE;
				case "frutteto" -> AreaKind.ORCHARD;
				case "agrumeto" -> AreaKind.CITRUS_GROVE;
				case "macchia" -> AreaKind.FOREST;
				case "orto" -> AreaKind.FARMLAND;
				case "giardino" -> AreaKind.GARDEN;
				case "fotovoltaico" -> AreaKind.SOLAR;
				case "cava" -> AreaKind.QUARRY;
				default -> null;
			};
			c.area(ref++, kind, a.get(1).getAsJsonArray(), FIELD);
		}
		for (JsonArray a : list(o, "vasche")) {
			c.area(ref++, switch (a.get(0).getAsString()) {
				case "piscina" -> AreaKind.POOL;
				case "vasca" -> AreaKind.TANK;
				default -> null;
			}, a.get(1).getAsJsonArray(), POOL);
		}
		for (JsonArray a : list(o, "pannelli")) {
			c.area(ref++, AreaKind.SOLAR, a.get(1).getAsJsonArray(), 6);
		}
		for (JsonArray a : list(o, "edifici")) {
			Polygon2 shape = polygon(a.get(1).getAsJsonArray());
			if (shape != null) {
				c.buildings.add(new Outline(a.get(0).getAsString(), shape));
			}
		}
		for (JsonArray a : list(o, "ruderi")) {
			Polyline2 line = line(a.get(1).getAsJsonArray());
			if (line != null && line.size() > 3 && line.x(0) == line.x(line.size() - 1) && line.z(0) == line.z(line.size() - 1)) {
				Polygon2 shape = polygon(rings(a.get(1).getAsJsonArray()));
				if (shape != null && shape.areaSquareMetres() >= RUIN) {
					c.buildings.add(new Outline("B005", shape));
				}
			}
		}
		for (JsonArray a : list(o, "muri")) {
			BarrierKind kind = switch (a.get(0).getAsString()) {
				case "secco" -> BarrierKind.DRY_WALL;
				case "siepe" -> BarrierKind.HEDGE;
				default -> null; // the walls of the houses and the wire of the fields: too many, and too often without a gate
			};
			c.barrier(ref++, kind, a.get(1).getAsJsonArray(), kind == BarrierKind.HEDGE ? 2 : 1);
		}
		for (JsonArray a : list(o, "acque")) {
			c.barrier(ref++, BarrierKind.STREAM, a.get(1).getAsJsonArray(), "fiume".equals(a.get(0).getAsString()) ? 2 : 1);
		}
		for (JsonArray a : list(o, "alberi")) {
			c.trees.add(new Point(a.get(0).getAsString(), a.get(1).getAsInt(), a.get(2).getAsInt()));
		}
		for (JsonArray a : list(o, "punti")) {
			c.points.add(new Point(a.get(0).getAsString(), a.get(1).getAsInt(), a.get(2).getAsInt()));
		}
		for (JsonArray a : list(o, "filari")) {
			Polyline2 line = line(a.get(1).getAsJsonArray());
			if (line != null) {
				c.rows.add(new Row(a.get(0).getAsString(), line));
			}
		}
		for (JsonArray a : list(o, "nomi")) {
			c.names.add(new Name(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsInt(), a.get(3).getAsInt()));
		}
		return c;
	}

	private void area(long ref, AreaKind kind, JsonArray rings, double least) {
		Polygon2 shape = kind == null ? null : polygon(rings);
		if (shape != null && shape.areaSquareMetres() >= least) {
			areas.add(new Area(ref, kind, shape, -1, 0));
		}
	}

	private void barrier(long ref, BarrierKind kind, JsonArray points, int height) {
		Polyline2 line = kind == null ? null : line(points);
		if (line != null && line.lengthMetres() >= 3) {
			barriers.add(new Barrier(ref, kind, line, height, 0));
		}
	}

	private static List<JsonArray> list(JsonObject o, String name) {
		List<JsonArray> out = new ArrayList<>();
		if (o.has(name)) {
			for (JsonElement e : o.getAsJsonArray(name)) {
				out.add(e.getAsJsonArray());
			}
		}
		return out;
	}

	private static JsonArray rings(JsonArray one) {
		JsonArray out = new JsonArray();
		out.add(one);
		return out;
	}

	private static Polygon2 polygon(JsonArray rings) {
		List<int[]> xs = new ArrayList<>(), zs = new ArrayList<>();
		for (JsonElement r : rings) {
			int[][] p = points(r.getAsJsonArray(), true);
			if (p != null) {
				xs.add(p[0]);
				zs.add(p[1]);
			}
		}
		return xs.isEmpty() ? null : new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
	}

	private static Polyline2 line(JsonArray a) {
		int[][] p = points(a, false);
		return p == null ? null : new Polyline2(p[0], p[1]);
	}

	/** The points without the ones that repeat, and for a ring without the last when it is the first again; null when too few are left. */
	private static int[][] points(JsonArray a, boolean ring) {
		int n = a.size() / 2, k = 0;
		int[] x = new int[n], z = new int[n];
		for (int i = 0; i < n; i++) {
			int px = a.get(2 * i).getAsInt(), pz = a.get(2 * i + 1).getAsInt();
			if (k == 0 || Math.abs(px - x[k - 1]) + Math.abs(pz - z[k - 1]) >= 4) {
				x[k] = px;
				z[k++] = pz;
			}
		}
		if (ring && k > 1 && Math.abs(x[0] - x[k - 1]) + Math.abs(z[0] - z[k - 1]) < 4) {
			k--;
		}
		return k < (ring ? 3 : 2) ? null : new int[][] {java.util.Arrays.copyOf(x, k), java.util.Arrays.copyOf(z, k)};
	}
}
