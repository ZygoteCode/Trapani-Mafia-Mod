package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Storeys;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The houses as they are and not as one guesses them (TF-15, TF-4, TF-9): every lot gets the height of its terrace or its
 * eaves from the laser or from the technical map ({@link HeightGrid}), the building the roof the laser sees on it, its epoch
 * ({@link Zones}) and its storeys ({@link Storeys}); the courtyards the laser sees inside the blocks of the old town are
 * opened. Where nobody has measured, a house is as high as the measured ones round it.
 * <p>
 * The lots, their seeds and their doors stay what they were: the homes of the citizens are saved by them.
 */
final class HouseMeasures {
	/** Lower than this nothing is a house: a wall, a car, a hedge. */
	private static final float LOW = 2.2f;
	/** How far from its door the part of a lot goes that one sees from the street, in blocks. */
	private static final double FRONT = 9;
	/** The depth of the houses round a courtyard, at least, and of the light well the laser's footprint blurs, in decimetres. */
	private static final double BODY = 35, BLUR = 25;

	private final HeightGrid grid;
	int laser, map, guessed, sloping, opened;
	double openedArea;
	final Map<Epoch, Integer> epochs = new java.util.TreeMap<>();

	HouseMeasures(HeightGrid grid) {
		this.grid = grid;
	}

	/** What the surveys say of one building. */
	private static final class Survey {
		int[] x, z, lot;
		double[] edge;
		float[] high;
		int count;
		boolean byLaser, known;
		int[] lotDm;
		/** The height of most of it, in metres; 0 when unknown. */
		double typical;
	}

