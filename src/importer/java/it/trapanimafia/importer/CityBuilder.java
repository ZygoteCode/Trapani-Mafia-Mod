package it.trapanimafia.importer;

import it.trapanimafia.importer.OsmCollector.OsmElement;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Converts the collected OSM elements into the city model of the mod.
 * Every heuristic used here is documented in docs/CITY_GENERATION.md and counted in the coverage report.
 */
final class CityBuilder {
	/** Margin around the comune boundary that is still generated (neighbouring comuni, flagged as outside). */
	static final int REGION_MARGIN = 800;
	/** Blocks per storey used for interiors and level-based heights (1 slab + 3 air). */
	static final int STOREY = 4;

	private final OsmCollector osm;
	private final Map<String, Integer> stringIndex = new LinkedHashMap<>();
	final Stats stats = new Stats();

	private Polygon2 comune;
	private int regionMinX, regionMinZ, regionMaxX, regionMaxZ;
	private double[] historicLimitZ = new double[0];
	private double[] historicLimitX = new double[0];

	/** What the surveys have measured, and the technical map with the houses OSM has not; null when they have not been fetched. */
	private final HeightGrid heights;
	private final java.nio.file.Path map, footprints;
	/** The buildings of OSM whose roof it tells, and the sheds of the port and of the industrial estates, by their reference. */
	private final java.util.Set<Long> toldRoofs = new java.util.HashSet<>(), sheds = new java.util.HashSet<>();

	CityBuilder(OsmCollector osm, HeightGrid heights, java.nio.file.Path map, java.nio.file.Path footprints) {
		this.osm = osm;
		this.footprints = footprints;
		this.heights = heights;
		this.map = map;
	}

	/** A square of the province (RiquadriImporter) instead of the city: its corners, the outlines Microsoft has recognised in it. */
	private int[] square;
	private List<String> recognised = List.of();
	/** The heights of the technical map in the square. */
	private HeightGrid eaves;
	/** What the map 1:10.000 says of the country; empty for the city. */
	private Campagna country = new Campagna();

	static CityBuilder square(OsmCollector osm, int x0, int z0, int x1, int z1, java.nio.file.Path map, Campagna country, List<String> recognised) {
		CityBuilder b = new CityBuilder(osm, null, map, null);
		b.country = country;
		b.square = new int[] {x0, z0, x1, z1};
		b.recognised = recognised;
		return b;
	}

	/** Collected statistics for the coverage report. */
	static final class Stats {
		final Map<String, Integer> buildingKinds = new java.util.TreeMap<>();
		final Map<String, Integer> heightSources = new java.util.TreeMap<>();
		final Map<String, Integer> roadKinds = new java.util.TreeMap<>();
		final Map<String, Double> roadLengthByKind = new java.util.TreeMap<>();
		final Map<String, Integer> areaKinds = new java.util.TreeMap<>();
		final Map<String, Integer> poiKinds = new java.util.TreeMap<>();
		final Map<String, Integer> barrierKinds = new java.util.TreeMap<>();
		final Map<String, Double> streetLengths = new java.util.TreeMap<>();
		final List<String> landmarks = new ArrayList<>();
		final List<String> warnings = new ArrayList<>();
		int buildingsSkippedIncomplete, buildingsSkippedOutside, buildingRelations, buildingRelationRingFailures;
		int roadsSkipped, areasSkipped, addressesAssigned, addressNodes, buildingsWithAddress;
		int lotsCreated, buildingsSplit, syntheticNumbers;
		int buildingsInComune, buildingsHistoric, poisInComune, roadsInComune;
		int busLines, busStops;
		int trees, treeRows;
		int mapHouses, drawnHouses, recognised, courtyards;
		double courtyardArea;
		final Map<CityEnums.Epoch, Integer> epochs = new java.util.TreeMap<>();
		double buildingFootprintArea;
		double comuneArea, generatedComuneArea;
		int comuneRings, comuneUnclosed;
		final List<String> comuneParts = new ArrayList<>();
		long landCells, seaCells;
		int seaComponents, landComponents, contestedComponents, coastSegments;
		String historicLimitSource = "";
	}

	CityData build() throws java.io.IOException {
		if (square == null) {
			buildComune();
			computeRegion();
		} else {
			regionMinX = square[0];
			regionMinZ = square[1];
			regionMaxX = square[2];
			regionMaxZ = square[3];
		}
		CoastlineRasterizer.Result coast = buildCoastline();
		if (square == null) {
			computeHistoricLimit();
		}

		List<Building> buildings = buildBuildings();
		List<Road> roads = buildRoads();
		List<Area> areas = buildAreas();
		Foci mouths = new Foci();
		CoastlineRasterizer.Result coastline = square == null ? coast : new CoastlineRasterizer.Result(mouths.open(coast.mask(), areas, regionMinX, regionMinZ, regionMaxX, regionMaxZ), coast.seaCells(), coast.landCells(),
				coast.seaComponents(), coast.landComponents(), coast.contestedComponents());
		if (mouths.opened > 0) {
			System.out.printf("Foci e porti canale: %,d colonne di fiume diventano mare%n", mouths.opened);
		}
		List<Barrier> barriers = buildBarriers();
		MapHouses houses = new MapHouses(coastline.mask(), roads, areas, heights, regionMinX, regionMinZ, regionMaxX, regionMaxZ);
		if (map != null) {
			buildings = houses.add(buildings, map, this::inComune);
			stats.mapHouses = houses.added;
			System.out.printf("Case della carta 1:2000: %,d aggiunte, %,d pezzi uniti alla casa accanto, %,d unità già in OSM, %,d sulla strada, %,d in acqua%n",
					houses.added, houses.merged, houses.alreadyMapped, houses.onRoads, houses.inWater);
			if (footprints != null) {
				houses.recognise(buildings, footprints, this::inComune);
				stats.recognised = houses.recognised;
				System.out.printf("Impronte di Microsoft: %,d aggiunte, %,d scartate perché il laser non vede nessuna casa%n", houses.recognised, houses.notThere);
			}
		}
		if (square != null) {
			eaves = houses.drawn;
			houses.draw(buildings, country.buildings);
			stats.drawnHouses = houses.drawnHouses;
			houses.recognise(buildings, recognised, (x, z) -> true);
			stats.recognised = houses.recognised;
		}
		LotSubdivider lots = new LotSubdivider(roads, this::str);
		buildings = lots.subdivide(buildings, houses.doors);
		stats.lotsCreated = lots.lotsCreated;
		stats.buildingsSplit = lots.buildingsSplit;
		stats.syntheticNumbers = lots.syntheticNumbers;
		StraightFronts fronts = new StraightFronts(buildings, regionMinX, regionMinZ, regionMaxX, regionMaxZ);
		buildings = fronts.apply(buildings, drawn(buildings));
		System.out.printf("Facciate: %,d edifici con i fronti quasi in asse raddrizzati, %,d tratti%n", fronts.straightened, fronts.stretches);
		BuildingGrid grid = new BuildingGrid(buildings);
		List<Poi> pois = buildPois(buildings, grid);
		buildings = measured(monumentDoors(assignAddresses(buildings, grid), roads), coastline.mask());
		List<CityFeatures.BusLine> busLines = square == null ? buildBusLines() : List.of();
		List<CityFeatures.Tree> trees = buildTrees();
		List<CityFeatures.Fixture> fixtures = buildFixtures();
		// the last of all, so that the houses and their doors stay where they are: the promenade as wide as it is
		List<Road> wide = it.trapanimafia.world.Viali.widened(it.trapanimafia.world.Lungomare.widened(roads, barriers, coastline.mask()));
		Map<String, double[]> widths = new java.util.TreeMap<>();
		for (int r = 0; r < roads.size(); r++) {
			if (wide.get(r).widthDm() != roads.get(r).widthDm()) {
				double[] w = widths.computeIfAbsent(roads.get(r).name() < 0 ? "-" : new ArrayList<>(stringIndex.keySet()).get(roads.get(r).name()), k -> new double[3]);
				w[0] += roads.get(r).line().lengthMetres();
				w[1] = wide.get(r).widthDm() / 10.0;
				w[2] = roads.get(r).widthDm() / 10.0;
			}
		}
		widths.forEach((name, w) -> System.out.printf("Larga com'è: %s, %.0f m, %.1f m invece di %.1f%n", name, w[0], w[1], w[2]));
		roads = wide;

		String timestamp = osm.replicationTimestamp > 0
				? Instant.ofEpochSecond(osm.replicationTimestamp).toString()
				: "unknown";
		String source = "OpenStreetMap (© OpenStreetMap contributors, ODbL 1.0) via Geofabrik extract italy/isole; "
				+ (map == null ? "" : "Regione Siciliana, SITR, CTN 1:2000 (CC BY 4.0); ")
				+ (map == null || footprints == null ? "" : "Microsoft, Global ML Building Footprints (CDLA-Permissive-2.0); ")
				+ (heights == null ? "" : "MASE, Piano Straordinario di Telerilevamento, LiDAR (CC BY 4.0); ") + "importer " + osm.writingProgram;
		return new CityData(timestamp, source, TrapaniGrid.ORIGIN_EASTING, TrapaniGrid.ORIGIN_NORTHING, TrapaniGrid.UTM_ZONE,
				regionMinX, regionMinZ, regionMaxX, regionMaxZ, stringIndex.keySet().toArray(new String[0]),
				coastline.mask(), comune, buildings, roads, areas, pois, barriers, busLines, trees, fixtures);
	}

	/** The buildings whose volumes are drawn by hand (gen/monument). */
	private static java.util.Set<Integer> drawn(List<Building> buildings) {
		java.util.Set<Integer> drawn = new java.util.HashSet<>();
		for (it.trapanimafia.world.gen.monument.Monument m : it.trapanimafia.world.gen.monument.Monument.all(buildings)) {
			if (m.building() != null && m.whole()) {
				drawn.add(m.index());
				for (int also : m.also()) {
					drawn.add(also);
				}
			}
		}
		return drawn;
	}

