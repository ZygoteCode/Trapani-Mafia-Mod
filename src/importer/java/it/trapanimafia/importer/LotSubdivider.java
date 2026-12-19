package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Splits OSM building polygons (often whole blocks in Trapani) into street-facing lots.
 * <ul>
 *   <li>Every outline edge that faces a named street receives lots every 8-11 m (historic centre) or
 *       12-16 m (elsewhere); each lot has a Voronoi seed 3 m inside the edge and a door on the edge.</li>
 *   <li>House numbers are synthetic unless OSM provides them: along each street, lots are ordered by their
 *       projection on the street axis; odd numbers on one side, even on the other (Italian convention).</li>
 * </ul>
 * Synthetic numbers are flagged so that the coverage report never presents them as real addresses.
 */
final class LotSubdivider {
	private static final int GRID = 32; // metres

	private final List<Road> roads;
	private final ToIntFunction<String> str;
	private final Map<Long, List<int[]>> segmentGrid = new HashMap<>(); // cell -> {road, segment}
	int lotsCreated, syntheticNumbers, buildingsSplit;

	LotSubdivider(List<Road> roads, ToIntFunction<String> str) {
		this.roads = roads;
		this.str = str;
		for (int r = 0; r < roads.size(); r++) {
			Road road = roads.get(r);
			if (road.name() < 0 || road.kind() == CityEnums.RoadKind.RAIL || road.kind() == CityEnums.RoadKind.PIER
					|| road.kind() == CityEnums.RoadKind.BREAKWATER) {
				continue;
			}
			for (int s = 1; s < road.line().size(); s++) {
				int x0 = Math.min(road.line().x(s - 1), road.line().x(s)) / 10 - 20;
				int x1 = Math.max(road.line().x(s - 1), road.line().x(s)) / 10 + 20;
				int z0 = Math.min(road.line().z(s - 1), road.line().z(s)) / 10 - 20;
				int z1 = Math.max(road.line().z(s - 1), road.line().z(s)) / 10 + 20;
				for (int cx = Math.floorDiv(x0, GRID); cx <= Math.floorDiv(x1, GRID); cx++) {
					for (int cz = Math.floorDiv(z0, GRID); cz <= Math.floorDiv(z1, GRID); cz++) {
						segmentGrid.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(new int[]{r, s});
					}
				}
			}
		}
	}

	private static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	/** Nearest named street segment to a point (decimetres): {road, segment, distanceDm, sideSign}. */
	private double[] nearestStreet(double px, double pz, double maxDm) {
		List<int[]> cands = segmentGrid.get(key(Math.floorDiv((int) Math.floor(px / 10), GRID), Math.floorDiv((int) Math.floor(pz / 10), GRID)));
		if (cands == null) {
			return null;
		}
		double[] best = null;
		for (int[] c : cands) {
			Road road = roads.get(c[0]);
			double ax = road.line().x(c[1] - 1), az = road.line().z(c[1] - 1);
			double bx = road.line().x(c[1]), bz = road.line().z(c[1]);
			double d = Polygon2.segmentDistance(px, pz, ax, az, bx, bz) - road.widthDm() / 2.0;
			if (d <= maxDm && (best == null || d < best[2])) {
				double side = Math.signum((bx - ax) * (pz - az) - (bz - az) * (px - ax));
				best = new double[]{c[0], c[1], d, side};
			}
		}
		return best;
	}

	private static boolean splittable(Building b) {
		if (b.landmark() != CityEnums.Landmark.NONE || b.kind().isReligious()) {
			return false;
		}
		return switch (b.kind()) {
			case GENERIC, RESIDENTIAL, APARTMENTS, TERRACE, HOUSE, COMMERCIAL, RETAIL, OFFICE, HOTEL -> true;
			default -> false;
		};
	}

	private record Pending(int buildingIndex, double seedX, double seedZ, int doorX, int doorZ, int road, double side,
						   double axisPos, int levelsDelta, int style, int osmNumber) {
	}

