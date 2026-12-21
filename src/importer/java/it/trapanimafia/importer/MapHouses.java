package it.trapanimafia.importer;

import com.google.gson.stream.JsonReader;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.LandMask;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The houses OpenStreetMap has not: Casa Santa, Paceco, Valderice, Nubia, the villages, from the volumetric units of the
 * 1:2000 technical map of the Region (CART_2000, CC BY 4.0, see docs/CITY_DATA_SOURCES.md). A unit is a part of a house
 * with eaves of its own: it becomes a building of its own, with its height; a stairwell, a lean-to or a room with no side
 * of its own in the open joins the house it leans on. Each house gets its door on a free side, towards the nearest street.
 * What OSM has already, what stands on a carriageway or in the water is left out.
 * <p>
 * The map has no sheet of the town of Trapani, and OSM leaves whole quarters of it empty: there the outlines are those Microsoft
 * has recognised on aerial pictures (GlobalMLBuildingFootprints), only where the laser, if it has been there, sees a house.
 */
final class MapHouses {
	/** A unit smaller than this is a piece of the house beside it, in square metres. */
	private static final int SMALL = 30;
	/** A shed that stands alone is at least so big. */
	private static final int SHED = 9;
	/** Part of a unit OSM may already have, or a carriageway may take, before it is left out. */
	private static final double COVERED = 0.3, ON_ROAD = 0.25;
	/** A door for so many metres of front, in the long blocks of flats. */
	private static final double STAIRCASE = 18;

	/** A door with the seed of its lot, in decimetres, and its column. */
	record Door(double seedX, double seedZ, int x, int z) {
	}

	private static final class Unit {
		final long ref;
		final String code;
		final double height;
		Polygon2 shape;
		final List<int[]> cells = new ArrayList<>();
		boolean gone;

		Unit(long ref, String code, double height, Polygon2 shape) {
			this.ref = ref;
			this.code = code;
			this.height = height;
			this.shape = shape;
		}
	}

	private final LandMask land;
	private final int minX, minZ, cols, rows;
	/** What stands on the ground: the buildings of OSM and the units taken. */
	private final BitSet built;
	private final BitSet carriageway;
	/** The graveyards: the chapels of the dead are not houses. */
	private final BitSet graves;
	private final Map<Long, List<int[]>> roadCells = new HashMap<>();
	private final List<Road> roads;
	private final Map<Integer, Unit> owner = new HashMap<>();
	/** The doors of the houses added, by their index among the buildings. */
	final Map<Integer, List<Door>> doors = new HashMap<>();
	int added, merged, alreadyMapped, onRoads, inWater, recognised, notThere;
	private final HeightGrid heights;
	/** The heights of the technical map, when there is no survey; null otherwise. */
	HeightGrid drawn;
	/** The outlines already in the data, by cells of {@link #CELL} blocks: what a recognised outline must not cover. */
	private final Map<Long, List<Polygon2>> outlines = new HashMap<>();

	MapHouses(LandMask land, List<Road> roads, List<it.trapanimafia.world.city.CityFeatures.Area> areas, HeightGrid heights, int minX, int minZ, int maxX, int maxZ) {
		this.land = land;
		this.heights = heights;
		this.roads = roads;
		this.minX = minX;
		this.minZ = minZ;
		this.cols = maxX - minX + 1;
		this.rows = maxZ - minZ + 1;
		this.built = new BitSet(cols * rows);
		this.carriageway = new BitSet(cols * rows);
		this.graves = new BitSet(cols * rows);
		for (it.trapanimafia.world.city.CityFeatures.Area a : areas) {
			if (a.kind() == CityEnums.AreaKind.CEMETERY) {
				cells(a.shape(), (x, z) -> set(graves, x, z));
			}
		}
		for (int r = 0; r < roads.size(); r++) {
			Road road = roads.get(r);
			if (road.kind() == RoadKind.RAIL || road.kind() == RoadKind.PIER || road.kind() == RoadKind.BREAKWATER) {
				continue;
			}
			for (int s = 1; s < road.line().size(); s++) {
				int x0 = road.line().x(s - 1) / 10, z0 = road.line().z(s - 1) / 10, x1 = road.line().x(s) / 10, z1 = road.line().z(s) / 10;
				int half = road.kind().carriesCars() && road.kind() != RoadKind.TRACK ? road.widthDm() / 2 : 0;
				for (int cx = Math.floorDiv(Math.min(x0, x1) - 8, CELL); cx <= Math.floorDiv(Math.max(x0, x1) + 8, CELL); cx++) {
					for (int cz = Math.floorDiv(Math.min(z0, z1) - 8, CELL); cz <= Math.floorDiv(Math.max(z0, z1) + 8, CELL); cz++) {
						roadCells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(new int[] {r, s});
					}
				}
				if (half > 0) {
					int reach = half / 10 + 1;
					for (int z = Math.min(z0, z1) - reach; z <= Math.max(z0, z1) + reach; z++) {
						for (int x = Math.min(x0, x1) - reach; x <= Math.max(x0, x1) + reach; x++) {
							if (Polygon2.segmentDistance(x * 10.0 + 5, z * 10.0 + 5, road.line().x(s - 1), road.line().z(s - 1), road.line().x(s), road.line().z(s)) <= half) {
								set(carriageway, x, z);
							}
						}
					}
				}
			}
		}
	}