	/** The houses with their measured heights, their epoch, their roofs and their courtyards; not what has a plan of its own. */
	private List<Building> measured(List<Building> buildings, it.trapanimafia.world.city.LandMask land) {
		java.util.Set<Integer> drawn = drawn(buildings);
		HouseMeasures measures = new HouseMeasures(heights != null ? heights : eaves);
		List<Building> out = measures.apply(buildings, i -> sheds.contains(buildings.get(i).osmRef()), i -> toldRoofs.contains(buildings.get(i).osmRef()), drawn);
		stats.heightSources.clear();
		for (Building b : out) {
			count(stats.heightSources, b.heightSource());
		}
		stats.epochs.putAll(measures.epochs);
		stats.courtyards = measures.opened;
		stats.courtyardArea = measures.openedArea;
		System.out.printf("Altezze: %,d edifici misurati dal laser, %,d dalla carta, %,d stimati dai vicini; %,d tetti a falde visti dal laser; %,d cortili aperti (%,.0f m²); epoche %s%n",
				measures.laser, measures.map, measures.guessed, measures.sloping, measures.opened, measures.openedArea, measures.epochs);
		OpenDoors doors = new OpenDoors(out, land, regionMinX, regionMinZ, regionMaxX, regionMaxZ);
		out = doors.apply(out, drawn);
		System.out.printf("Porte: %,d spostate sul lato aperto più vicino, %,d tolte dallo spigolo di un gradino, %,d senza nessun lato aperto%n", doors.moved, doors.shifted, doors.shut);
		return out;
	}

	/** How far the street of a monument may be from its door, in decimetres. */
	private static final double MONUMENT_STREET_DM = 400;

	/**
	 * The door of a monument built by hand is the one its plan has on the front (gen/monument), and its address the
	 * street it opens onto: so the level of the building, the taxis and the processions all go there. Done last: the
	 * house numbers of the street it faced before stay as they are.
	 */
	private static List<Building> monumentDoors(List<Building> buildings, List<Road> roads) {
		List<Building> out = new ArrayList<>(buildings);
		for (it.trapanimafia.world.gen.monument.Monument m : it.trapanimafia.world.gen.monument.Monument.all(buildings)) {
			Building b = m.building();
			int[] door = m.entrance();
			if (b.lots().isEmpty() || !m.whole()) {
				continue;
			}
			CityFeatures.Lot lot = b.lots().getFirst();
			int street = -1;
			double best = MONUMENT_STREET_DM;
			for (Road road : roads) {
				double d = road.name() < 0 ? best : road.line().distance(door[0] * 10.0 + 5, door[1] * 10.0 + 5);
				if (d < best) {
					best = d;
					street = road.name();
				}
			}
			boolean same = street == lot.street();
			List<CityFeatures.Lot> lots = new ArrayList<>(b.lots());
			lots.set(0, new CityFeatures.Lot(lot.seedXDm(), lot.seedZDm(), door[0], door[1], same || !lot.synthetic() ? lot.street() : street,
					same || !lot.synthetic() ? lot.houseNumber() : -1, lot.levelsDelta(), lot.style(), lot.synthetic()));
			out.set(m.index(), b.withLots(List.copyOf(lots)));
		}
		return out;
	}

	/** A tree every seven metres along a row of trees. */
	private static final double ROW_SPACING_DM = 70;

	/**
	 * The trees of OpenStreetMap (TF-13): the single trees (natural=tree) and the rows (natural=tree_row), a tree every
	 * seven metres along a row; each with the species, genus or taxon OSM gives it (Italian first), or its leaf type.
	 */
	private List<CityFeatures.Tree> buildTrees() {
		List<CityFeatures.Tree> out = new ArrayList<>();
		for (OsmElement node : osm.taggedNodes) {
			if ("tree".equals(node.tag("natural"))) {
				double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
				addTree(out, node.id, node, b[0] * 10, b[1] * 10, 0);
			}
		}
		int rows = 0;
		for (OsmElement way : osm.ways.values()) {
			if (!"tree_row".equals(way.tag("natural")) || way.refs == null) {
				continue;
			}
			int[][] c = coordsPartial(way.refs);
			if (c == null) {
				continue;
			}
			rows++;
			double carry = 0;
			for (int s = 1; s < c[0].length; s++) {
				double ax = c[0][s - 1], az = c[1][s - 1], bx = c[0][s], bz = c[1][s];
				double length = Math.hypot(bx - ax, bz - az);
				double t = carry;
				for (; t <= length; t += ROW_SPACING_DM) {
					double f = length == 0 ? 0 : t / length;
					addTree(out, way.id, way, ax + (bx - ax) * f, az + (bz - az) * f, CityFeatures.Tree.ROW);
				}
				carry = t - length;
			}
		}
		long ref = COUNTRY_REF;
		for (Campagna.Point t : country.trees) {
			ref++;
			if (inRegion(t.xDm(), t.zDm())) {
				out.add(new CityFeatures.Tree(ref, t.xDm(), t.zDm(), str(t.what().isEmpty() ? lonely(t.xDm(), t.zDm()) : t.what()), 0, 0));
			}
		}
		for (Campagna.Row r : country.rows) {
			rows++;
			for (double at = 20; at < r.line().lengthMetres() * 10; at += ROW_SPACING_DM) {
				double[] p = along(r.line(), at);
				ref++;
				if (inRegion(p[0], p[1])) {
					out.add(new CityFeatures.Tree(ref, (int) Math.round(p[0]), (int) Math.round(p[1]), str(r.species().isEmpty() ? "cupressus" : r.species()), 0, CityFeatures.Tree.ROW));
				}
			}
		}
		stats.trees = out.size();
		stats.treeRows = rows;
		return out;
	}

	/** The references of the trees, the points and the names of the country, in the order of its file. */
	private static final long COUNTRY_REF = 5_000_000_000_000_000L;

	private boolean inRegion(double xdm, double zdm) {
		return xdm / 10 >= regionMinX && xdm / 10 <= regionMaxX && zdm / 10 >= regionMinZ && zdm / 10 <= regionMaxZ;
	}

	/** What a tree that stands alone in the fields is, when the map does not say: an olive, a carob, a pine, a palm near a baglio, a eucalyptus of the reclamation. */
	private static String lonely(int xdm, int zdm) {
		int h = Math.floorMod(xdm * 73_856_093 ^ zdm * 19_349_663, 100);
		return h < 34 ? "olivo" : h < 58 ? "broadleaved" : h < 72 ? "pinus" : h < 82 ? "citrus" : h < 91 ? "phoenix canariensis" : h < 95 ? "cupressus" : "washingtonia";
	}

	private static double[] along(Polyline2 l, double at) {
		for (int s = 1; s < l.size(); s++) {
			double dx = l.x(s) - l.x(s - 1), dz = l.z(s) - l.z(s - 1), length = Math.hypot(dx, dz);
			if (at <= length && length > 0) {
				return new double[] {l.x(s - 1) + dx * at / length, l.z(s - 1) + dz * at / length};
			}
			at -= length;
		}
		return new double[] {l.x(l.size() - 1), l.z(l.size() - 1)};
	}

	private void addTree(List<CityFeatures.Tree> out, long ref, OsmElement e, double xdm, double zdm, int flags) {
		if (xdm / 10 < regionMinX || xdm / 10 > regionMaxX || zdm / 10 < regionMinZ || zdm / 10 > regionMaxZ) {
			return;
		}
		String species = null;
		for (String key : new String[]{"species:it", "taxon:it", "genus:it", "species", "taxon", "genus", "leaf_type"}) {
			if (e.has(key)) {
				species = e.tag(key);
				break;
			}
		}
		int heightDm = 0;
		String h = e.tag("height");
		if (h != null) {
			try {
				heightDm = (int) Math.round(Double.parseDouble(h.replace(',', '.').replace("m", "").trim()) * 10);
			} catch (NumberFormatException ignored) {
				// a height we cannot read: the kind's usual one
			}
		}
		out.add(new CityFeatures.Tree(ref, (int) Math.round(xdm), (int) Math.round(zdm), str(species), Math.max(0, heightDm), flags));
	}

	/**
	 * Real bus lines (OSM route relations with route=bus): the stops (platforms or stop positions) in the order of the
	 * relation, inside the region, the stop position and the platform of the same stop counted once.
	 */
	private List<CityFeatures.BusLine> buildBusLines() {
		List<CityFeatures.BusLine> out = new ArrayList<>();
		for (OsmElement rel : osm.relations) {
			if (!"route".equals(rel.tag("type")) || !"bus".equals(rel.tag("route")) || rel.memberTypes == null) {
				continue;
			}
			List<int[]> stops = new ArrayList<>();
			for (int i = 0; i < rel.refs.length; i++) {
				if (rel.memberTypes[i] != 0) {
					continue;
				}
				String role = rel.roles[i] == null ? "" : rel.roles[i];
				if (!(role.startsWith("platform") || role.startsWith("stop"))) {
					continue;
				}
				double[] dm = nodeDm(rel.refs[i]);
				if (dm == null) {
					continue;
				}
				int x = (int) Math.round(dm[0]), z = (int) Math.round(dm[1]);
				if (x / 10 < regionMinX || x / 10 > regionMaxX || z / 10 < regionMinZ || z / 10 > regionMaxZ) {
					continue;
				}
				if (!stops.isEmpty()) {
					int[] last = stops.getLast();
					if (Math.hypot(x - last[0], z - last[1]) < 300) {
						continue;
					}
				}
				stops.add(new int[]{x, z});
			}
			if (stops.size() < 3) {
				continue;
			}
			int[] xs = new int[stops.size()], zs = new int[stops.size()];
			for (int i = 0; i < stops.size(); i++) {
				xs[i] = stops.get(i)[0];
				zs[i] = stops.get(i)[1];
			}
			out.add(new CityFeatures.BusLine(rel.id, str(rel.tag("ref")), str(rel.tag("name")), new Polyline2(xs, zs)));
			stats.busStops += stops.size();
		}
		stats.busLines = out.size();
		return out;
	}

	int[] region() {
		return new int[]{regionMinX, regionMinZ, regionMaxX, regionMaxZ};
	}

	// ------------------------------------------------------------------ geometry helpers

	private double[] nodeDm(long ref) {
		int slot = osm.slot(ref);
		if (slot < 0) {
			return null;
		}
		double[] b = TrapaniGrid.toBlock(osm.lat[slot] / 1e7, osm.lon[slot] / 1e7);
		return new double[]{b[0] * 10.0, b[1] * 10.0};
	}

	/** @return {xs, zs} in decimetres, or null when any node is missing */
	private int[][] coords(long[] refs, boolean dropClosing) {
		int n = refs.length;
		if (dropClosing && n > 1 && refs[0] == refs[n - 1]) {
			n--;
		}
		int[] xs = new int[n];
		int[] zs = new int[n];
		int count = 0;
		for (int i = 0; i < n; i++) {
			double[] p = nodeDm(refs[i]);
			if (p == null) {
				return null;
			}
			int x = (int) Math.round(p[0]);
			int z = (int) Math.round(p[1]);
			if (count > 0 && xs[count - 1] == x && zs[count - 1] == z) {
				continue;
			}
			xs[count] = x;
			zs[count] = z;
			count++;
		}
		return new int[][]{java.util.Arrays.copyOf(xs, count), java.util.Arrays.copyOf(zs, count)};
	}