	/** @param doors the doors of the houses of the technical map, by their index ({@link MapHouses}): they have no other lots */
	List<Building> subdivide(List<Building> buildings, Map<Integer, List<MapHouses.Door>> doors) {
		List<List<Pending>> perBuilding = new ArrayList<>();
		for (int bi = 0; bi < buildings.size(); bi++) {
			perBuilding.add(doors.containsKey(bi) ? lotsOf(bi, buildings.get(bi), doors.get(bi)) : lotsFor(bi, buildings.get(bi)));
		}
		// house numbers per street
		Map<Integer, List<Pending>> byStreet = new HashMap<>();
		for (List<Pending> list : perBuilding) {
			for (Pending p : list) {
				if (p.road() >= 0) {
					byStreet.computeIfAbsent(roads.get(p.road()).name(), k -> new ArrayList<>()).add(p);
				}
			}
		}
		Map<Pending, String> numbers = new HashMap<>();
		for (Map.Entry<Integer, List<Pending>> e : byStreet.entrySet()) {
			double[] axis = streetAxis(e.getKey());
			List<Pending> list = new ArrayList<>(e.getValue());
			list.sort((a, b) -> Double.compare(project(a, axis), project(b, axis)));
			int odd = 1, even = 2;
			for (Pending p : list) {
				if (p.side() >= 0) {
					numbers.put(p, Integer.toString(odd));
					odd += 2;
				} else {
					numbers.put(p, Integer.toString(even));
					even += 2;
				}
			}
		}
		List<Building> out = new ArrayList<>(buildings.size());
		for (int bi = 0; bi < buildings.size(); bi++) {
			Building b = buildings.get(bi);
			List<Lot> lots = new ArrayList<>();
			for (Pending p : perBuilding.get(bi)) {
				int streetName = p.road() >= 0 ? roads.get(p.road()).name() : -1;
				boolean synthetic = true;
				int number = -1;
				if (lots.isEmpty() && b.houseNumber() >= 0) {
					number = b.houseNumber();
					streetName = b.street() >= 0 ? b.street() : streetName;
					synthetic = false;
				} else if (numbers.containsKey(p)) {
					number = str.applyAsInt(numbers.get(p));
				}
				if (synthetic && number >= 0) {
					syntheticNumbers++;
				}
				lots.add(new Lot((int) Math.round(p.seedX()), (int) Math.round(p.seedZ()), p.doorX(), p.doorZ(), streetName,
						number, p.levelsDelta(), p.style(), synthetic));
			}
			lotsCreated += lots.size();
			if (lots.size() > 1) {
				buildingsSplit++;
			}
			out.add(b.withLots(List.copyOf(lots)));
		}
		return out;
	}

	/** One lot for each door; all of one style, as the staircases of a block of flats are. */
	private List<Pending> lotsOf(int bi, Building b, List<MapHouses.Door> doors) {
		List<Pending> out = new ArrayList<>();
		int style = (int) Math.floorMod(CityBuilder.mixHash(b.osmRef()) >> 8, 256);
		for (MapHouses.Door d : doors) {
			double[] street = nearestStreet(d.x() * 10.0 + 5, d.z() * 10.0 + 5, 600);
			out.add(new Pending(bi, d.seedX(), d.seedZ(), d.x(), d.z(), street == null ? -1 : (int) street[0], street == null ? 1 : street[3], 0, 0, style, -1));
		}
		return out;
	}

	private double project(Pending p, double[] axis) {
		return (p.doorX() * 10.0 - axis[0]) * axis[2] + (p.doorZ() * 10.0 - axis[1]) * axis[3];
	}

	/** Mean point and principal direction of all vertices of a street: {mx, mz, dx, dz}. */
	private double[] streetAxis(int name) {
		double sx = 0, sz = 0;
		int n = 0;
		for (Road r : roads) {
			if (r.name() == name) {
				for (int i = 0; i < r.line().size(); i++) {
					sx += r.line().x(i);
					sz += r.line().z(i);
					n++;
				}
			}
		}
		double mx = sx / Math.max(1, n), mz = sz / Math.max(1, n);
		double cxx = 0, cxz = 0, czz = 0;
		for (Road r : roads) {
			if (r.name() == name) {
				for (int i = 0; i < r.line().size(); i++) {
					double dx = r.line().x(i) - mx, dz = r.line().z(i) - mz;
					cxx += dx * dx;
					cxz += dx * dz;
					czz += dz * dz;
				}
			}
		}
		double angle = 0.5 * Math.atan2(2 * cxz, cxx - czz);
		double dx = Math.cos(angle), dz = Math.sin(angle);
		// orient from west/north to east/south so numbering grows away from the sea front of the old town
		if (dx < -1e-9 || (Math.abs(dx) < 1e-9 && dz < 0)) {
			dx = -dx;
			dz = -dz;
		}
		return new double[]{mx, mz, dx, dz};
	}