	/**
	 * @param shed     whether a building stands on the land of a port or of an industrial estate
	 * @param keepRoof whether OSM tells the shape of its roof
	 * @param skip     the buildings with a plan of their own, whose outline and height are drawn by hand
	 */
	List<Building> apply(List<Building> buildings, IntPredicate shed, IntPredicate keepRoof, Set<Integer> skip) {
		int n = buildings.size();
		double[][] centres = new double[n][];
		Map<Long, List<Integer>> cells = new HashMap<>();
		for (int i = 0; i < n; i++) {
			centres[i] = buildings.get(i).shape().centroid();
			cells.computeIfAbsent(cell(centres[i], 0, 0), k -> new ArrayList<>()).add(i);
		}
		Survey[] surveys = new Survey[n];
		for (int i = 0; i < n; i++) {
			surveys[i] = grid == null ? new Survey() : survey(buildings.get(i));
		}
		List<Building> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			Building b = buildings.get(i);
			Epoch epoch = Zones.of(centres[i][0] / 10, centres[i][1] / 10, b.kind(), Zones.historic(b.flags()), shed.test(i), density(i, buildings, centres, cells));
			if (b.landmark() != Landmark.NONE || skip.contains(i)) {
				out.add(with(b, b.shape(), b.height(), b.levels(), b.roof(), b.heightSource(), b.lots(), epoch));
				continue;
			}
			epochs.merge(epoch, 1, Integer::sum);
			Survey s = surveys[i];
			if (!s.known) {
				out.add(guess(b, epoch, i, centres, cells, surveys));
				guessed++;
				continue;
			}
			RoofShape roof = roof(b, s, epoch, keepRoof.test(i));
			Polygon2 shape = s.byLaser && roof == RoofShape.FLAT ? open(b, s) : b.shape();
			out.add(storeys(b, shape, roof, s.byLaser ? HeightSource.LASER : HeightSource.MAP, s.typical, s.lotDm, epoch));
			if (s.byLaser) {
				laser++;
			} else {
				map++;
			}
		}
		return out;
	}

	private static Building with(Building b, Polygon2 shape, int height, int levels, RoofShape roof, HeightSource source, List<Lot> lots, Epoch epoch) {
		return new Building(b.osmRef(), b.kind(), shape, height, levels, roof, source, b.name(), b.street(), b.houseNumber(), b.landmark(), b.flags(),
				List.copyOf(lots), epoch);
	}

	// ------------------------------------------------------------------ the heights

	private Survey survey(Building b) {
		Survey s = new Survey();
		Polygon2 p = b.shape();
		List<int[]> at = new ArrayList<>();
		MapHouses.cells(p, (x, z) -> at.add(new int[] {x, z}));
		s.count = at.size();
		if (s.count == 0) {
			return s;
		}
		int seen = 0, drawn = 0;
		float[] l = new float[s.count], m = new float[s.count];
		for (int k = 0; k < s.count; k++) {
			l[k] = grid.laser(at.get(k)[0], at.get(k)[1]);
			m[k] = grid.map(at.get(k)[0], at.get(k)[1]);
			seen += Float.isNaN(l[k]) ? 0 : 1;
			drawn += Float.isNaN(m[k]) ? 0 : 1;
		}
		s.byLaser = seen * 10 >= s.count * 6;
		s.high = s.byLaser ? l : m;
		if (!s.byLaser && drawn * 4 < s.count) {
			return s;
		}
		s.x = new int[s.count];
		s.z = new int[s.count];
		s.lot = new int[s.count];
		s.edge = new double[s.count];
		for (int k = 0; k < s.count; k++) {
			s.x[k] = at.get(k)[0];
			s.z[k] = at.get(k)[1];
			s.lot[k] = b.lotAt(s.x[k], s.z[k]);
			s.edge[k] = p.distanceToEdge(s.x[k] * 10.0 + 5, s.z[k] * 10.0 + 5);
		}
		double all = median(s, -1, null);
		if (Double.isNaN(all)) {
			return s;
		}
		s.known = true;
		s.typical = all;
		s.lotDm = new int[b.lots().size()];
		for (int li = 0; li < s.lotDm.length; li++) {
			double front = median(s, li, b.lots().get(li));
			if (Double.isNaN(front)) {
				front = median(s, li, null);
			}
			s.lotDm[li] = (int) Math.round(Math.clamp(Double.isNaN(front) ? all : front, 2.5, 60) * 10);
		}
		return s;
	}

	/**
	 * The height of most of a lot (-1: of the whole building), a metre inside its walls where there is room, NaN when there is
	 * too little of it; only the part near the door when one is given.
	 */
	private static double median(Survey s, int lot, Lot door) {
		for (double inside = 10; inside >= 0; inside -= 10) {
			float[] v = new float[s.count];
			int n = 0;
			for (int k = 0; k < s.count; k++) {
				if ((lot < 0 || s.lot[k] == lot) && s.high[k] >= LOW && s.edge[k] >= inside
						&& (door == null || Math.hypot(s.x[k] - door.doorX(), s.z[k] - door.doorZ()) <= FRONT)) {
					v[n++] = s.high[k];
				}
			}
			if (n >= 6 || inside == 0 && n >= 3) {
				Arrays.sort(v, 0, n);
				return v[n / 2];
			}
		}
		return Double.NaN;
	}

	private Building storeys(Building b, Polygon2 shape, RoofShape roof, HeightSource source, double typical, int[] lotDm, Epoch epoch) {
		int height = Math.max(Storeys.LOWEST, (int) Math.round(typical));
		List<Lot> lots = new ArrayList<>();
		for (int li = 0; li < b.lots().size(); li++) {
			Lot l = b.lots().get(li);
			lots.add(new Lot(l.seedXDm(), l.seedZDm(), l.doorX(), l.doorZ(), l.street(), l.houseNumber(), 0, l.style(), l.synthetic(), lotDm[li]));
		}
		Building measured = with(b, shape, height, 1, roof, source, lots, epoch);
		// OSM knows the storeys of some: they count when they fit the metres
		boolean told = b.heightSource() == HeightSource.TAG_LEVELS && height >= b.levels() * 2.7 && height <= b.levels() * 6.5;
		int levels = told ? b.levels() : Storeys.count(epoch, b.kind(), height);
		for (int li = 0; li < lots.size(); li++) {
			int high = measured.lotHeight(li);
			int count = told && Math.abs(high - height) <= 3 ? levels : Storeys.count(measured.lotEpoch(li), b.kind(), high);
			Lot l = lots.get(li);
			lots.set(li, new Lot(l.seedXDm(), l.seedZDm(), l.doorX(), l.doorZ(), l.street(), l.houseNumber(), count - levels, l.style(), l.synthetic(), l.heightDm()));
		}
		return with(b, shape, height, levels, roof, source, lots, epoch);
	}

	// ------------------------------------------------------------------ where nobody has measured

	private static final int[] VILLAGE = {4, 4, 5, 7, 7, 8, 8, 8, 9, 11}, COUNTRY = {3, 4, 4, 4, 5, 5, 7, 7}, TOWN = {4, 7, 7, 8, 8, 9, 10, 12, 13, 16},
			BORGO = {5, 7, 7, 8, 8, 9};

	/** A house as high as those round it, or, where there are none, as those of its kind of place; the rest stays as it was estimated. */
	private Building guess(Building b, Epoch epoch, int i, double[][] centres, Map<Long, List<Integer>> cells, Survey[] surveys) {
		if (!Zones.houses(b.kind()) || b.heightSource() != HeightSource.ESTIMATED || epoch == Epoch.WORKS) {
			return with(b, b.shape(), b.height(), b.levels(), b.roof(), b.heightSource(), b.lots(), epoch);
		}
		long hash = CityBuilder.mixHash(b.osmRef());
		List<double[]> near = new ArrayList<>(); // {distance, height}
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				for (int j : cells.getOrDefault(cell(centres[i], dx, dz), List.of())) {
					double d = Math.hypot(centres[j][0] - centres[i][0], centres[j][1] - centres[i][1]);
					if (surveys[j].known && surveys[j].count >= 40 && d < 2500) {
						near.add(new double[] {d, surveys[j].typical});
					}
				}
			}
		}
		near.sort((p, q) -> Double.compare(p[0], q[0]));
		double height;
		if (near.size() >= 5) {
			height = near.get((int) Math.floorMod(hash >> 4, Math.min(9, near.size())))[1];
		} else {
			int[] usual = switch (epoch) {
				case VILLAGE -> VILLAGE;
				case COUNTRY -> COUNTRY;
				case ERICE -> BORGO;
				default -> TOWN;
			};
			height = usual[(int) Math.floorMod(hash >> 4, usual.length)];
		}
		if (b.shape().areaSquareMetres() < 45) {
			height = Math.min(height, 5);
		}
		int[] dm = new int[b.lots().size()];
		for (int li = 0; li < dm.length; li++) {
			int roll = (int) Math.floorMod(CityBuilder.mixHash(b.osmRef() * 31 + li), 7);
			dm[li] = (int) Math.round(Math.max(3, height + (dm.length == 1 || roll > 2 ? 0 : (roll - 1) * 3)) * 10);
		}
		RoofShape roof = b.roof() != RoofShape.FLAT ? b.roof() : Zones.towns != null ? Zones.towns.roof(centres[i][0] / 10, centres[i][1] / 10, epoch, height, b.shape().areaSquareMetres(), hash)
				: tiled(epoch, height, hash) ? RoofShape.HIPPED : RoofShape.FLAT;
		return storeys(b, b.shape(), roof, HeightSource.ESTIMATED, height, dm, epoch);
	}

	/** Whether a house nobody has seen from above has a roof of tiles: always in Erice, often among the fields, some in the villages. */
	private static boolean tiled(Epoch epoch, double height, long hash) {
		return switch (epoch) {
			case ERICE -> true;
			case COUNTRY -> height < 8 && Math.floorMod(hash, 2) == 0;
			case VILLAGE -> height < 7 && Math.floorMod(hash, 4) == 0;
			default -> false;
		};
	}

	// ------------------------------------------------------------------ the roofs

	/** A roof slopes when it rises from the walls towards the middle, as the laser sees it. */
	private RoofShape roof(Building b, Survey s, Epoch epoch, boolean told) {
		if (told || b.roof() == RoofShape.NONE || b.roof() == RoofShape.DOME) {
			return b.roof();
		}
		if (!s.byLaser) {
			if (Zones.towns != null && Zones.houses(b.kind())) {
				double[] c = b.shape().centroid();
				return Zones.towns.roof(c[0] / 10, c[1] / 10, epoch, s.typical, b.shape().areaSquareMetres(), CityBuilder.mixHash(b.osmRef()));
			}
			return b.kind().isReligious() || b.kind() == BuildingKind.WAREHOUSE || b.kind() == BuildingKind.INDUSTRIAL
					|| Zones.houses(b.kind()) && tiled(epoch, s.typical, CityBuilder.mixHash(b.osmRef())) ? RoofShape.HIPPED : RoofShape.FLAT;
		}
		int n = 0;
		double sd = 0, sh = 0, sdd = 0, shh = 0, sdh = 0;
		for (int k = 0; k < s.count; k++) {
			if (s.edge[k] >= 10 && s.high[k] >= LOW) {
				double d = Math.min(60, s.edge[k]) / 10, h = s.high[k];
				n++;
				sd += d;
				sh += h;
				sdd += d * d;
				shh += h * h;
				sdh += d * h;
			}
		}
		if (n < 40) {
			return epoch == Epoch.ERICE ? RoofShape.HIPPED : RoofShape.FLAT;
		}
		double vd = sdd - sd * sd / n, vh = shh - sh * sh / n, c = sdh - sd * sh / n;
		boolean slopes = vd > 1 && vh > 1 && c / Math.sqrt(vd * vh) > 0.5 && c / vd > 0.15;
		if (slopes) {
			sloping++;
		}
		return slopes ? RoofShape.HIPPED : RoofShape.FLAT;
	}

	// ------------------------------------------------------------------ the courtyards

	/**
	 * The outline with the courtyards the laser sees in it (TF-9): where one sees the ground, or nearly, with houses all
	 * round; three blocks by three at least, and never before a door.
	 */
	private Polygon2 open(Building b, Survey s) {
		if (s.count < 120) {
			return b.shape();
		}
		Map<Long, Integer> at = new HashMap<>();
		for (int k = 0; k < s.count; k++) {
			at.put(key(s.x[k], s.z[k]), k);
		}
		Set<Long> yard = new HashSet<>();
		ArrayDeque<long[]> edge = new ArrayDeque<>();
		for (int k = 0; k < s.count; k++) {
			if (s.high[k] < LOW && s.edge[k] >= BODY && !nearDoor(b, s.x[k], s.z[k])) {
				yard.add(key(s.x[k], s.z[k]));
				edge.add(new long[] {s.x[k], s.z[k], 0});
			}
		}
		// the footprint of the laser is two metres wide: the foot of the walls looks half as high as they are
		while (!edge.isEmpty()) {
			long[] c = edge.poll();
			for (int[] d : SIDES) {
				int x = (int) c[0] + d[0], z = (int) c[1] + d[1];
				Integer k = c[2] >= 2 ? null : at.get(key(x, z));
				if (k != null && s.high[k] < s.typical * 0.38 && s.edge[k] >= BLUR && !nearDoor(b, x, z) && yard.add(key(x, z))) {
					edge.add(new long[] {x, z, c[2] + 1});
				}
			}
		}
		List<int[][]> rings = new ArrayList<>();
		Set<Long> left = new HashSet<>(yard);
		for (long start : yard) {
			if (!left.remove(start)) {
				continue;
			}
			Set<Long> part = new HashSet<>();
			ArrayDeque<Long> queue = new ArrayDeque<>(List.of(start));
			part.add(start);
			while (!queue.isEmpty()) {
				long c = queue.poll();
				for (int[] d : SIDES) {
					long next = key((int) (c >> 32) + d[0], (int) c + d[1]);
					if (left.remove(next)) {
						part.add(next);
						queue.add(next);
					}
				}
			}
			Set<Long> whole = new HashSet<>(part);
			part.removeIf(c -> !wide((int) (c >> 32), (int) (long) c, whole));
			if (part.size() >= 9) {
				outline(part, rings);
				opened++;
				openedArea += part.size();
			}
		}
		if (rings.isEmpty()) {
			return b.shape();
		}
		Polygon2 p = b.shape();
		int old = p.ringCount();
		int[][] xs = new int[old + rings.size()][], zs = new int[old + rings.size()][];
		for (int r = 0; r < old; r++) {
			xs[r] = p.ringX(r);
			zs[r] = p.ringZ(r);
		}
		for (int r = 0; r < rings.size(); r++) {
			xs[old + r] = rings.get(r)[0];
			zs[old + r] = rings.get(r)[1];
		}
		return new Polygon2(xs, zs);
	}

	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	private static boolean nearDoor(Building b, int x, int z) {
		for (Lot l : b.lots()) {
			if (Math.abs(l.doorX() - x) <= 3 && Math.abs(l.doorZ() - z) <= 3) {
				return true;
			}
		}
		return false;
	}

	/** Whether a cell is part of a piece two blocks wide and two deep of the courtyard: no slits. */
	private static boolean wide(int x, int z, Set<Long> part) {
		for (int dz = -1; dz <= 0; dz++) {
			for (int dx = -1; dx <= 0; dx++) {
				if (part.contains(key(x + dx, z + dz)) && part.contains(key(x + dx + 1, z + dz)) && part.contains(key(x + dx, z + dz + 1))
						&& part.contains(key(x + dx + 1, z + dz + 1))) {
					return true;
				}
			}
		}
		return false;
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}

	private static long cell(double[] centre, int dx, int dz) {
		return key(Math.floorDiv((int) Math.floor(centre[0] / 10), 64) + dx, Math.floorDiv((int) Math.floor(centre[1] / 10), 64) + dz);
	}

	/** The outlines of a set of cells as rings of the data, along the sides of the blocks. */
	static void outline(Set<Long> part, List<int[][]> rings) {
		// the sides with nothing beyond them, walked with the set on the right hand: from each corner, the corners after it
		Map<Long, List<Long>> next = new HashMap<>();
		for (long c : part) {
			int x = (int) (c >> 32), z = (int) c;
			int[][] corners = {{x, z}, {x + 1, z}, {x + 1, z + 1}, {x, z + 1}};
			for (int s = 0; s < 4; s++) {
				if (!part.contains(key(x + SIDES[s][0], z + SIDES[s][1]))) {
					int[] from = corners[s], to = corners[(s + 1) % 4];
					next.computeIfAbsent(key(from[0], from[1]), k -> new ArrayList<>()).add(key(to[0], to[1]));
				}
			}
		}
		while (!next.isEmpty()) {
			long start = next.keySet().iterator().next(), here = start, came = 0;
			List<long[]> corners = new ArrayList<>(); // {corner, direction it was reached by}
			do {
				List<Long> ways = next.get(here);
				long to = ways.getFirst();
				if (ways.size() > 1 && came != 0) {
					// two parts touch at this corner: keep to the one we come from
					for (long w : ways) {
						long turn = direction(here, w);
						if (turn == (came + 1) % 4 + 4) {
							to = w;
						}
					}
				}
				ways.remove(to);
				if (ways.isEmpty()) {
					next.remove(here);
				}
				long way = direction(here, to);
				if (corners.isEmpty() || corners.getLast()[1] != way) {
					corners.add(new long[] {here, way});
				}
				came = way;
				here = to;
			} while (here != start && next.containsKey(here));
			if (corners.size() > 1 && corners.getFirst()[1] == corners.getLast()[1]) {
				corners.removeFirst();
			}
			if (corners.size() >= 4) {
				int[] xs = new int[corners.size()], zs = new int[corners.size()];
				for (int k = 0; k < xs.length; k++) {
					xs[k] = (int) (corners.get(k)[0] >> 32) * 10;
					zs[k] = (int) corners.get(k)[0] * 10;
				}
				rings.add(new int[][] {xs, zs});
			}
		}
	}

	/** 4 to the east, 5 to the south, 6 to the west, 7 to the north. */
	private static long direction(long from, long to) {
		int dx = (int) (to >> 32) - (int) (from >> 32), dz = (int) to - (int) from;
		return dx > 0 ? 4 : dz > 0 ? 5 : dx < 0 ? 6 : 7;
	}

	/** How much of the ground within 120 metres is built on. */
	private static double density(int i, List<Building> buildings, double[][] centres, Map<Long, List<Integer>> cells) {
		double area = 0;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int j : cells.getOrDefault(cell(centres[i], dx, dz), List.of())) {
					if (Math.hypot(centres[j][0] - centres[i][0], centres[j][1] - centres[i][1]) < 1200) {
						area += buildings.get(j).shape().areaSquareMetres();
					}
				}
			}
		}
		return area / (Math.PI * 120 * 120);
	}
}
