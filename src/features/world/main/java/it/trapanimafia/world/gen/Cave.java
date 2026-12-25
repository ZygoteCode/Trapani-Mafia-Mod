package it.trapanimafia.world.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The quarries of the province (phase 20 [PV-23]): the hill cut in steps by the wire, twelve blocks by twelve, a storey one above the other; at every so many metres a ramp of earth that
 * follows the old slope, and along the tracks the ground as it was; blocks in a row that wait for a lorry, the shapeless ones thrown aside, the heaps of what is left. Which they are comes from
 * OpenStreetMap ({@code provincia/cave.json}). Pure function of the dataset and of the terrain.
 */
public final class Cave {
	/**
	 * A quarry.
	 *
	 * @param marmo  the ivory marble of Custonaci, or else the grey limestone that goes into concrete
	 * @param viva   whether somebody still works there
	 * @param lungoX whether the hill climbs along x: the ramps go the same way
	 * @param piano  the columns, by row, where the slope is left as it was: by the tracks and by the houses
	 */
	public record Cava(long ref, Polygon2 shape, boolean marmo, boolean viva, boolean lungoX, BitSet piano) {
		int wide() {
			return shape.maxX / 10 - shape.minX / 10 + 3;
		}

		private int bit(int x, int z) {
			return (z - shape.minZ / 10 + 1) * wide() + x - shape.minX / 10 + 1;
		}

		boolean near(int x0, int z0, int x1, int z1) {
			return x1 >= shape.minX / 10 - 1 && x0 <= shape.maxX / 10 + 1 && z1 >= shape.minZ / 10 - 1 && z0 <= shape.maxZ / 10 + 1;
		}
	}

	/** A yard levelled for the lorries and the machines. */
	private record Piazzale(int x0, int z0, int x1, int z1, int y) {
	}

	/** What stands on a floor: a piece, its first cell, which way it looks. */
	public record Cosa(String pezzo, int x, int y, int z, int verso) {
	}

	/** How high a step is, how long a side of the squares that are cut. */
	public static final int GRADONE = 6, LATO = 12;
	private static final int ZERO = 62, RAMPE = 108, RAMPA = 7;
	/** How far from a track, from a house, from the edge of the quarry the slope is left as it was, in tenths of a block. */
	private static final double PISTA = 32, CASA = 45, ORLO = 25;

	private static final Map<Long, JsonArray> NOTE = new HashMap<>();
	private static final List<Piazzale> PIAZZALI = new ArrayList<>();
	/** Where men work and nothing else is to stand, {x0, z0, x1, z1}. */
	private static final List<int[]> CANTIERI = new ArrayList<>();

	static {
		try (var in = Cave.class.getResourceAsStream("/data/trapani_mafia/provincia/cave.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(java.util.Objects.requireNonNull(in, "cave.json"), StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : o.getAsJsonArray("cave")) {
				NOTE.put(e.getAsJsonArray().get(0).getAsLong(), e.getAsJsonArray());
			}
			for (JsonElement e : o.getAsJsonArray("piazzali")) {
				JsonArray r = e.getAsJsonArray();
				PIAZZALI.add(new Piazzale(r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsInt(), r.get(3).getAsInt(), r.get(4).getAsInt()));
			}
			for (JsonElement e : o.getAsJsonArray("cantieri")) {
				JsonArray r = e.getAsJsonArray();
				CANTIERI.add(new int[] {r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsInt(), r.get(3).getAsInt()});
			}
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: provincia/cave.json", e);
		}
	}

	private static final Derivato<List<Cava>> KEPT = new Derivato<>(Cave::find);

	private Cave() {
	}