	private Polygon2 polygonFromWay(OsmElement way) {
		if (way.refs.length < 4 || way.refs[0] != way.refs[way.refs.length - 1]) {
			return null;
		}
		int[][] c = coords(way.refs, true);
		if (c == null || c[0].length < 3) {
			return null;
		}
		return new Polygon2(new int[][]{c[0]}, new int[][]{c[1]});
	}

	/** Assembles outer + inner rings of a multipolygon relation. */
	private Polygon2 polygonFromRelation(OsmElement rel, int[] failures) {
		List<long[]> outer = new ArrayList<>();
		List<long[]> inner = new ArrayList<>();
		for (int i = 0; i < rel.refs.length; i++) {
			if (rel.memberTypes[i] != 1) {
				continue;
			}
			OsmElement way = osm.ways.get(rel.refs[i]);
			if (way == null) {
				failures[0]++;
				continue;
			}
			if ("inner".equals(rel.roles[i])) {
				inner.add(way.refs);
			} else {
				outer.add(way.refs);
			}
		}
		RingAssembler.Result outerRings = RingAssembler.assemble(outer);
		RingAssembler.Result innerRings = RingAssembler.assemble(inner);
		failures[0] += outerRings.unclosedChains() + innerRings.unclosedChains();
		List<int[]> xs = new ArrayList<>();
		List<int[]> zs = new ArrayList<>();
		for (long[] ring : outerRings.rings()) {
			int[][] c = coords(ring, true);
			if (c != null && c[0].length >= 3) {
				xs.add(c[0]);
				zs.add(c[1]);
			} else {
				failures[0]++;
			}
		}
		if (xs.isEmpty()) {
			return null;
		}
		for (long[] ring : innerRings.rings()) {
			int[][] c = coords(ring, true);
			if (c != null && c[0].length >= 3) {
				xs.add(c[0]);
				zs.add(c[1]);
			}
		}
		return new Polygon2(xs.toArray(new int[0][]), zs.toArray(new int[0][]));
	}

	private boolean overlapsRegion(int minXdm, int minZdm, int maxXdm, int maxZdm) {
		return maxXdm / 10 >= regionMinX && minXdm / 10 <= regionMaxX && maxZdm / 10 >= regionMinZ && minZdm / 10 <= regionMaxZ;
	}

	private int str(String s) {
		if (s == null || s.isBlank()) {
			return -1;
		}
		String t = s.trim();
		Integer idx = stringIndex.get(t);
		if (idx != null) {
			return idx;
		}
		int next = stringIndex.size();
		stringIndex.put(t, next);
		return next;
	}

	private static void count(Map<String, Integer> map, Object key) {
		map.merge(String.valueOf(key), 1, Integer::sum);
	}

	private boolean inComune(double xdm, double zdm) {
		return square != null || comune != null && comune.contains(xdm, zdm);
	}

	// ------------------------------------------------------------------ comune and region

	private void buildComune() {
		for (OsmElement rel : osm.relations) {
			if ("administrative".equals(rel.tag("boundary")) && "8".equals(rel.tag("admin_level"))
					&& "Trapani".equals(rel.tag("name"))) {
				int[] failures = {0};
				comune = polygonFromRelation(rel, failures);
				stats.comuneUnclosed = failures[0];
				if (comune != null) {
					stats.comuneRings = comune.ringCount();
					stats.comuneArea = comune.areaSquareMetres();
				}
				break;
			}
		}
		if (comune == null) {
			stats.warnings.add("Confine comunale di Trapani non trovato: uso un riquadro di ripiego.");
		}
	}

	/** Rings whose bounding box lies within this distance of the origin form the generated "city" part. */
	static final int CITY_PART_RADIUS = 12_000;

	private void computeRegion() {
		if (comune != null) {
			int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
			for (int r = 0; r < comune.ringCount(); r++) {
				int[] xs = comune.ringX(r);
				int[] zs = comune.ringZ(r);
				int rMinX = Integer.MAX_VALUE, rMinZ = Integer.MAX_VALUE, rMaxX = Integer.MIN_VALUE, rMaxZ = Integer.MIN_VALUE;
				for (int i = 0; i < xs.length; i++) {
					rMinX = Math.min(rMinX, xs[i] / 10);
					rMaxX = Math.max(rMaxX, xs[i] / 10);
					rMinZ = Math.min(rMinZ, zs[i] / 10);
					rMaxZ = Math.max(rMaxZ, zs[i] / 10);
				}
				double ringArea = Math.abs(comune.ringSignedArea(r)) / 100.0;
				boolean cityPart = Math.max(Math.abs(rMinX), Math.abs(rMaxX)) <= CITY_PART_RADIUS
						&& Math.max(Math.abs(rMinZ), Math.abs(rMaxZ)) <= CITY_PART_RADIUS;
				String desc = String.format(Locale.ROOT, "anello %d: x [%d, %d], z [%d, %d], %.2f km²", r, rMinX, rMaxX, rMinZ, rMaxZ, ringArea / 1e6);
				if (cityPart) {
					stats.comuneParts.add(desc + " — generato");
					minX = Math.min(minX, rMinX);
					maxX = Math.max(maxX, rMaxX);
					minZ = Math.min(minZ, rMinZ);
					maxZ = Math.max(maxZ, rMaxZ);
					stats.generatedComuneArea += ringArea;
				} else {
					stats.comuneParts.add(desc + " — NON generato (territorio rurale distante, fuori dalla regione)");
				}
			}
			regionMinX = minX - REGION_MARGIN;
			regionMinZ = minZ - REGION_MARGIN;
			regionMaxX = maxX + REGION_MARGIN;
			regionMaxZ = maxZ + REGION_MARGIN;
		} else {
			regionMinX = -3000;
			regionMinZ = -3000;
			regionMaxX = 6000;
			regionMaxZ = 6000;
		}
		// Never exceed the collected bounding box.
		double[] sw = TrapaniGrid.toBlock(osm.minLatE7 / 1e7, osm.minLonE7 / 1e7);
		double[] ne = TrapaniGrid.toBlock(osm.maxLatE7 / 1e7, osm.maxLonE7 / 1e7);
		regionMinX = Math.max(regionMinX, (int) Math.ceil(Math.max(sw[0], TrapaniGrid.toBlock(osm.maxLatE7 / 1e7, osm.minLonE7 / 1e7)[0])));
		regionMaxX = Math.min(regionMaxX, (int) Math.floor(Math.min(ne[0], TrapaniGrid.toBlock(osm.minLatE7 / 1e7, osm.maxLonE7 / 1e7)[0])));
		regionMinZ = Math.max(regionMinZ, (int) Math.ceil(ne[1]));
		regionMaxZ = Math.min(regionMaxZ, (int) Math.floor(sw[1]));
	}

	private CoastlineRasterizer.Result buildCoastline() {
		CoastlineRasterizer raster = new CoastlineRasterizer(regionMinX, regionMinZ, regionMaxX, regionMaxZ);
		for (OsmElement way : osm.ways.values()) {
			if (!"coastline".equals(way.tag("natural"))) {
				continue;
			}
			double[] prev = null;
			for (long ref : way.refs) {
				double[] p = nodeDm(ref);
				if (p != null && prev != null) {
					raster.addSegment(prev[0], prev[1], p[0], p[1]);
				}
				prev = p;
			}
		}
		CoastlineRasterizer.Result result = raster.build();
		stats.coastSegments = raster.segments;
		stats.landCells = result.landCells();
		stats.seaCells = result.seaCells();
		stats.seaComponents = result.seaComponents();
		stats.landComponents = result.landComponents();
		stats.contestedComponents = result.contestedComponents();
		if (result.contestedComponents() > 0) {
			stats.warnings.add(result.contestedComponents() + " componenti terra/mare con indizi contrastanti (classificate a maggioranza).");
		}
		return result;
	}

	/**
	 * The historic centre (centro storico) is the peninsula west of Via XXX Gennaio, which follows the
	 * line of the demolished eastern walls. The limit is read from the OSM geometry of that street.
	 */
	private void computeHistoricLimit() {
		List<double[]> pts = new ArrayList<>();
		for (OsmElement way : osm.ways.values()) {
			String name = way.tag("name");
			String alt = way.tag("alt_name");
			boolean match = (name != null && (name.equalsIgnoreCase("Via XXX Gennaio") || name.equalsIgnoreCase("Via Trenta Gennaio")))
					|| (alt != null && alt.equalsIgnoreCase("Via XXX Gennaio"));
			if (way.has("highway") && match) {
				for (long ref : way.refs) {
					double[] p = nodeDm(ref);
					if (p != null) {
						pts.add(p);
					}
				}
			}
		}
		if (pts.size() >= 2) {
			pts.sort((a, b) -> Double.compare(a[1], b[1]));
			historicLimitZ = new double[pts.size()];
			historicLimitX = new double[pts.size()];
			for (int i = 0; i < pts.size(); i++) {
				historicLimitZ[i] = pts.get(i)[1];
				historicLimitX[i] = pts.get(i)[0];
			}
			stats.historicLimitSource = "geometria OSM di Via XXX Gennaio (" + pts.size() + " nodi)";
		} else {
			stats.historicLimitSource = "riquadro di ripiego x < 300";
			stats.warnings.add("Via XXX Gennaio non trovata: limite del centro storico approssimato.");
		}
	}

	private boolean isHistoric(double xdm, double zdm) {
		if (square != null) {
			return Zones.towns != null && Zones.towns.old(xdm / 10, zdm / 10);
		}
		if (historicLimitZ.length < 2) {
			return xdm < 3000;
		}
		// the peninsula: north/south limits are the sea; east limit is the street line
		double limit;
		if (zdm <= historicLimitZ[0]) {
			limit = historicLimitX[0];
		} else if (zdm >= historicLimitZ[historicLimitZ.length - 1]) {
			limit = historicLimitX[historicLimitX.length - 1];
		} else {
			int i = 1;
			while (historicLimitZ[i] < zdm) {
				i++;
			}
			double t = (zdm - historicLimitZ[i - 1]) / Math.max(1e-6, historicLimitZ[i] - historicLimitZ[i - 1]);
			limit = historicLimitX[i - 1] + t * (historicLimitX[i] - historicLimitX[i - 1]);
		}
		// restrict to the latitude band of the peninsula (about 1.2 km around the origin)
		return xdm < limit && zdm > -9000 && zdm < 9000 && xdm > -30000;
	}