	private static final int CELL = 32;

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
	}

	private void set(BitSet bits, int x, int z) {
		if (x >= minX && z >= minZ && x < minX + cols && z < minZ + rows) {
			bits.set((z - minZ) * cols + x - minX);
		}
	}

	private boolean get(BitSet bits, int x, int z) {
		return x >= minX && z >= minZ && x < minX + cols && z < minZ + rows && bits.get((z - minZ) * cols + x - minX);
	}

	interface Cell {
		void at(int x, int z);
	}

	/** The block columns whose middle is inside a polygon. */
	static void cells(Polygon2 p, Cell cell) {
		double[][] holder = {new double[32]};
		for (int z = Math.floorDiv(p.minZ, 10); z <= Math.floorDiv(p.maxZ, 10); z++) {
			int n = p.crossings(z * 10.0 + 5, holder);
			for (int k = 0; k + 1 < n; k += 2) {
				for (int x = (int) Math.ceil((holder[0][k] - 5) / 10); x * 10.0 + 5 < holder[0][k + 1]; x++) {
					cell.at(x, z);
				}
			}
		}
	}

	/** The buildings of OSM and after them the houses of the map it has not. */
	List<Building> add(List<Building> osm, Path map, java.util.function.BiPredicate<Double, Double> comune) throws IOException {
		List<Building> out = new ArrayList<>(osm);
		for (Building b : osm) {
			cells(b.shape(), (x, z) -> set(built, x, z));
		}
		List<Unit> units = read(map);
		if (heights == null) { // a square of the province: the heights of the map are all there is, for the houses OSM has too
			byte[] eaves = new byte[cols * rows];
			for (Unit u : units) {
				int v = Math.clamp((int) Math.round(u.height * 4) + 1, 1, 255);
				cells(u.shape, (x, z) -> {
					if (x >= minX && z >= minZ && x < minX + cols && z < minZ + rows) {
						int i = (z - minZ) * cols + x - minX;
						eaves[i] = (byte) Math.max(eaves[i] & 0xFF, v);
					}
				});
			}
			drawn = HeightGrid.drawn(minX, minZ, cols, rows, eaves);
		}
		units.removeIf(u -> !free(u));
		// the great ones first: where two units overlap the house wins over its canopy
		units.sort(Comparator.comparingInt((Unit u) -> -u.cells.size()).thenComparingLong(u -> u.ref));
		for (Unit u : units) {
			u.cells.removeIf(c -> get(built, c[0], c[1]));
			for (int[] c : u.cells) {
				set(built, c[0], c[1]);
				owner.put((c[1] - minZ) * cols + c[0] - minX, u);
			}
		}
		for (int k = units.size() - 1; k >= 0; k--) {
			Unit u = units.get(k);
			boolean little = u.cells.size() < SMALL;
			if (little || !open(u)) {
				Unit host = neighbour(u);
				if (host != null) {
					host.shape = union(host.shape, u.shape);
					host.cells.addAll(u.cells);
					for (int[] c : u.cells) {
						owner.put((c[1] - minZ) * cols + c[0] - minX, host);
					}
					u.gone = true;
					merged++;
				} else if (u.cells.size() < SHED) {
					u.gone = true;
				}
			}
		}
		for (Unit u : units) {
			if (u.gone || u.cells.isEmpty()) {
				continue;
			}
			List<Door> found = doors(u);
			if (found.isEmpty()) {
				continue; // a courtyard filled by a room: nobody would ever see it nor go in
			}
			double[] c = u.shape.centroid();
			int height = Math.max(3, (int) Math.round(u.height));
			BuildingKind kind = inGraveyard(u) ? BuildingKind.CHAPEL : kind(u);
			doors.put(out.size(), found);
			out.add(new Building(Building.MAP_REF + u.ref, kind, u.shape, height, 1, RoofShape.FLAT, HeightSource.MAP, -1, -1, -1, Landmark.NONE,
					comune.test(c[0], c[1]) ? CityEnums.FLAG_IN_COMUNE : 0, List.of()));
			added++;
		}
		return out;
	}

	/** An outline recognised on a picture: how big it is at least, and how much of it the laser has to see standing. */
	private static final int RECOGNISED = 25;
	private static final double STANDING = 0.45;
	/** From so many square metres on an outline is a block of houses, with a lot for each of them along its streets. */
	private static final int BLOCK = 150;

	/** The houses of Microsoft's outlines, after all the others. */
	void recognise(List<Building> all, Path footprints, java.util.function.BiPredicate<Double, Double> comune) throws IOException {
		try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(
				new java.util.zip.GZIPInputStream(Files.newInputStream(footprints)), java.nio.charset.StandardCharsets.UTF_8))) {
			recognise(all, in.lines().toList(), comune);
		}
	}

	/** The same from the outlines themselves, one a line. */
	void recognise(List<Building> all, List<String> footprints, java.util.function.BiPredicate<Double, Double> comune) throws IOException {
		List<Unit> units = new ArrayList<>();
		for (String line : footprints) {
			Unit u = footprint(new JsonReader(new java.io.StringReader(line)));
			if (u != null) {
				units.add(u);
			}
		}
		units.removeIf(u -> !free(u) || u.cells.size() < RECOGNISED || inGraveyard(u) || !standing(u));
		recognised += take(all, units, RECOGNISED, comune);
	}

	/** The houses of the country as the map 1:10.000 draws them (a square of the province), with what each of them is: before the outlines recognised on a picture. */
	void draw(List<Building> all, List<Campagna.Outline> outlines) {
		List<Unit> units = new ArrayList<>();
		for (Campagna.Outline o : outlines) {
			Polygon2 p = o.shape();
			if (p.minX / 10 < minX + 2 || p.minZ / 10 < minZ + 2 || p.maxX / 10 > minX + cols - 3 || p.maxZ / 10 > minZ + rows - 3) {
				continue;
			}
			double[] c = p.centroid();
			units.add(new Unit(Building.DRAWN_REF + (Math.round(c[0] / 5) + 200_000) * 1_000_000 + Math.round(c[1] / 5) + 200_000, o.code(), 0, p));
		}
		units.removeIf(u -> !free(u) || u.cells.size() < SHED || inGraveyard(u));
		drawnHouses = take(all, units, SHED, (x, z) -> true);
	}

	int drawnHouses;
	/** How many of the buildings are in {@link #outlines} already. */
	private int indexed;

	/** Puts the units that are still free among the buildings, the great ones first, and finds them a door. @return how many */
	private int take(List<Building> all, List<Unit> units, int least, java.util.function.BiPredicate<Double, Double> comune) {
		int taken = 0;
		waiting.clear();
		for (; indexed < all.size(); indexed++) {
			index(all.get(indexed).shape());
		}
		units.sort(Comparator.comparingInt((Unit u) -> -u.cells.size()).thenComparingLong(u -> u.ref));
		for (Unit u : units) {
			int before = u.cells.size();
			u.cells.removeIf(c -> get(built, c[0], c[1]));
			if (u.cells.size() < least) {
				continue;
			}
			if (u.cells.size() < before) {
				Polygon2 rest = without(u.shape);
				if (rest == null) {
					continue;
				}
				u.shape = rest;
				u.cells.clear();
				cells(rest, (x, z) -> u.cells.add(new int[] {x, z}));
				u.cells.removeIf(c -> get(built, c[0], c[1]));
				if (u.cells.size() < least) {
					continue;
				}
			}
			for (int[] c : u.cells) {
				set(built, c[0], c[1]);
			}
			index(u.shape);
			indexed++;
			u.gone = false;
			taken++;
			double[] c = u.shape.centroid();
			BuildingKind kind = drawn(u);
			int high = switch (kind) {
				case RUINS -> 3;
				case ROOF, GREENHOUSE, SHED -> 4;
				case FARM -> 5;
				case SILO, CHURCH -> 9;
				default -> 7;
			};
			all.add(new Building(u.ref, kind, u.shape, high, high < 7 ? 1 : 2, RoofShape.FLAT,
					HeightSource.ESTIMATED, -1, -1, -1, Landmark.NONE, comune.test(c[0], c[1]) ? CityEnums.FLAG_IN_COMUNE : 0, List.of()));
			waiting.put(all.size() - 1, u);
		}
		// the doors once every house stands: a side free today may have a neighbour tomorrow
		for (Map.Entry<Integer, Unit> e : waiting.entrySet()) {
			Unit u = e.getValue();
			if (u.cells.size() < BLOCK || !onNamedStreet(u)) {
				List<Door> found = doors(u);
				if (!found.isEmpty()) {
					doors.put(e.getKey(), found);
				}
			}
		}
		return taken;
	}

	/** What an outline without a height is: by the code of the map 1:10.000, by its size when it was recognised on a picture. */
	private static BuildingKind drawn(Unit u) {
		int area = u.cells.size();
		return switch (u.code) {
			case "B002" -> area < 90 ? BuildingKind.SHED : BuildingKind.INDUSTRIAL;
			case "B003" -> area >= 60 ? BuildingKind.CHURCH : BuildingKind.CHAPEL;
			case "B004" -> area < 40 ? BuildingKind.SHED : BuildingKind.CONSTRUCTION;
			case "B005" -> BuildingKind.RUINS;
			case "B006" -> BuildingKind.SHED;
			case "B007" -> BuildingKind.ROOF;
			case "B009" -> BuildingKind.SERVICE;
			case "B010" -> BuildingKind.GREENHOUSE;
			case "B011" -> BuildingKind.FARM;
			case "B021" -> area < 180 ? BuildingKind.SILO : BuildingKind.SERVICE;
			default -> area < SMALL + 10 ? BuildingKind.SHED : BuildingKind.GENERIC;
		};
	}

	private final Map<Integer, Unit> waiting = new java.util.TreeMap<>();

	private void index(Polygon2 p) {
		for (int cx = Math.floorDiv(p.minX / 10, CELL); cx <= Math.floorDiv(p.maxX / 10, CELL); cx++) {
			for (int cz = Math.floorDiv(p.minZ / 10, CELL); cz <= Math.floorDiv(p.maxZ / 10, CELL); cz++) {
				outlines.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(p);
			}
		}
	}

	/** An outline without what is in the data already. */
	private Polygon2 without(Polygon2 p) {
		Area rest = new Area(path(p));
		java.util.Set<Polygon2> near = new java.util.LinkedHashSet<>();
		for (int cx = Math.floorDiv(p.minX / 10, CELL); cx <= Math.floorDiv(p.maxX / 10, CELL); cx++) {
			for (int cz = Math.floorDiv(p.minZ / 10, CELL); cz <= Math.floorDiv(p.maxZ / 10, CELL); cz++) {
				near.addAll(outlines.getOrDefault(key(cx, cz), List.of()));
			}
		}
		for (Polygon2 other : near) {
			if (other.maxX >= p.minX && other.minX <= p.maxX && other.maxZ >= p.minZ && other.minZ <= p.maxZ) {
				rest.subtract(new Area(path(other)));
			}
		}
		return polygon(rest);
	}

	/** Whether the laser sees a house there, where it has been: the pictures are ten years younger, and sometimes wrong. */
	private boolean standing(Unit u) {
		int seen = 0, high = 0;
		for (int[] c : u.cells) {
			float h = heights == null ? Float.NaN : heights.laser(c[0], c[1]);
			seen += Float.isNaN(h) ? 0 : 1;
			high += h > 2.2f ? 1 : 0;
		}
		if (seen > u.cells.size() * 0.6 && high < seen * STANDING) {
			notThere++;
			return false;
		}
		return true;
	}

	private boolean inGraveyard(Unit u) {
		int in = 0;
		for (int[] c : u.cells) {
			in += get(graves, c[0], c[1]) ? 1 : 0;
		}
		return in * 4 > u.cells.size();
	}

	private boolean onNamedStreet(Unit u) {
		for (int[] c : u.cells) {
			double[] road = nearestRoad(c[0] * 10.0 + 5, c[1] * 10.0 + 5);
			if (road != null && road[1] < 70 && roads.get((int) road[0]).name() >= 0) {
				return true;
			}
		}
		return false;
	}

	/** A line of Microsoft's file: a polygon in degrees. */
	private Unit footprint(JsonReader in) throws IOException {
		List<int[]> xs = new ArrayList<>(), zs = new ArrayList<>();
		in.beginObject();
		while (in.hasNext()) {
			if (!in.nextName().equals("geometry")) {
				in.skipValue();
				continue;
			}
			in.beginObject();
			while (in.hasNext()) {
				if (!in.nextName().equals("coordinates")) {
					in.skipValue();
					continue;
				}
				in.beginArray();
				while (in.hasNext()) {
					List<int[]> points = new ArrayList<>();
					in.beginArray();
					while (in.hasNext()) {
						in.beginArray();
						if (in.peek() != com.google.gson.stream.JsonToken.NUMBER) {
							return null; // a polygon of more than one part: there are none here
						}
						double lon = in.nextDouble(), lat = in.nextDouble();
						in.endArray();
						double[] at = TrapaniGrid.toBlock(lat, lon);
						points.add(new int[] {(int) Math.round(at[0] * 10), (int) Math.round(at[1] * 10)});
					}
					in.endArray();
					addRing(points, xs, zs);
				}
				in.endArray();
			}
			in.endObject();
		}
		in.endObject();
		if (xs.isEmpty()) {
			return null;
		}
		Polygon2 p = new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
		if (p.minX / 10 < minX + 2 || p.minZ / 10 < minZ + 2 || p.maxX / 10 > minX + cols - 3 || p.maxZ / 10 > minZ + rows - 3) {
			return null;
		}
		double[] c = p.centroid();
		long ref = Building.RECOGNISED_REF + (Math.round(c[0] / 5) + 100_000) * 1_000_000 + Math.round(c[1] / 5) + 100_000;
		return new Unit(ref, "", 0, p);
	}

	private static BuildingKind kind(Unit u) {
		int area = u.cells.size();
		return switch (u.code) {
			case "B002" -> BuildingKind.INDUSTRIAL;
			case "B003" -> area >= 60 ? BuildingKind.CHURCH : BuildingKind.CHAPEL;
			case "B006" -> BuildingKind.SHED;
			case "B009" -> BuildingKind.SERVICE;
			case "B010" -> BuildingKind.GREENHOUSE;
			case "B011" -> BuildingKind.FARM;
			case "B021" -> area < 180 ? BuildingKind.SILO : BuildingKind.SERVICE;
			default -> area < SMALL || u.height < 2.6 ? BuildingKind.SHED : u.height >= 9.5 && area >= 140 ? BuildingKind.APARTMENTS
					: u.height < 9.5 && area < 220 ? BuildingKind.HOUSE : BuildingKind.RESIDENTIAL;
		};
	}

	private boolean free(Unit u) {
		cells(u.shape, (x, z) -> u.cells.add(new int[] {x, z}));
		if (u.cells.isEmpty()) {
			return false;
		}
		int mapped = 0, road = 0, dry = 0;
		for (int[] c : u.cells) {
			mapped += get(built, c[0], c[1]) ? 1 : 0;
			road += get(carriageway, c[0], c[1]) ? 1 : 0;
			dry += land.isLand(c[0], c[1]) ? 1 : 0;
		}
		int n = u.cells.size();
		if (dry < n) {
			inWater++;
			return false;
		}
		if (mapped > n * COVERED) {
			alreadyMapped++;
			return false;
		}
		if (road > n * ON_ROAD) {
			onRoads++;
			return false;
		}
		return true;
	}

	private static final int[][] SIDES = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

	/** Whether a unit has a side of its own in the open, wide enough for a door. */
	private boolean open(Unit u) {
		for (int[] c : u.cells) {
			for (int[] d : SIDES) {
				if (clear(c[0] + d[0], c[1] + d[1])) {
					return true;
				}
			}
		}
		return false;
	}

	/** Ground one can stand on before a door. */
	private boolean clear(int x, int z) {
		return !get(built, x, z) && land.isLand(x, z);
	}

	/** The unit that shares the longest wall with this one, or null. */
	private Unit neighbour(Unit u) {
		Map<Unit, Integer> touch = new HashMap<>();
		for (int[] c : u.cells) {
			for (int[] d : SIDES) {
				Unit other = owner.get((c[1] + d[1] - minZ) * cols + c[0] + d[0] - minX);
				if (other != null && other != u && !other.gone) {
					touch.merge(other, 1, Integer::sum);
				}
			}
		}
		Unit best = null;
		for (Map.Entry<Unit, Integer> e : touch.entrySet()) {
			if (e.getValue() >= 2 && (best == null || e.getValue() > touch.get(best) || e.getValue().equals(touch.get(best)) && e.getKey().ref < best.ref)) {
				best = e.getKey();
			}
		}
		return best;
	}

	/** {road, distance of its edge in decimetres, the nearest point x, z} of the nearest way, or null within two hundred metres. */
	private double[] nearestRoad(double px, double pz) {
		int cx = Math.floorDiv((int) Math.floor(px / 10), CELL), cz = Math.floorDiv((int) Math.floor(pz / 10), CELL);
		double[] best = null;
		for (int r = 0; r <= 6 && (best == null || r * CELL * 10.0 - CELL * 10.0 < best[1]); r++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					for (int[] seg : roadCells.getOrDefault(key(cx + dx, cz + dz), List.of())) {
						Road road = roads.get(seg[0]);
						double ax = road.line().x(seg[1] - 1), az = road.line().z(seg[1] - 1), bx = road.line().x(seg[1]), bz = road.line().z(seg[1]);
						double vx = bx - ax, vz = bz - az, l2 = vx * vx + vz * vz, t = l2 == 0 ? 0 : Math.clamp(((px - ax) * vx + (pz - az) * vz) / l2, 0, 1);
						double qx = ax + t * vx, qz = az + t * vz, d = Math.hypot(qx - px, qz - pz) - road.widthDm() / 2.0;
						if (best == null || d < best[1]) {
							best = new double[] {seg[0], d, qx, qz};
						}
					}
				}
			}
		}
		return best;
	}

	/** A column of a house with a free side, and how good a place for its door it is: the lower the better. */
	private record Place(int x, int z, int side, double score) {
	}

	/**
	 * The doors of a house: on a free side, where one walks out towards the nearest way without meeting a wall, in the middle
	 * of its front; a long block of flats has one for every staircase.
	 */
	private List<Door> doors(Unit u) {
		List<Place> places = new ArrayList<>();
		for (int[] c : u.cells) {
			int free = 0;
			for (int[] d : SIDES) {
				free += clear(c[0] + d[0], c[1] + d[1]) ? 1 : 0;
			}
			for (int s = 0; s < 4 && free > 0; s++) {
				int ox = c[0] + SIDES[s][0], oz = c[1] + SIDES[s][1];
				if (!clear(ox, oz)) {
					continue;
				}
				double score = free > 1 ? 25 : 0; // not on a corner
				score += clear(ox + SIDES[s][0], oz + SIDES[s][1]) ? 0 : 80;
				double px = ox * 10.0 + 5, pz = oz * 10.0 + 5;
				double[] road = nearestRoad(px, pz);
				if (road == null) {
					score += 4000;
				} else {
					score += Math.max(0, road[1]);
					double vx = road[2] - px, vz = road[3] - pz, l = Math.hypot(vx, vz);
					if (vx * SIDES[s][0] + vz * SIDES[s][1] < 0) {
						score += 60; // the door turns its back on the street
					}
					for (double k = 10; k < l; k += 10) {
						if (get(built, (int) Math.floor((px + vx * k / l) / 10), (int) Math.floor((pz + vz * k / l) / 10))) {
							score += 1500;
							break;
						}
					}
				}
				places.add(new Place(c[0], c[1], s, score));
			}
		}
		if (places.isEmpty()) {
			return List.of();
		}
		Place best = places.stream().min(Comparator.comparingDouble(Place::score)).orElseThrow();
		// the front it is on: the places on the same side one after the other along it, with a step aside where it runs askew
		Map<Integer, Place> front = new HashMap<>();
		boolean alongX = SIDES[best.side][0] == 0;
		for (Place p : places) {
			if (p.side == best.side) {
				front.merge(alongX ? p.x : p.z, p, (a, b) -> Math.abs(across(a, alongX) - across(best, alongX)) <= Math.abs(across(b, alongX) - across(best, alongX)) ? a : b);
			}
		}
		int at = alongX ? best.x : best.z, from = at, to = at;
		while (front.containsKey(from - 1) && Math.abs(across(front.get(from - 1), alongX) - across(front.get(from), alongX)) <= 1) {
			from--;
		}
		while (front.containsKey(to + 1) && Math.abs(across(front.get(to + 1), alongX) - across(front.get(to), alongX)) <= 1) {
			to++;
		}
		int length = to - from + 1, count = kind(u) == BuildingKind.APARTMENTS ? Math.max(1, (int) Math.round(length / STAIRCASE)) : 1;
		List<Door> out = new ArrayList<>();
		for (int k = 0; k < count; k++) {
			int want = from + (int) Math.floor((k + 0.5) * length / count);
			Place place = null;
			for (int off = 0; off <= length && place == null; off++) {
				for (int sign = -1; sign <= 1 && place == null; sign += 2) {
					Place p = want + sign * off >= from && want + sign * off <= to ? front.get(want + sign * off) : null;
					if (p != null && (p.score <= best.score + 45 || off > length / 2)) {
						place = p;
					}
				}
			}
			if (place == null) {
				place = best;
			}
			double dx = place.x * 10.0 + 5, dz = place.z * 10.0 + 5;
			double sx = dx - SIDES[best.side][0] * 25, sz = dz - SIDES[best.side][1] * 25;
			out.add(u.shape.contains(sx, sz) ? new Door(sx, sz, place.x, place.z) : new Door(dx, dz, place.x, place.z));
		}
		return out;
	}

	/** Where a place is across a front that runs along x, or along z. */
	private static int across(Place p, boolean alongX) {
		return alongX ? p.z : p.x;
	}

	// ------------------------------------------------------------------ the map

	/** The units of the file that can be houses, inside the region, in decimetres of the grid. */
	private List<Unit> read(Path map) throws IOException {
		List<Unit> out = new ArrayList<>();
		java.io.InputStream raw = Files.newInputStream(map);
		try (JsonReader in = new JsonReader(new java.io.InputStreamReader(map.toString().endsWith(".gz") ? new java.util.zip.GZIPInputStream(raw) : raw, java.nio.charset.StandardCharsets.UTF_8))) {
			in.beginArray();
			while (in.hasNext()) {
				Unit u = unit(in);
				if (u != null) {
					out.add(u);
				}
			}
			in.endArray();
		}
		return out;
	}

	private Unit unit(JsonReader in) throws IOException {
		long ref = 0;
		String code = "";
		double ground = 0, eaves = 0;
		Polygon2 shape = null;
		in.beginObject();
		while (in.hasNext()) {
			switch (in.nextName()) {
				case "attributes" -> {
					in.beginObject();
					while (in.hasNext()) {
						switch (in.nextName()) {
							case "OBJECTID" -> ref = in.nextLong();
							case "codice" -> code = in.nextString();
							case "quotaterra" -> ground = in.nextDouble();
							case "quotagrond" -> eaves = in.nextDouble();
							default -> in.skipValue();
						}
					}
					in.endObject();
				}
				case "geometry" -> shape = rings(in);
				default -> in.skipValue();
			}
		}
		in.endObject();
		double height = eaves - ground;
		boolean house = switch (code) {
			case "B001", "B002", "B003", "B006", "B009", "B011", "B021" -> true;
			default -> false;
		};
		if (!house || shape == null || height < 1.8 || height > 60 || shape.maxX / 10 < minX || shape.maxZ / 10 < minZ || shape.minX / 10 >= minX + cols
				|| shape.minZ / 10 >= minZ + rows) {
			return null;
		}
		return new Unit(ref, code, height, shape);
	}

	private static Polygon2 rings(JsonReader in) throws IOException {
		List<int[]> xs = new ArrayList<>(), zs = new ArrayList<>();
		in.beginObject();
		while (in.hasNext()) {
			if (!in.nextName().equals("rings")) {
				in.skipValue();
				continue;
			}
			in.beginArray();
			while (in.hasNext()) {
				List<int[]> points = new ArrayList<>();
				in.beginArray();
				while (in.hasNext()) {
					in.beginArray();
					int x = (int) Math.round((in.nextDouble() - TrapaniGrid.ORIGIN_EASTING) * 10);
					int z = (int) Math.round((TrapaniGrid.ORIGIN_NORTHING - in.nextDouble()) * 10);
					while (in.hasNext()) {
						in.skipValue();
					}
					in.endArray();
					points.add(new int[] {x, z});
				}
				in.endArray();
				addRing(points, xs, zs);
			}
			in.endArray();
		}
		in.endObject();
		return xs.isEmpty() ? null : new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
	}

	/** Adds a ring without the points that repeat themselves; nothing when less than a square metre is left of it. */
	private static void addRing(List<int[]> points, List<int[]> xs, List<int[]> zs) {
		List<int[]> clean = new ArrayList<>();
		for (int[] p : points) {
			if (clean.isEmpty() || clean.getLast()[0] != p[0] || clean.getLast()[1] != p[1]) {
				clean.add(p);
			}
		}
		while (clean.size() > 1 && clean.getLast()[0] == clean.getFirst()[0] && clean.getLast()[1] == clean.getFirst()[1]) {
			clean.removeLast();
		}
		if (clean.size() < 3) {
			return;
		}
		int[] x = new int[clean.size()], z = new int[clean.size()];
		double area = 0;
		for (int i = 0; i < x.length; i++) {
			x[i] = clean.get(i)[0];
			z[i] = clean.get(i)[1];
			int[] next = clean.get((i + 1) % clean.size());
			area += (double) x[i] * next[1] - (double) next[0] * z[i];
		}
		if (Math.abs(area) / 2 >= 100) {
			xs.add(x);
			zs.add(z);
		}
	}

	/** The two outlines in one. */
	static Polygon2 union(Polygon2 a, Polygon2 b) {
		Area all = new Area(path(a));
		all.add(new Area(path(b)));
		Polygon2 out = polygon(all);
		return out == null ? a : out;
	}

	static Path2D path(Polygon2 p) {
		Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
		for (int r = 0; r < p.ringCount(); r++) {
			int[] x = p.ringX(r), z = p.ringZ(r);
			path.moveTo(x[0], z[0]);
			for (int i = 1; i < x.length; i++) {
				path.lineTo(x[i], z[i]);
			}
			path.closePath();
		}
		return path;
	}

	/** An area as a polygon of the data, its greatest ring first; null when nothing is left. */
	static Polygon2 polygon(Area area) {
		List<int[]> xs = new ArrayList<>(), zs = new ArrayList<>();
		List<int[]> points = new ArrayList<>();
		double[] c = new double[6];
		for (PathIterator i = area.getPathIterator(null, 0.5); !i.isDone(); i.next()) {
			int type = i.currentSegment(c);
			if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_CLOSE) {
				addRing(points, xs, zs);
				points = new ArrayList<>();
			}
			if (type != PathIterator.SEG_CLOSE) {
				points.add(new int[] {(int) Math.round(c[0]), (int) Math.round(c[1])});
			}
		}
		addRing(points, xs, zs);
		if (xs.isEmpty()) {
			return null;
		}
		Polygon2 all = new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
		int outer = 0;
		for (int r = 1; r < all.ringCount(); r++) {
			if (Math.abs(all.ringSignedArea(r)) > Math.abs(all.ringSignedArea(outer))) {
				outer = r;
			}
		}
		java.util.Collections.swap(xs, 0, outer);
		java.util.Collections.swap(zs, 0, outer);
		return new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
	}
}