	private static List<Cava> find(CityData data, CityIndex index) {
		List<Cava> out = new ArrayList<>();
		for (Area a : data.areas()) {
			JsonArray note = NOTE.get(Math.abs(a.osmRef()));
			if (note == null && (a.kind() != AreaKind.QUARRY || a.shape().areaSquareMetres() < 4000)) {
				continue;
			}
			Polygon2 s = a.shape();
			double cx = (s.minX + s.maxX) / 20.0, cz = (s.minZ + s.maxZ) / 20.0, ax = (s.maxX - s.minX) / 40.0, az = (s.maxZ - s.minZ) / 40.0;
			int dx = Math.abs(CityTerrain.terrainAt(cx + ax, cz) - CityTerrain.terrainAt(cx - ax, cz)), dz = Math.abs(CityTerrain.terrainAt(cx, cz + az) - CityTerrain.terrainAt(cx, cz - az));
			Cava c = new Cava(a.osmRef(), s, note != null && note.get(1).getAsString().equals("marmo"), note == null || note.get(2).getAsInt() == 1, dx * az > dz * ax, new BitSet());
			for (Road r : data.roads()) {
				if (r.kind() != RoadKind.RAIL && r.layer() == 0) {
					double reach = r.widthDm() / 2.0 + PISTA;
					Polyline2 l = r.line();
					if (l.maxX + reach > s.minX && l.minX - reach < s.maxX && l.maxZ + reach > s.minZ && l.minZ - reach < s.maxZ) {
						for (int k = 1; k < l.size(); k++) {
							mark(c, l.x(k - 1), l.z(k - 1), l.x(k), l.z(k), reach);
						}
					}
				}
			}
			for (Building b : data.buildings()) {
				Polygon2 h = b.shape();
				if (h.maxX + CASA > s.minX && h.minX - CASA < s.maxX && h.maxZ + CASA > s.minZ && h.minZ - CASA < s.maxZ) {
					int[] xs = h.ringX(0), zs = h.ringZ(0);
					for (int k = 0, j = xs.length - 1; k < xs.length; j = k++) {
						mark(c, xs[j], zs[j], xs[k], zs[k], CASA);
					}
				}
			}
			out.add(c);
		}
		return List.copyOf(out);
	}

	/** Every column within some tenths of a block from a stretch keeps its slope. */
	private static void mark(Cava c, double ax, double az, double bx, double bz, double reach) {
		int x0 = Math.max(c.shape.minX / 10, (int) Math.floor((Math.min(ax, bx) - reach) / 10)), x1 = Math.min(c.shape.maxX / 10, (int) Math.ceil((Math.max(ax, bx) + reach) / 10));
		int z0 = Math.max(c.shape.minZ / 10, (int) Math.floor((Math.min(az, bz) - reach) / 10)), z1 = Math.min(c.shape.maxZ / 10, (int) Math.ceil((Math.max(az, bz) + reach) / 10));
		for (int z = z0; z <= z1; z++) {
			for (int x = x0; x <= x1; x++) {
				if (Polygon2.segmentDistance(x * 10 + 5, z * 10 + 5, ax, az, bx, bz) <= reach) {
					c.piano.set(c.bit(x, z));
				}
			}
		}
	}

	/** The quarries that reach into a rectangle. */
	public static List<Cava> near(CityData data, int x0, int z0, int x1, int z1) {
		List<Cava> all = KEPT.of(data);
		if (all.isEmpty()) {
			return all;
		}
		List<Cava> out = new ArrayList<>();
		for (Cava c : all) {
			if (c.near(x0, z0, x1, z1)) {
				out.add(c);
			}
		}
		return out;
	}

	/** The quarry a column is in, or null. */
	public static Cava at(CityData data, int x, int z) {
		for (Cava c : KEPT.of(data)) {
			if (c.near(x, z, x, z) && c.shape.containsBlock(x, z)) {
				return c;
			}
		}
		return null;
	}

	/** The ground block of a column of a quarry away from the streets, or {@link Integer#MIN_VALUE}. */
	public static int y(CityData data, int x, int z) {
		Cava c = at(data, x, z);
		return c == null ? Integer.MIN_VALUE : y(c, x, z);
	}

	static int y(Cava c, int x, int z) {
		for (Piazzale p : PIAZZALI) {
			if (x >= p.x0 && x <= p.x1 && z >= p.z0 && z <= p.z1) {
				return p.y;
			}
		}
		return pendio(c, x, z) ? CityTerrain.terrainY(x, z) : piano(x, z);
	}