	// ------------------------------------------------------------------ buildings

	private List<Building> buildBuildings() {
		List<Building> out = new ArrayList<>();
		for (OsmElement way : osm.ways.values()) {
			String b = way.tag("building");
			if (b == null || b.equals("no")) {
				continue;
			}
			Polygon2 shape = polygonFromWay(way);
			if (shape == null) {
				stats.buildingsSkippedIncomplete++;
				continue;
			}
			addBuilding(out, way.id, way, shape);
		}
		for (OsmElement rel : osm.relations) {
			String b = rel.tag("building");
			if (b == null || b.equals("no") || !"multipolygon".equals(rel.tag("type"))) {
				continue;
			}
			stats.buildingRelations++;
			int[] failures = {0};
			Polygon2 shape = polygonFromRelation(rel, failures);
			if (failures[0] > 0) {
				stats.buildingRelationRingFailures++;
			}
			if (shape == null) {
				stats.buildingsSkippedIncomplete++;
				continue;
			}
			addBuilding(out, -rel.id, rel, shape);
		}
		return out;
	}

	private void addBuilding(List<Building> out, long ref, OsmElement e, Polygon2 shape) {
		if (!overlapsRegion(shape.minX, shape.minZ, shape.maxX, shape.maxZ)) {
			stats.buildingsSkippedOutside++;
			return;
		}
		double area = shape.areaSquareMetres();
		if (area < 4.0) {
			stats.buildingsSkippedIncomplete++;
			return;
		}
		double[] c = shape.centroid();
		boolean historic = isHistoric(c[0], c[1]);
		boolean inside = inComune(c[0], c[1]);
		BuildingKind kind = buildingKind(e);
		Landmark landmark = square == null ? landmark(e, kind) : Landmark.NONE; // those are the monuments of Trapani
		long hash = mixHash(ref);

		int height;
		int levels;
		HeightSource source;
		Double tagHeight = parseMetres(e.tag("height"));
		Double tagLevels = parseNumber(e.tag("building:levels"));
		if (tagHeight != null && tagHeight > 1.5 && tagHeight < 200) {
			height = (int) Math.round(tagHeight);
			levels = tagLevels != null ? Math.max(1, (int) Math.round(tagLevels)) : Math.max(1, height / STOREY);
			source = HeightSource.TAG_HEIGHT;
		} else if (tagLevels != null && tagLevels >= 1 && tagLevels < 60) {
			levels = (int) Math.round(tagLevels);
			height = levels * STOREY + 1;
			source = HeightSource.TAG_LEVELS;
		} else {
			levels = borgo(kind, c) ? borgoLevels(area, hash) : salina(kind, c) || capannone(e, kind, c) ? area < 150 || Math.floorMod(hash, 2) == 0 ? 1 : 2
					: estimateLevels(kind, area, historic, hash);
			height = estimateHeight(kind, levels, area, hash);
			source = HeightSource.ESTIMATED;
		}
		if (landmark != Landmark.NONE) {
			int[] tuned = landmarkHeight(landmark);
			if (tuned != null && source == HeightSource.ESTIMATED) {
				height = tuned[0];
				levels = tuned[1];
				source = HeightSource.LANDMARK;
			}
			stats.landmarks.add(landmark + " ← " + (ref > 0 ? "way/" + ref : "relation/" + (-ref)) + " \"" + e.tag("name") + "\"");
		}
		if (e.has("roof:shape")) {
			toldRoofs.add(ref);
		}
		if (capannone(e, kind, c)) {
			sheds.add(ref);
		}
		RoofShape roof = (borgo(kind, c) || salina(kind, c)) && !e.has("roof:shape") ? RoofShape.HIPPED : roofShape(e, kind);
		int flags = (inside ? CityEnums.FLAG_IN_COMUNE : 0) | (historic ? CityEnums.FLAG_HISTORIC_CENTRE : 0);
		out.add(new Building(ref, kind, shape, Math.max(3, height), Math.max(1, levels), roof, source,
				str(e.tag("name")), str(e.tag("addr:street")), str(e.tag("addr:housenumber")), landmark, flags, List.of()));
		count(stats.buildingKinds, kind);
		count(stats.heightSources, source);
		stats.buildingFootprintArea += area;
		if (inside) {
			stats.buildingsInComune++;
		}
		if (historic) {
			stats.buildingsHistoric++;
		}
		if (e.has("addr:housenumber")) {
			stats.buildingsWithAddress++;
		}
	}

	private static BuildingKind buildingKind(OsmElement e) {
		String b = e.tag("building");
		String amenity = e.tag("amenity");
		if ("place_of_worship".equals(amenity) && ("yes".equals(b) || b == null)) {
			return BuildingKind.CHURCH;
		}
		return switch (b == null ? "yes" : b) {
			case "house", "detached", "semidetached_house", "bungalow", "villa", "farm_house" -> BuildingKind.HOUSE;
			case "residential", "dormitory" -> BuildingKind.RESIDENTIAL;
			case "apartments" -> BuildingKind.APARTMENTS;
			case "terrace" -> BuildingKind.TERRACE;
			case "commercial" -> BuildingKind.COMMERCIAL;
			case "retail", "supermarket" -> BuildingKind.RETAIL;
			case "office" -> BuildingKind.OFFICE;
			case "industrial", "manufacture" -> BuildingKind.INDUSTRIAL;
			case "warehouse", "storage_tank", "silo" -> BuildingKind.WAREHOUSE;
			case "church", "basilica" -> BuildingKind.CHURCH;
			case "chapel", "shrine" -> BuildingKind.CHAPEL;
			case "cathedral" -> BuildingKind.CATHEDRAL;
			case "monastery", "convent", "religious" -> BuildingKind.MONASTERY;
			case "school", "kindergarten" -> BuildingKind.SCHOOL;
			case "university", "college" -> BuildingKind.UNIVERSITY;
			case "hospital" -> BuildingKind.HOSPITAL;
			case "public" -> BuildingKind.PUBLIC;
			case "government" -> BuildingKind.GOVERNMENT;
			case "civic" -> BuildingKind.CIVIC;
			case "hotel" -> BuildingKind.HOTEL;
			case "garage", "garages", "carport", "parking" -> BuildingKind.GARAGE;
			case "shed", "hut", "cabin", "barn", "stable", "cowshed", "farm_auxiliary" -> BuildingKind.SHED;
			case "roof" -> BuildingKind.ROOF;
			case "ruins" -> BuildingKind.RUINS;
			case "construction" -> BuildingKind.CONSTRUCTION;
			case "tower", "bell_tower" -> BuildingKind.TOWER;
			case "bunker", "fortification", "military" -> BuildingKind.FORTIFICATION;
			case "train_station" -> BuildingKind.TRAIN_STATION;
			case "transportation" -> BuildingKind.TRANSPORTATION;
			case "sports_hall", "sports_centre", "grandstand", "pavilion" -> BuildingKind.SPORTS;
			case "stadium" -> BuildingKind.STADIUM;
			case "kiosk" -> BuildingKind.KIOSK;
			case "farm" -> BuildingKind.FARM;
			case "greenhouse" -> BuildingKind.GREENHOUSE;
			case "service", "transformer_tower", "toilets" -> BuildingKind.SERVICE;
			case "castle" -> BuildingKind.CASTLE;
			default -> BuildingKind.GENERIC;
		};
	}

	/** How high the houses of the town on the mountain start, in metres over the sea. */
	private static final double BORGO = 400;

	/**
	 * A house of Erice, up on its mountain (TF-23): stone houses of two storeys, seldom three, all under a roof of tiles;
	 * the rules of the city below would make palazzi of them.
	 */
	private static boolean borgo(BuildingKind kind, double[] centre) {
		it.trapanimafia.world.TerrainModel terrain = it.trapanimafia.world.TerrainModel.get();
		return (kind == BuildingKind.GENERIC || kind == BuildingKind.RESIDENTIAL || kind == BuildingKind.APARTMENTS || kind == BuildingKind.HOUSE
				|| kind == BuildingKind.TERRACE) && terrain != null && terrain.heightAt(centre[0] / 10, centre[1] / 10) >= BORGO;
	}

	/** How far from a salt pond a house still belongs to the salina, in decimetres. */
	private static final double SALINA_DM = 250;
	private List<Polygon2> saltPonds;

	/** A house of the salt pans (TF-22): the low houses and the stores of the salt makers, under their tiles. */
	private boolean salina(BuildingKind kind, double[] centre) {
		if (saltPonds == null) {
			saltPonds = new ArrayList<>();
			for (OsmElement way : osm.ways.values()) {
				Polygon2 pond = "salt_pond".equals(way.tag("landuse")) ? polygonFromWay(way) : null;
				if (pond != null) {
					saltPonds.add(pond);
				}
			}
		}
		if (kind != BuildingKind.GENERIC && kind != BuildingKind.HOUSE && kind != BuildingKind.RESIDENTIAL) {
			return false;
		}
		for (Polygon2 p : saltPonds) {
			if (centre[0] > p.minX - SALINA_DM && centre[0] < p.maxX + SALINA_DM && centre[1] > p.minZ - SALINA_DM && centre[1] < p.maxZ + SALINA_DM
					&& (p.contains(centre[0], centre[1]) || p.distanceToEdge(centre[0], centre[1]) < SALINA_DM)) {
				return true;
			}
		}
		return false;
	}

	private List<Polygon2> works;

	/**
	 * A shed of the port, of a boatyard or of an industrial estate: where nobody has written how high it is, a storey or two, not
	 * the five to eight that a block of flats as large would have.
	 */
	private boolean capannone(OsmElement e, BuildingKind kind, double[] centre) {
		if (kind != BuildingKind.GENERIC) {
			return false;
		}
		if (works == null) {
			works = new ArrayList<>();
			for (OsmElement way : osm.ways.values()) {
				String use = way.tag("landuse");
				Polygon2 estate = "industrial".equals(use) || "port".equals(use) ? polygonFromWay(way) : null;
				if (estate != null) {
					works.add(estate);
				}
			}
		}
		if ("works".equals(e.tag("man_made"))) {
			return true;
		}
		for (Polygon2 p : works) {
			if (centre[0] > p.minX && centre[0] < p.maxX && centre[1] > p.minZ && centre[1] < p.maxZ && p.contains(centre[0], centre[1])) {
				return true;
			}
		}
		return false;
	}

	private static int borgoLevels(double area, long hash) {
		return area < 40 ? 1 : area < 200 || Math.floorMod(hash, 3) != 0 ? 2 : 3;
	}