	private List<Pending> lotsFor(int bi, Building b) {
		Polygon2 shape = b.shape();
		long hash = CityBuilder.mixHash(b.osmRef());
		boolean historic = b.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
		boolean residential = b.kind() == BuildingKind.GENERIC || b.kind() == BuildingKind.RESIDENTIAL
				|| b.kind() == BuildingKind.APARTMENTS || b.kind() == BuildingKind.TERRACE;
		List<Pending> out = new ArrayList<>();
		double area = shape.areaSquareMetres();
		if (splittable(b) && area >= 110) {
			double spacing = historic ? 80 + Math.floorMod(hash, 31) : 120 + Math.floorMod(hash, 41);
			for (int r = 0; r < shape.ringCount(); r++) {
				if (r > 0 && isHole(shape, r)) {
					continue;
				}
				int[] xs = shape.ringX(r), zs = shape.ringZ(r);
				for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
					double ax = xs[j], az = zs[j], bx = xs[i], bz = zs[i];
					double len = Math.hypot(bx - ax, bz - az);
					if (len < 45) {
						continue;
					}
					double ux = (bx - ax) / len, uz = (bz - az) / len;
					double nx = -uz, nz = ux; // candidate outward normal
					double mx = (ax + bx) / 2, mz = (az + bz) / 2;
					if (shape.contains(mx + nx * 15, mz + nz * 15)) {
						nx = -nx;
						nz = -nz;
					}
					double[] street = nearestStreet(mx + nx * 30, mz + nz * 30, 60);
					if (street == null) {
						continue;
					}
					int k = Math.max(1, (int) Math.round(len / spacing));
					for (int s = 0; s < k; s++) {
						double t = (s + 0.5) / k;
						double ex = ax + (bx - ax) * t, ez = az + (bz - az) * t;
						double sx = ex - nx * 30, sz = ez - nz * 30;
						if (!shape.contains(sx, sz)) {
							sx = ex - nx * 12;
							sz = ez - nz * 12;
							if (!shape.contains(sx, sz)) {
								continue;
							}
						}
						boolean tooClose = false;
						for (Pending p : out) {
							if (Math.hypot(p.seedX() - sx, p.seedZ() - sz) < 45) {
								tooClose = true;
								break;
							}
						}
						if (tooClose) {
							continue;
						}
						int doorX = (int) Math.floor((ex - nx * 5) / 10.0);
						int doorZ = (int) Math.floor((ez - nz * 5) / 10.0);
						double[] facing = nearestStreet(ex + nx * 30, ez + nz * 30, 80);
						int road = facing == null ? (int) street[0] : (int) facing[0];
						double side = facing == null ? street[3] : facing[3];
						long lh = CityBuilder.mixHash(b.osmRef() * 31 + out.size());
						int delta = 0;
						if (residential && b.levels() >= 2) {
							int roll = (int) Math.floorMod(lh, 5);
							delta = roll == 0 ? -1 : roll == 4 ? 1 : 0;
						}
						out.add(new Pending(bi, sx, sz, doorX, doorZ, road, side, 0, delta, (int) Math.floorMod(lh >> 8, 256), -1));
					}
				}
			}
		}
		if (out.isEmpty()) {
			double[] c = shape.centroid();
			double sx = c[0], sz = c[1];
			if (!shape.contains(sx, sz)) {
				// concave footprint: use the middle of the first edge, nudged inside
				int[] xs = shape.ringX(0), zs = shape.ringZ(0);
				sx = (xs[0] + xs[1]) / 2.0;
				sz = (zs[0] + zs[1]) / 2.0;
			}
			int[] door = doorTowardsStreet(shape, sx, sz);
			double[] street = nearestStreet(door[0] * 10.0 + 5, door[1] * 10.0 + 5, 200);
			out.add(new Pending(bi, sx, sz, door[0], door[1], street == null ? -1 : (int) street[0],
					street == null ? 1 : street[3], 0, 0, (int) Math.floorMod(hash >> 8, 256), -1));
		}
		return out;
	}

	/** The outline column closest to the nearest street (front door of single-lot buildings). */
	private int[] doorTowardsStreet(Polygon2 shape, double sx, double sz) {
		double bestD = Double.MAX_VALUE;
		int[] best = {(int) Math.floor(sx / 10), (int) Math.floor(sz / 10)};
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			double ax = xs[j], az = zs[j], bx = xs[i], bz = zs[i];
			double len = Math.hypot(bx - ax, bz - az);
			if (len < 20) {
				continue;
			}
			double mx = (ax + bx) / 2, mz = (az + bz) / 2;
			double ux = (bx - ax) / len, uz = (bz - az) / len;
			double nx = -uz, nz = ux;
			if (shape.contains(mx + nx * 15, mz + nz * 15)) {
				nx = -nx;
				nz = -nz;
			}
			double[] street = nearestStreet(mx + nx * 30, mz + nz * 30, 300);
			double d = street == null ? 1e9 : street[2];
			if (d < bestD) {
				bestD = d;
				best = new int[]{(int) Math.floor((mx - nx * 5) / 10.0), (int) Math.floor((mz - nz * 5) / 10.0)};
			}
		}
		return best;
	}

	private static boolean isHole(Polygon2 shape, int ring) {
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		double px = shape.ringX(ring)[0], pz = shape.ringZ(ring)[0];
		boolean inside = false;
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			if ((zs[i] > pz) != (zs[j] > pz)) {
				double xc = xs[i] + (pz - zs[i]) * (double) (xs[j] - xs[i]) / (zs[j] - zs[i]);
				if (px < xc) {
					inside = !inside;
				}
			}
		}
		return inside;
	}
}