	/** Whether the slope is there as it was: also everywhere outside the quarry. */
	static boolean pendio(Cava c, int x, int z) {
		return !c.near(x, z, x, z) || Math.floorMod(c.lungoX ? z : x, RAMPE) < RAMPA || c.piano.get(c.bit(x, z)) || c.shape.distanceToEdge(x * 10 + 5, z * 10 + 5) < ORLO;
	}

	/** The floor of the square a column is in: the step under the slope at its middle. */
	private static int piano(int x, int z) {
		int natural = CityTerrain.terrainAt(Math.floorDiv(x, LATO) * LATO + LATO / 2.0, Math.floorDiv(z, LATO) * LATO + LATO / 2.0);
		return Math.floorDiv(natural - ZERO, GRADONE) * GRADONE + ZERO;
	}

	// ------------------------------------------------------------------ what stands there

	private static boolean cantiere(int cx, int cz) {
		for (int[] r : CANTIERI) {
			if (cx * LATO <= r[2] && cx * LATO + LATO > r[0] && cz * LATO <= r[3] && cz * LATO + LATO > r[1]) {
				return true;
			}
		}
		return false;
	}

	/** What stands on the floor of a square, when all of it is one floor. */
	static List<Cosa> cose(Cava c, int cx, int cz) {
		int x0 = cx * LATO, z0 = cz * LATO, h = CityHash.at(cx, cz, 0xCA7A);
		if (!c.marmo || !c.viva || h % 100 >= 46 || cantiere(cx, cz) || !c.shape.containsBlock(x0 + 6, z0 + 6)) {
			return List.of();
		}
		int y = y(c, x0 + 6, z0 + 6);
		for (int z = z0; z < z0 + LATO; z += 1) {
			for (int x = x0; x < x0 + LATO; x += 1) {
				if (!c.shape.containsBlock(x, z) || pendio(c, x, z) || y(c, x, z) != y) {
					return List.of();
				}
			}
		}
		List<Cosa> out = new ArrayList<>();
		int way = h / 100 % 4, kind = h / 400 % 10;
		if (kind < 5) { // the good ones in a row, some of them one on the other
			int n = 2 + h / 4000 % 3;
			for (int k = 0; k < n; k++) {
				int along = 1 + 3 * k, x = way % 2 == 0 ? x0 + along : x0 + 4, z = way % 2 == 0 ? z0 + 4 : z0 + along;
				out.add(new Cosa("blocco_marmo", x, y + 1, z, 0));
				if ((h >> 7 + k & 3) == 0) {
					out.add(new Cosa("blocco_marmo", x, y + 3, z, 0));
				}
			}
		} else if (kind < 8) { // what broke along a crack
			for (int k = 0; k < 4; k++) {
				int g = CityHash.at(cx * 4 + k, cz, 0xCA7B);
				out.add(new Cosa("masso_marmo", x0 + 2 + (k % 2) * 5 + g / 2 % 2, y + 1, z0 + 2 + (k / 2) * 5 + g / 4 % 2, g / 8 % 4));
			}
		} else if (kind == 8) {
			out.add(new Cosa("tubi_cantiere", x0 + 4, y + 1, z0 + 5, way));
			out.add(new Cosa("fusto_olio", x0 + 8, y + 1, z0 + 8, 0));
		} else {
			out.add(new Cosa("faro_cortile", x0 + 1, y + 1, z0 + 1, way));
		}
		return out;
	}

	/** How high the heap of offcuts is over a column, in blocks: in some of the squares, more in the quarries of the grey stone. */
	static int mucchio(Cava c, int x, int z) {
		int cx = Math.floorDiv(x, LATO), cz = Math.floorDiv(z, LATO), h = CityHash.at(cx, cz, 0xCA7A);
		if (h % 100 < 46 && c.marmo || h / 100 % 100 >= (c.marmo ? 7 : 22) || cantiere(cx, cz)) {
			return 0;
		}
		double dx = x + 0.5 - cx * LATO - 6, dz = z + 0.5 - cz * LATO - 6, far = Math.hypot(dx, dz) + 0.5 * Math.sin(3 * Math.atan2(dz, dx) + h);
		int high = 3 + h / 10_000 % 3;
		return Math.max(0, (int) Math.round(high - far * high / 5.4));
	}
}