	private static int estimateLevels(BuildingKind kind, double area, boolean historic, long hash) {
		int jitter = (int) Math.floorMod(hash, 3);
		return switch (kind) {
			case HOUSE -> area > 160 ? 2 : 1 + (int) Math.floorMod(hash, 2);
			case TERRACE -> 2;
			case GENERIC, RESIDENTIAL, APARTMENTS -> {
				if (historic) {
					yield area < 60 ? 2 : 3 + (int) Math.floorMod(hash, 2);
				}
				if (area < 60) {
					yield 1 + (int) Math.floorMod(hash, 2);
				}
				if (area < 150) {
					yield 2 + (int) Math.floorMod(hash, 2);
				}
				if (area < 400) {
					yield 3 + jitter;
				}
				yield 5 + jitter;
			}
			case COMMERCIAL, RETAIL -> area > 1500 ? 1 : 2 + (int) Math.floorMod(hash, 2);
			case OFFICE, GOVERNMENT, PUBLIC, CIVIC -> 3 + (int) Math.floorMod(hash, 2);
			case HOTEL -> 4 + (int) Math.floorMod(hash, 2);
			case HOSPITAL -> 4;
			case SCHOOL, UNIVERSITY, MONASTERY -> 3;
			default -> 1;
		};
	}

	private static int estimateHeight(BuildingKind kind, int levels, double area, long hash) {
		return switch (kind) {
			case INDUSTRIAL, WAREHOUSE -> 7 + (int) Math.floorMod(hash, 3);
			case CHURCH -> 15 + (int) Math.floorMod(hash, 5);
			case CATHEDRAL -> 24;
			case CHAPEL -> 9;
			case TOWER -> 16;
			case FORTIFICATION, CASTLE -> 9;
			case GARAGE, SHED, KIOSK, SERVICE, GREENHOUSE -> 3;
			case ROOF -> 4;
			case RUINS -> 3;
			case STADIUM, SPORTS -> 10;
			case TRAIN_STATION, TRANSPORTATION -> 9;
			default -> levels * STOREY + 1;
		};
	}

	private static int[] landmarkHeight(Landmark landmark) {
		return switch (landmark) {
			case TORRE_DI_LIGNY -> new int[]{12, 3}; // "about 12 m" (docs/studi/TRAPANI_FEDELTA_VISIVA.md, section 4), squat over its battered base
			case CATTEDRALE_SAN_LORENZO -> new int[]{26, 1};
			case CHIESA_PURGATORIO -> new int[]{22, 1};
			case PALAZZO_SENATORIO -> new int[]{17, 3};
			case TORRE_OROLOGIO -> new int[]{24, 4};
			case PALAZZO_GIUDECCA -> new int[]{13, 3};
			case COLOMBAIA -> new int[]{32, 5};
			case CHIESA_COLLEGIO_GESUITI -> new int[]{22, 1};
			case SANTUARIO_ANNUNZIATA -> new int[]{24, 1};
			case CHIESA_SAN_FRANCESCO, CHIESA_SANT_AGOSTINO, CHIESA_SAN_DOMENICO -> new int[]{18, 1};
			case MERCATO_PESCE -> new int[]{10, 1}; // pillars, arches, cornice and parapet, from the photographs of the square
			case LAZZARETTO -> new int[]{7, 1};
			default -> null;
		};
	}

	private static RoofShape roofShape(OsmElement e, BuildingKind kind) {
		String tag = e.tag("roof:shape");
		if (tag != null) {
			return switch (tag) {
				case "flat" -> RoofShape.FLAT;
				case "dome", "onion" -> RoofShape.DOME;
				case "gabled", "saltbox", "gambrel", "mansard", "round" -> RoofShape.GABLED;
				case "hipped", "pyramidal", "half-hipped", "side_hipped" -> RoofShape.HIPPED;
				default -> RoofShape.FLAT;
			};
		}
		if (kind == BuildingKind.ROOF) {
			return RoofShape.NONE;
		}
		if (kind.isReligious() || kind == BuildingKind.WAREHOUSE || kind == BuildingKind.INDUSTRIAL) {
			return RoofShape.HIPPED;
		}
		// the houses of Trapani have terraces: the few roofs of tiles are seen by the laser (HouseMeasures)
		return RoofShape.FLAT;
	}

	private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9 ]");

	private static String norm(String s) {
		if (s == null) {
			return "";
		}
		String n = java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		return NON_ALNUM.matcher(n).replaceAll(" ").replaceAll("\\s+", " ").trim();
	}

	/** Name-based landmark recognition; every match is listed in the coverage report for verification. */
	static Landmark landmark(OsmElement e, BuildingKind kind) {
		String name = norm(e.tag("name"));
		if (name.isEmpty()) {
			return Landmark.NONE;
		}
		boolean religious = kind.isReligious() || "place_of_worship".equals(e.tag("amenity"));
		if (name.contains("ligny")) {
			return Landmark.TORRE_DI_LIGNY;
		}
		if (religious && name.contains("cattedrale") && name.contains("lorenzo")) {
			return Landmark.CATTEDRALE_SAN_LORENZO;
		}
		if (religious && (name.contains("purgatorio") || name.contains("anime sante"))) {
			return Landmark.CHIESA_PURGATORIO;
		}
		if (name.contains("palazzo senatorio") || name.contains("cavarretta")) {
			return Landmark.PALAZZO_SENATORIO;
		}
		if (name.contains("torre dell orologio") || name.contains("porta oscura")) {
			return Landmark.TORRE_OROLOGIO;
		}
		if (name.contains("giudecca") || name.contains("ciambra")) {
			return Landmark.PALAZZO_GIUDECCA;
		}
		if (name.contains("colombaia") || name.contains("peliade")) {
			return Landmark.COLOMBAIA;
		}
		if (religious && name.contains("collegio")) {
			return Landmark.CHIESA_COLLEGIO_GESUITI;
		}
		if (religious && name.contains("annunziata") && (name.contains("santuario") || name.contains("basilica"))) {
			return Landmark.SANTUARIO_ANNUNZIATA;
		}
		if (religious && name.contains("san francesco") && name.contains("assisi")) {
			return Landmark.CHIESA_SAN_FRANCESCO;
		}
		if (religious && name.contains("sant agostino")) {
			return Landmark.CHIESA_SANT_AGOSTINO;
		}
		if (religious && name.contains("san domenico") && !name.startsWith("ex ")) { // not the one of Erice
			return Landmark.CHIESA_SAN_DOMENICO;
		}
		if (name.contains("mercato del pesce")) {
			return Landmark.MERCATO_PESCE;
		}
		if (name.contains("lazzaretto")) {
			return Landmark.LAZZARETTO;
		}
		return Landmark.NONE;
	}

	// ------------------------------------------------------------------ roads

	private List<Road> buildRoads() {
		List<Road> out = new ArrayList<>();
		for (OsmElement way : osm.ways.values()) {
			RoadKind kind = roadKind(way);
			if (kind == null) {
				continue;
			}
			boolean closed = way.refs.length > 3 && way.refs[0] == way.refs[way.refs.length - 1];
			if (closed && ("yes".equals(way.tag("area")) || kind == RoadKind.PIER && way.has("man_made") && isAreaLike(way))) {
				continue; // handled as an area
			}
			int[][] c = coordsPartial(way.refs);
			if (c == null) {
				stats.roadsSkipped++;
				continue;
			}
			Polyline2 line = new Polyline2(c[0], c[1]);
			if (!overlapsRegion(line.minX, line.minZ, line.maxX, line.maxZ)) {
				continue;
			}
			String oneway = way.tag("oneway");
			int flags = 0;
			if ("yes".equals(oneway) || "1".equals(oneway) || "true".equals(oneway)
					|| "roundabout".equals(way.tag("junction"))) {
				flags |= CityEnums.FLAG_ONEWAY;
			} else if ("-1".equals(oneway)) {
				flags |= CityEnums.FLAG_ONEWAY;
				line = reverse(line);
			}
			if (way.has("bridge") && !"no".equals(way.tag("bridge"))) {
				flags |= CityEnums.FLAG_BRIDGE;
			}
			if ("building_passage".equals(way.tag("tunnel"))) {
				flags |= CityEnums.FLAG_PASSAGE; // an archway under a building, at street level
			} else if (way.has("tunnel") && !"no".equals(way.tag("tunnel"))) {
				flags |= CityEnums.FLAG_TUNNEL;
			} else if ("yes".equals(way.tag("covered")) || "arcade".equals(way.tag("covered"))) {
				flags |= CityEnums.FLAG_PASSAGE;
			}
			double mx = (line.minX + line.maxX) / 2.0;
			double mz = (line.minZ + line.maxZ) / 2.0;
			boolean historic = isHistoric(mx, mz);
			if (inComune(mx, mz)) {
				flags |= CityEnums.FLAG_IN_COMUNE;
				stats.roadsInComune++;
			}
			if (historic) {
				flags |= CityEnums.FLAG_HISTORIC_CENTRE;
			}
			Double width = parseMetres(way.tag("width"));
			int widthDm = width != null && width > 0.8 && width < 40 ? (int) Math.round(width * 10) : defaultWidthDm(kind, historic, way);
			Surface surface = surface(way.tag("surface"));
			int layer = parseLayer(way.tag("layer"));
			String name = way.tag("name");
			out.add(new Road(way.id, kind, line, widthDm, surface, str(name), layer, flags));
			count(stats.roadKinds, kind);
			stats.roadLengthByKind.merge(kind.name(), line.lengthMetres(), Double::sum);
			if (name != null && kind != RoadKind.RAIL) {
				stats.streetLengths.merge(name, line.lengthMetres(), Double::sum);
			}
		}
		return out;
	}

	private static boolean isAreaLike(OsmElement way) {
		return "yes".equals(way.tag("area"));
	}

	/** Like {@link #coords} but keeps the longest run of resolvable nodes (ways crossing the extract edge). */
	private int[][] coordsPartial(long[] refs) {
		int[] xs = new int[refs.length];
		int[] zs = new int[refs.length];
		int bestStart = 0, bestLen = 0, curStart = 0, curLen = 0;
		double[][] pts = new double[refs.length][];
		for (int i = 0; i < refs.length; i++) {
			pts[i] = nodeDm(refs[i]);
			if (pts[i] != null) {
				if (curLen == 0) {
					curStart = i;
				}
				curLen++;
				if (curLen > bestLen) {
					bestLen = curLen;
					bestStart = curStart;
				}
			} else {
				curLen = 0;
			}
		}
		if (bestLen < 2) {
			return null;
		}
		int n = 0;
		for (int i = bestStart; i < bestStart + bestLen; i++) {
			int x = (int) Math.round(pts[i][0]);
			int z = (int) Math.round(pts[i][1]);
			if (n > 0 && xs[n - 1] == x && zs[n - 1] == z) {
				continue;
			}
			xs[n] = x;
			zs[n] = z;
			n++;
		}
		if (n < 2) {
			return null;
		}
		return new int[][]{java.util.Arrays.copyOf(xs, n), java.util.Arrays.copyOf(zs, n)};
	}

	private static Polyline2 reverse(Polyline2 line) {
		int n = line.size();
		int[] xs = new int[n];
		int[] zs = new int[n];
		for (int i = 0; i < n; i++) {
			xs[i] = line.x(n - 1 - i);
			zs[i] = line.z(n - 1 - i);
		}
		return new Polyline2(xs, zs);
	}

	private static RoadKind roadKind(OsmElement way) {
		String hw = way.tag("highway");
		if (hw != null) {
			return switch (hw) {
				case "motorway", "motorway_link" -> RoadKind.MOTORWAY;
				case "trunk", "trunk_link" -> RoadKind.TRUNK;
				case "primary", "primary_link" -> RoadKind.PRIMARY;
				case "secondary", "secondary_link" -> RoadKind.SECONDARY;
				case "tertiary", "tertiary_link" -> RoadKind.TERTIARY;
				case "unclassified", "road" -> RoadKind.UNCLASSIFIED;
				case "residential" -> RoadKind.RESIDENTIAL;
				case "living_street" -> RoadKind.LIVING_STREET;
				case "service" -> RoadKind.SERVICE;
				case "pedestrian" -> RoadKind.PEDESTRIAN;
				case "footway", "corridor", "bridleway" -> RoadKind.FOOTWAY;
				case "path" -> RoadKind.PATH;
				case "cycleway" -> RoadKind.CYCLEWAY;
				case "steps" -> RoadKind.STEPS;
				case "track" -> RoadKind.TRACK;
				default -> null;
			};
		}
		String rail = way.tag("railway");
		if ("rail".equals(rail) || "light_rail".equals(rail) || "tram".equals(rail)) {
			return RoadKind.RAIL;
		}
		String mm = way.tag("man_made");
		if ("pier".equals(mm)) {
			return RoadKind.PIER;
		}
		if ("breakwater".equals(mm) || "groyne".equals(mm)) {
			return RoadKind.BREAKWATER;
		}
		return null;
	}

	private static int defaultWidthDm(RoadKind kind, boolean historic, OsmElement way) {
		Double lanes = parseNumber(way.tag("lanes"));
		if (lanes != null && lanes >= 1 && lanes <= 8 && kind.carriesCars()) {
			return (int) Math.round(lanes * 32 + 10);
		}
		return switch (kind) {
			case MOTORWAY -> 140;
			case TRUNK -> 120;
			case PRIMARY -> historic ? 80 : 100;
			case SECONDARY -> historic ? 70 : 90;
			case TERTIARY -> historic ? 60 : 80;
			case UNCLASSIFIED, RESIDENTIAL -> historic ? 50 : 65;
			case LIVING_STREET -> 50;
			case SERVICE -> 40;
			case PEDESTRIAN -> historic ? 50 : 60;
			case FOOTWAY, PATH, CYCLEWAY, STEPS -> 20;
			case TRACK -> 30;
			case RAIL -> 40;
			case PIER -> 50;
			case BREAKWATER -> 80;
			default -> 40;
		};
	}

	private static Surface surface(String tag) {
		if (tag == null) {
			return Surface.DEFAULT;
		}
		return switch (tag) {
			case "asphalt", "chipseal" -> Surface.ASPHALT;
			case "paving_stones", "paved", "stone", "marble" -> Surface.PAVING_STONES;
			case "sett", "cobblestone", "unhewn_cobblestone" -> Surface.SETT;
			case "concrete", "concrete:plates", "concrete:lanes" -> Surface.CONCRETE;
			case "unpaved", "dirt", "earth", "ground", "compacted", "mud" -> Surface.UNPAVED;
			case "gravel", "fine_gravel", "pebblestone" -> Surface.GRAVEL;
			case "sand" -> Surface.SAND;
			case "grass", "grass_paver" -> Surface.GRASS;
			case "wood" -> Surface.WOOD;
			default -> Surface.DEFAULT;
		};
	}

	// ------------------------------------------------------------------ areas

	private List<Area> buildAreas() {
		List<Area> out = new ArrayList<>();
		for (OsmElement way : osm.ways.values()) {
			if (way.has("building")) {
				continue;
			}
			AreaKind kind = areaKind(way);
			if (kind == null) {
				continue;
			}
			Polygon2 shape = polygonFromWay(way);
			if (shape == null) {
				continue;
			}
			addArea(out, way.id, way, kind, shape);
		}
		for (OsmElement rel : osm.relations) {
			if (rel.has("building") || !"multipolygon".equals(rel.tag("type"))) {
				continue;
			}
			AreaKind kind = areaKind(rel);
			if (kind == null) {
				continue;
			}
			int[] failures = {0};
			Polygon2 shape = polygonFromRelation(rel, failures);
			if (shape == null) {
				stats.areasSkipped++;
				continue;
			}
			addArea(out, -rel.id, rel, kind, shape);
		}
		for (Area a : country.areas) {
			if (overlapsRegion(a.shape().minX, a.shape().minZ, a.shape().maxX, a.shape().maxZ)) {
				out.add(a);
				count(stats.areaKinds, a.kind());
			}
		}
		// draw low priority first so the generator can let later areas win
		out.sort((a, b) -> Integer.compare(a.kind().priority(), b.kind().priority()));
		return out;
	}

	private void addArea(List<Area> out, long ref, OsmElement e, AreaKind kind, Polygon2 shape) {
		if (!overlapsRegion(shape.minX, shape.minZ, shape.maxX, shape.maxZ)) {
			return;
		}
		double[] c = shape.centroid();
		int flags = (inComune(c[0], c[1]) ? CityEnums.FLAG_IN_COMUNE : 0) | (isHistoric(c[0], c[1]) ? CityEnums.FLAG_HISTORIC_CENTRE : 0);
		out.add(new Area(ref, kind, shape, str(e.tag("name")), flags));
		count(stats.areaKinds, kind);
	}

	private static AreaKind areaKind(OsmElement e) {
		String hw = e.tag("highway");
		String areaHw = e.tag("area:highway");
		if (("pedestrian".equals(hw) && "yes".equals(e.tag("area"))) || "pedestrian".equals(areaHw)
				|| "square".equals(e.tag("place"))) {
			return AreaKind.PEDESTRIAN;
		}
		String mm = e.tag("man_made");
		if ("pier".equals(mm)) {
			return AreaKind.PIER;
		}
		if ("breakwater".equals(mm) || "groyne".equals(mm)) {
			return AreaKind.BREAKWATER;
		}
		String amenity = e.tag("amenity");
		if ("parking".equals(amenity)) {
			return AreaKind.PARKING;
		}
		if ("marketplace".equals(amenity)) {
			return AreaKind.PEDESTRIAN;
		}
		if ("grave_yard".equals(amenity)) {
			return AreaKind.CEMETERY;
		}
		String leisure = e.tag("leisure");
		if (leisure != null) {
			switch (leisure) {
				case "park", "recreation_ground", "common" -> {
					return AreaKind.PARK;
				}
				case "garden" -> {
					return AreaKind.GARDEN;
				}
				case "playground" -> {
					return AreaKind.PLAYGROUND;
				}
				case "pitch", "track", "sports_centre", "stadium" -> {
					return AreaKind.PITCH;
				}
				case "marina" -> {
					return AreaKind.HARBOUR;
				}
				default -> {
				}
			}
		}
		String natural = e.tag("natural");
		if (natural != null) {
			switch (natural) {
				case "water", "bay" -> {
					return "bay".equals(natural) ? null : AreaKind.WATER;
				}
				case "wetland" -> {
					return AreaKind.WETLAND;
				}
				case "beach", "shingle" -> {
					return AreaKind.BEACH;
				}
				case "sand" -> {
					return AreaKind.SAND;
				}
				case "scrub", "heath" -> {
					return AreaKind.SCRUB;
				}
				case "wood" -> {
					return AreaKind.FOREST;
				}
				case "grassland" -> {
					return AreaKind.MEADOW;
				}
				case "bare_rock", "rock", "scree", "cliff" -> {
					return AreaKind.BARE_ROCK;
				}
				default -> {
				}
			}
		}
		if ("riverbank".equals(e.tag("waterway")) || "dock".equals(e.tag("waterway"))) {
			return AreaKind.WATER;
		}
		String landuse = e.tag("landuse");
		if (landuse != null) {
			return switch (landuse) {
				case "residential" -> AreaKind.RESIDENTIAL;
				case "commercial" -> AreaKind.COMMERCIAL;
				case "retail" -> AreaKind.RETAIL;
				case "industrial", "port" -> "port".equals(landuse) ? AreaKind.HARBOUR : AreaKind.INDUSTRIAL;
				case "railway" -> AreaKind.RAILWAY;
				case "military" -> AreaKind.MILITARY;
				case "construction" -> AreaKind.CONSTRUCTION;
				case "brownfield", "landfill" -> AreaKind.BROWNFIELD;
				case "farmland", "farmyard", "greenhouse_horticulture" -> AreaKind.FARMLAND;
				case "vineyard" -> AreaKind.VINEYARD;
				case "orchard", "plant_nursery" -> AreaKind.ORCHARD;
				case "meadow", "greenfield" -> AreaKind.MEADOW;
				case "grass", "village_green", "flowerbed" -> AreaKind.GRASS;
				case "forest" -> AreaKind.FOREST;
				case "cemetery" -> AreaKind.CEMETERY;
				case "salt_pond" -> AreaKind.SALT_POND;
				case "basin", "reservoir" -> AreaKind.WATER;
				case "allotments" -> AreaKind.GARDEN;
				case "recreation_ground" -> AreaKind.PARK;
				case "quarry" -> AreaKind.BARE_ROCK;
				default -> null;
			};
		}
		return null;
	}

	// ------------------------------------------------------------------ barriers

	private List<Barrier> buildBarriers() {
		List<Barrier> out = new ArrayList<>();
		for (OsmElement way : osm.ways.values()) {
			String barrier = way.tag("barrier");
			String historic = way.tag("historic");
			BarrierKind kind = null;
			if ("city_wall".equals(barrier) || "city_walls".equals(historic)) {
				kind = BarrierKind.CITY_WALL;
			} else if ("wall".equals(barrier)) {
				kind = BarrierKind.WALL;
			} else if ("retaining_wall".equals(barrier)) {
				kind = BarrierKind.RETAINING_WALL;
			} else if ("fence".equals(barrier)) {
				kind = BarrierKind.FENCE;
			} else if ("hedge".equals(barrier)) {
				kind = BarrierKind.HEDGE;
			}
			if (kind == null || way.has("building")) {
				continue;
			}
			int[][] c = coordsPartial(way.refs);
			if (c == null) {
				continue;
			}
			Polyline2 line = new Polyline2(c[0], c[1]);
			if (!overlapsRegion(line.minX, line.minZ, line.maxX, line.maxZ)) {
				continue;
			}
			Double h = parseMetres(way.tag("height"));
			int height = h != null && h > 0.5 && h < 30 ? (int) Math.round(h) : switch (kind) {
				case CITY_WALL -> 7;
				case HEDGE -> 2;
				default -> 2;
			};
			double mx = (line.minX + line.maxX) / 2.0;
			double mz = (line.minZ + line.maxZ) / 2.0;
			out.add(new Barrier(way.id, kind, line, height, inComune(mx, mz) ? CityEnums.FLAG_IN_COMUNE : 0));
			count(stats.barrierKinds, kind);
		}
		for (Barrier b : country.barriers) {
			if (overlapsRegion(b.line().minX, b.line().minZ, b.line().maxX, b.line().maxZ)) {
				out.add(b);
				count(stats.barrierKinds, b.kind());
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ POIs and addresses

	/** Uniform grid over building bounding boxes for point lookups. */
	static final class BuildingGrid {
		static final int CELL = 64;
		private final Map<Long, List<Integer>> cells = new HashMap<>();
		private final List<Building> buildings;

		BuildingGrid(List<Building> buildings) {
			this.buildings = buildings;
			for (int i = 0; i < buildings.size(); i++) {
				Polygon2 s = buildings.get(i).shape();
				int cx0 = Math.floorDiv(s.minX / 10, CELL), cx1 = Math.floorDiv(s.maxX / 10, CELL);
				int cz0 = Math.floorDiv(s.minZ / 10, CELL), cz1 = Math.floorDiv(s.maxZ / 10, CELL);
				for (int cx = cx0; cx <= cx1; cx++) {
					for (int cz = cz0; cz <= cz1; cz++) {
						cells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(i);
					}
				}
			}
		}

		private static long key(int cx, int cz) {
			return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
		}

		int find(double xdm, double zdm) {
			List<Integer> list = cells.get(key(Math.floorDiv((int) Math.floor(xdm / 10), CELL), Math.floorDiv((int) Math.floor(zdm / 10), CELL)));
			if (list == null) {
				return -1;
			}
			for (int i : list) {
				if (buildings.get(i).shape().contains(xdm, zdm)) {
					return i;
				}
			}
			return -1;
		}
	}

	private List<Poi> buildPois(List<Building> buildings, BuildingGrid grid) {
		List<Poi> out = new ArrayList<>();
		for (OsmElement node : osm.taggedNodes) {
			PoiKind kind = poiKind(node);
			if (kind == null) {
				if (node.has("addr:housenumber")) {
					stats.addressNodes++;
				}
				continue;
			}
			if (kind == PoiKind.TRAFFIC_SIGNALS || kind == PoiKind.CROSSING || kind == PoiKind.WINDMILL || kind == PoiKind.BENCH
					|| kind == PoiKind.QUARTIERE) {
				continue; // appended at the end, so the indices of the other places stay as in earlier datasets
			}
			double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
			addPoi(out, node.id, node, kind, b[0] * 10, b[1] * 10, grid);
		}
		for (OsmElement way : osm.ways.values()) {
			PoiKind kind = poiKind(way);
			if (kind == null || kind == PoiKind.WINDMILL || kind == PoiKind.BENCH || kind == PoiKind.QUARTIERE) {
				continue;
			}
			Polygon2 shape = polygonFromWay(way);
			if (shape == null) {
				continue;
			}
			double[] c = shape.centroid();
			addPoi(out, way.id, way, kind, c[0], c[1], grid);
		}
		for (PoiKind late : new PoiKind[]{PoiKind.TRAFFIC_SIGNALS, PoiKind.CROSSING, PoiKind.WINDMILL}) {
			for (OsmElement node : osm.taggedNodes) {
				if (poiKind(node) == late) {
					double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
					addPoi(out, node.id, node, late, b[0] * 10, b[1] * 10, grid);
				}
			}
		}
		// windmills drawn as buildings (closed ways): one place at the centre of the tower
		for (OsmElement way : osm.ways.values()) {
			if (poiKind(way) == PoiKind.WINDMILL) {
				Polygon2 shape = polygonFromWay(way);
				if (shape != null) {
					double[] c = shape.centroid();
					addPoi(out, way.id, way, PoiKind.WINDMILL, c[0], c[1], grid);
				}
			}
		}
		// public benches (v0.3.0), last of all so that every earlier index stays the same
		for (OsmElement node : osm.taggedNodes) {
			if (poiKind(node) == PoiKind.BENCH) {
				double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
				addPoi(out, node.id, node, PoiKind.BENCH, b[0] * 10, b[1] * 10, grid);
			}
		}
		// neighbourhoods, hamlets and towns (v0.6.0), after the benches for the same reason
		for (OsmElement node : osm.taggedNodes) {
			if (poiKind(node) == PoiKind.QUARTIERE) {
				double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
				addPoi(out, node.id, node, PoiKind.QUARTIERE, b[0] * 10, b[1] * 10, grid);
			}
		}
		// the contrade, the hamlets and the bagli of the country, those OSM does not name already
		long ref = COUNTRY_REF + 2_000_000;
		Map<String, List<int[]>> known = new HashMap<>();
		for (Poi p : out) {
			if (p.kind() == PoiKind.QUARTIERE && p.name() >= 0) {
				known.computeIfAbsent(plain(names().get(p.name())), k -> new ArrayList<>()).add(new int[] {p.xDm(), p.zDm()});
			}
		}
		for (Campagna.Name n : country.names) {
			ref++;
			boolean place = switch (n.code()) {
				case "L001", "L002", "L006", "L007", "L008", "L009" -> n.text().indexOf(' ') > 0 || !WORDS.contains(n.text());
				case "L003" -> n.text().startsWith("Baglio ") || n.text().startsWith("Torre ") || n.text().startsWith("Villa ") || n.text().startsWith("Masseria ");
				default -> false;
			};
			if (!place || !inRegion(n.xDm(), n.zDm())) {
				continue;
			}
			List<int[]> same = known.computeIfAbsent(plain(n.text()), k -> new ArrayList<>());
			if (same.stream().anyMatch(s -> Math.hypot(s[0] - n.xDm(), s[1] - n.zDm()) < 15_000)) {
				continue;
			}
			same.add(new int[] {n.xDm(), n.zDm()});
			out.add(new Poi(ref, PoiKind.QUARTIERE, n.xDm(), n.zDm(), str(n.text()), -1, -1, -1, 0));
		}
		return out;
	}

	/** Words of the map that by themselves name nothing: what is left of a name written over many lines. */
	private static final java.util.Set<String> WORDS = java.util.Set.of("Montagna", "Monte", "Monti", "Del", "Della", "Di", "Valle", "Acqua", "Rocca", "Don", "Rocche", "Bosco", "Comune", "Bacino", "Pile", "Torre", "Forche",
			"Madonna", "Buona", "Piana", "Dagala", "Fonda", "Timpone", "Costa", "Fontanelle", "Aeroporto", "Conca", "Trinita", "Giovanna", "Giovanni", "Mandra", "Serra", "Serre", "Pizzo", "Punta", "Portella", "Cozzo", "Poggio",
			"Sottana", "Soprana", "Grande", "Piccolo", "Piccola", "Vecchia", "Vecchio", "Nuova", "Nuovo", "Alta", "Bassa", "Lido", "Porto", "Molo", "Isola", "Isole", "Scoglio", "Scogli", "Caletta", "Cala", "Spiaggia", "Pern",
			"Filippo", "Giacomo", "Rosalia", "Teresa", "Santi", "Scavi", "Monaco", "Aquila", "Porcello", "Abita", "Tamaio", "Vallone", "Lago", "Fiume", "Torrente", "Canale", "Contrada", "Pianura", "Colle", "Passo");

	private static String plain(String name) {
		String n = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
		return n.replaceFirst("^(contrada|c\\.da|frazione|localita) ", "").trim();
	}

	/** The strings of the dataset so far, by their index. */
	private List<String> names() {
		return new ArrayList<>(stringIndex.keySet());
	}

	/** What stands in the streets, from the nodes of the map (Fixtures), in the order of the file. */
	private List<CityFeatures.Fixture> buildFixtures() {
		List<CityFeatures.Fixture> out = new ArrayList<>();
		java.util.Map<String, Integer> found = new java.util.TreeMap<>();
		for (OsmElement node : osm.taggedNodes) {
			Fixtures.Known known = Fixtures.of(node);
			if (known == null) {
				continue;
			}
			double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
			if (b[0] < regionMinX || b[0] > regionMaxX || b[1] < regionMinZ || b[1] > regionMaxZ) {
				continue;
			}
			int flags = (inComune(b[0] * 10, b[1] * 10) ? CityEnums.FLAG_IN_COMUNE : 0) | (isHistoric(b[0] * 10, b[1] * 10) ? CityEnums.FLAG_HISTORIC_CENTRE : 0);
			out.add(new CityFeatures.Fixture(node.id, str(known.what()), (int) Math.round(b[0] * 10), (int) Math.round(b[1] * 10), str(known.note()), flags));
			found.merge(known.what(), 1, Integer::sum);
		}
		long ref = COUNTRY_REF + 1_000_000;
		for (Campagna.Point p : country.points) {
			ref++;
			if (inRegion(p.xDm(), p.zDm())) {
				out.add(new CityFeatures.Fixture(ref, str(p.what()), p.xDm(), p.zDm(), -1, 0));
				found.merge(p.what(), 1, Integer::sum);
			}
		}
		System.out.println("Arredi di strada: " + out.size() + " " + found);
		return out;
	}

	private void addPoi(List<Poi> out, long ref, OsmElement e, PoiKind kind, double xdm, double zdm, BuildingGrid grid) {
		if (xdm / 10 < regionMinX || xdm / 10 > regionMaxX || zdm / 10 < regionMinZ || zdm / 10 > regionMaxZ) {
			return;
		}
		int building = grid.find(xdm, zdm);
		boolean inside = inComune(xdm, zdm);
		int flags = (inside ? CityEnums.FLAG_IN_COMUNE : 0) | (isHistoric(xdm, zdm) ? CityEnums.FLAG_HISTORIC_CENTRE : 0);
		out.add(new Poi(ref, kind, (int) Math.round(xdm), (int) Math.round(zdm), str(e.tag("name")), building,
				str(e.tag("addr:street")), str(e.tag("addr:housenumber")), flags));
		count(stats.poiKinds, kind);
		if (inside) {
			stats.poisInComune++;
		}
	}

	/** Address-only nodes give their street and number to the lot that contains them (replacing synthetic numbers). */
	private List<Building> assignAddresses(List<Building> buildings, BuildingGrid grid) {
		List<Building> result = new ArrayList<>(buildings);
		for (OsmElement node : osm.taggedNodes) {
			String number = node.tag("addr:housenumber");
			String street = node.tag("addr:street");
			if (number == null || street == null || poiKind(node) != null) {
				continue;
			}
			double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
			int idx = grid.find(b[0] * 10, b[1] * 10);
			if (idx < 0) {
				continue;
			}
			Building old = result.get(idx);
			int lotIndex = old.lotAt((int) Math.floor(b[0]), (int) Math.floor(b[1]));
			List<it.trapanimafia.world.city.CityFeatures.Lot> lots = new ArrayList<>(old.lots());
			it.trapanimafia.world.city.CityFeatures.Lot lot = lots.get(lotIndex);
			if (!lot.synthetic()) {
				continue;
			}
			lots.set(lotIndex, new it.trapanimafia.world.city.CityFeatures.Lot(lot.seedXDm(), lot.seedZDm(), lot.doorX(), lot.doorZ(),
					str(street), str(number), lot.levelsDelta(), lot.style(), false));
			result.set(idx, new Building(old.osmRef(), old.kind(), old.shape(), old.height(), old.levels(), old.roof(),
					old.heightSource(), old.name(), old.street() >= 0 ? old.street() : str(street),
					old.houseNumber() >= 0 ? old.houseNumber() : str(number), old.landmark(), old.flags(), List.copyOf(lots)));
			stats.addressesAssigned++;
		}
		return result;
	}

	/** OSM place types imported as neighbourhoods and towns (squares are areas, localities too many). */
	private static final java.util.Set<String> PLACES = java.util.Set.of("suburb", "quarter", "neighbourhood", "hamlet", "village", "town", "city");

	static PoiKind poiKind(OsmElement e) {
		String place = e.tag("place");
		if (place != null && PLACES.contains(place) && e.has("name")) {
			return PoiKind.QUARTIERE;
		}
		String amenity = e.tag("amenity");
		if (amenity != null) {
			PoiKind k = switch (amenity) {
				case "bar" -> PoiKind.BAR;
				case "cafe" -> PoiKind.CAFE;
				case "restaurant" -> PoiKind.RESTAURANT;
				case "fast_food", "food_court" -> PoiKind.FAST_FOOD;
				case "ice_cream" -> PoiKind.ICE_CREAM;
				case "pub", "biergarten", "nightclub" -> PoiKind.PUB;
				case "pharmacy" -> PoiKind.PHARMACY;
				case "bank" -> PoiKind.BANK;
				case "atm" -> PoiKind.ATM;
				case "post_office" -> PoiKind.POST_OFFICE;
				case "school" -> PoiKind.SCHOOL;
				case "kindergarten", "childcare" -> PoiKind.KINDERGARTEN;
				case "university", "college" -> PoiKind.UNIVERSITY;
				case "hospital" -> PoiKind.HOSPITAL;
				case "clinic" -> PoiKind.CLINIC;
				case "doctors" -> PoiKind.DOCTORS;
				case "dentist" -> PoiKind.DENTIST;
				case "place_of_worship", "monastery" -> PoiKind.PLACE_OF_WORSHIP;
				case "police" -> PoiKind.POLICE;
				case "fire_station" -> PoiKind.FIRE_STATION;
				case "townhall" -> PoiKind.TOWNHALL;
				case "courthouse" -> PoiKind.COURTHOUSE;
				case "prison" -> PoiKind.PRISON;
				case "library" -> PoiKind.LIBRARY;
				case "theatre", "arts_centre" -> PoiKind.THEATRE;
				case "cinema" -> PoiKind.CINEMA;
				case "fuel" -> PoiKind.FUEL;
				case "bus_station" -> PoiKind.BUS_STATION;
				case "ferry_terminal" -> PoiKind.FERRY_TERMINAL;
				case "marketplace" -> PoiKind.MARKETPLACE;
				case "fountain" -> PoiKind.FOUNTAIN;
				case "bench" -> PoiKind.BENCH;
				case "community_centre", "social_facility", "public_building", "townhall;courthouse" -> PoiKind.AMENITY_OTHER;
				default -> null;
			};
			if (k != null) {
				return k;
			}
		}
		String shop = e.tag("shop");
		if (shop != null && !shop.equals("no") && !shop.equals("vacant")) {
			return switch (shop) {
				case "bakery" -> PoiKind.BAKERY;
				case "pastry", "confectionery", "chocolate" -> PoiKind.PASTRY;
				case "seafood", "fish" -> PoiKind.FISHMONGER;
				case "butcher" -> PoiKind.BUTCHER;
				case "greengrocer", "farm" -> PoiKind.GREENGROCER;
				case "supermarket" -> PoiKind.SUPERMARKET;
				case "convenience", "general", "grocery" -> PoiKind.CONVENIENCE;
				case "tobacco", "e-cigarette" -> PoiKind.TOBACCO;
				case "clothes", "boutique", "fashion" -> PoiKind.CLOTHES;
				case "shoes" -> PoiKind.SHOES;
				case "hairdresser", "barber" -> PoiKind.HAIRDRESSER;
				case "beauty", "cosmetics", "perfumery" -> PoiKind.BEAUTY;
				case "hardware", "doityourself", "trade" -> PoiKind.HARDWARE;
				case "electronics", "mobile_phone", "computer" -> PoiKind.ELECTRONICS;
				case "books", "stationery" -> PoiKind.BOOKS;
				case "newsagent", "kiosk" -> PoiKind.NEWSAGENT;
				case "jewelry" -> PoiKind.JEWELRY;
				case "furniture", "interior_decoration" -> PoiKind.FURNITURE;
				case "car_repair", "tyres", "motorcycle_repair" -> PoiKind.CAR_REPAIR;
				case "car", "motorcycle" -> PoiKind.CAR_DEALER;
				case "bicycle" -> PoiKind.BICYCLE;
				case "florist", "garden_centre" -> PoiKind.FLORIST;
				case "gift", "souvenir", "art", "craft" -> PoiKind.GIFT;
				case "optician" -> PoiKind.OPTICIAN;
				case "laundry", "dry_cleaning" -> PoiKind.LAUNDRY;
				case "estate_agent" -> PoiKind.ESTATE_AGENT;
				case "travel_agency" -> PoiKind.TRAVEL_AGENCY;
				case "wine", "alcohol", "beverages" -> PoiKind.WINE;
				case "deli", "cheese", "dairy" -> PoiKind.DELI;
				default -> PoiKind.SHOP_OTHER;
			};
		}
		String tourism = e.tag("tourism");
		if (tourism != null) {
			PoiKind k = switch (tourism) {
				case "hotel", "motel" -> PoiKind.HOTEL;
				case "guest_house", "hostel", "apartment", "bed_and_breakfast", "chalet" -> PoiKind.GUEST_HOUSE;
				case "museum", "gallery" -> PoiKind.MUSEUM;
				case "attraction" -> PoiKind.ATTRACTION;
				case "viewpoint" -> PoiKind.VIEWPOINT;
				case "artwork" -> PoiKind.MONUMENT;
				case "information", "picnic_site", "camp_site", "caravan_site" -> null;
				default -> PoiKind.TOURISM_OTHER;
			};
			if (k != null) {
				return k;
			}
		}
		String historic = e.tag("historic");
		if (historic != null && !historic.equals("no")) {
			return switch (historic) {
				case "monument", "statue" -> PoiKind.MONUMENT;
				case "memorial", "wayside_shrine", "wayside_cross" -> PoiKind.MEMORIAL;
				case "city_walls", "boundary_stone", "milestone" -> null;
				default -> PoiKind.HISTORIC;
			};
		}
		String office = e.tag("office");
		if (office != null) {
			return switch (office) {
				case "lawyer" -> PoiKind.LAWYER;
				case "notary" -> PoiKind.NOTARY;
				default -> PoiKind.OFFICE;
			};
		}
		if (e.has("craft")) {
			return PoiKind.CRAFT;
		}
		String leisure = e.tag("leisure");
		if (leisure != null) {
			PoiKind k = switch (leisure) {
				case "sports_centre" -> PoiKind.SPORTS_CENTRE;
				case "fitness_centre" -> PoiKind.GYM;
				case "stadium" -> PoiKind.STADIUM;
				case "marina" -> PoiKind.MARINA;
				case "beach_resort" -> PoiKind.BEACH_RESORT;
				default -> null;
			};
			if (k != null) {
				return k;
			}
		}
		if ("station".equals(e.tag("railway")) || ("station".equals(e.tag("public_transport")) && e.has("railway"))) {
			return PoiKind.TRAIN_STATION;
		}
		if ("bus_stop".equals(e.tag("highway"))) {
			return PoiKind.BUS_STOP;
		}
		if ("traffic_signals".equals(e.tag("highway"))) {
			return PoiKind.TRAFFIC_SIGNALS;
		}
		if ("crossing".equals(e.tag("highway"))) {
			return PoiKind.CROSSING;
		}
		if ("windmill".equals(e.tag("man_made"))) {
			return PoiKind.WINDMILL;
		}
		return null;
	}

	// ------------------------------------------------------------------ parsing

	static Double parseMetres(String raw) {
		if (raw == null) {
			return null;
		}
		String s = raw.trim().toLowerCase(Locale.ROOT).replace(',', '.').replace("m", "").trim();
		try {
			return Double.parseDouble(s);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	static Double parseNumber(String raw) {
		if (raw == null) {
			return null;
		}
		try {
			return Double.parseDouble(raw.trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static int parseLayer(String raw) {
		Double d = parseNumber(raw);
		return d == null ? 0 : (int) Math.max(-5, Math.min(5, Math.round(d)));
	}

	static long mixHash(long v) {
		long h = v * 0x9E3779B97F4A7C15L;
		h ^= h >>> 31;
		h *= 0xBF58476D1CE4E5B9L;
		return h ^ (h >>> 29);
	}
}
