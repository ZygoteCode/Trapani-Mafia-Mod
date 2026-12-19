package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.LandMask;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The promenades by the sea as they are, the Lungomare Dante Alighieri before all: a wall holds the street up over the shore; the
 * carriageway goes on almost to it, then comes a pavement of red tiles two metres and a half wide, then the parapet of light stone
 * pillars with two pipes between them, and under the wall the boulders that break the waves, or the beach. OpenStreetMap draws the axis
 * of the street and the wall: what lies between them and before them follows.
 * <p>
 * A retaining wall is one of these when for most of its length the sea is on one side of it and a street for cars on the other. Pure function of
 * the dataset; the importer uses {@link #widened} to give those streets their width.
 */
public final class Lungomare {
	/** How far from the wall the axis of the street and the sea may be, in blocks. */
	private static final double ROAD = 15, SEA = 130;
	/** From the middle of the wall to the carriageway: the pavement and its kerb. */
	public static final double PAVEMENT = 2.9;
	/** How far before the wall the boulders may go. */
	private static final double SHORE = 42;
	private static final int CELL = 32;

	public enum Part {
		/** The top of the wall, with the parapet on it. */
		PARAPET,
		PAVEMENT,
		/** The boulders under the wall, where there is no beach. */
		ROCKS
	}

	/**
	 * One of the walls.
	 *
	 * @param side where the sea is: 1 on the left normal (-dz, dx) of the line, -1 on the other
	 * @param road the street it holds up
	 */
	public record Wall(int barrier, Polyline2 line, int side, int road) {
	}

	/**
	 * What a column is.
	 *
	 * @param out   how far it is from the middle of the wall, positive towards the sea
	 * @param along how far along the wall, in blocks from its beginning
	 * @param level the ground block of the street there
	 */
	public record Place(Part part, Wall wall, double out, double along, int level) {
	}

	private static volatile CityData cachedFor;
	private static volatile Lungomare cached;

	private final List<Wall> walls;
	private final boolean[] barriers;
	/** The stretches of the walls that reach a square of the city: {wall, stretch}. */
	private final Map<Long, List<int[]>> cells = new HashMap<>();
	/** The ground block of the street beside every block of every wall. */
	private final int[][] levels;

	/**
	 * How high the boulders stand over the water where the wall goes down into the sea, in blocks: piled against it, scattered farther
	 * out; a negative number where there is only water.
	 */
	public static int boulders(Place p, int x, int z) {
		double far = p.out - 1 - 2.2 * (it.trapanimafia.world.gen.CityHash.at(Math.floorDiv(x, 3), Math.floorDiv(z, 3), 0x3A51) % 100 / 100.0);
		return far < 1.6 ? 2 : far < 3 ? 1 : far < 4.4 ? 0 : -1;
	}

	private Lungomare(CityData data) {
		walls = walls(data.barriers(), data.roads(), data.landMask());
		barriers = new boolean[data.barriers().size()];
		levels = new int[walls.size()][];
		int reach = (int) Math.ceil(SHORE);
		for (int w = 0; w < walls.size(); w++) {
			Wall wall = walls.get(w);
			barriers[wall.barrier] = true;
			Polyline2 l = wall.line, road = data.roads().get(wall.road).line();
			int[] level = new int[(int) Math.ceil(length(l)) + 2];
			double gone = 0;
			int next = 0;
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0, len = Math.hypot(bx - ax, bz - az);
				for (; next < level.length && next <= gone + len + (s == l.size() - 1 ? 2 : 0); next++) {
					double t = len < 1e-6 ? 0 : Math.clamp((next - gone) / len, 0.0, 1.0);
					double[] q = nearest(road, ax + (bx - ax) * t, az + (bz - az) * t);
					level[next] = CityTerrain.terrainAt(q[0], q[1]);
				}
				gone += len;
				for (int cz = Math.floorDiv((int) Math.min(az, bz) - reach, CELL); cz <= Math.floorDiv((int) Math.max(az, bz) + reach, CELL); cz++) {
					for (int cx = Math.floorDiv((int) Math.min(ax, bx) - reach, CELL); cx <= Math.floorDiv((int) Math.max(ax, bx) + reach, CELL); cx++) {
						cells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(new int[] {w, s});
					}
				}
			}
			levels[w] = level;
		}
	}

	public static Lungomare of(CityData data) {
		if (cachedFor != data) {
			synchronized (Lungomare.class) {
				if (cachedFor != data) {
					cached = new Lungomare(data);
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	private static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	public List<Wall> walls() {
		return walls;
	}

	/** Whether a barrier of the data is the wall of a promenade. */
	public boolean wall(int barrier) {
		return barrier >= 0 && barrier < barriers.length && barriers[barrier];
	}

	/** Whether a promenade or its shore may reach a rectangle. */
	public boolean near(int x0, int z0, int x1, int z1) {
		for (int cz = Math.floorDiv(z0, CELL); cz <= Math.floorDiv(z1, CELL); cz++) {
			for (int cx = Math.floorDiv(x0, CELL); cx <= Math.floorDiv(x1, CELL); cx++) {
				if (cells.containsKey(key(cx, cz))) {
					return true;
				}
			}
		}
		return false;
	}

	/** What column (x, z) is, as if nothing stood there; null away from the promenades. The boulders are said also where the sea is. */
	public Place at(int x, int z) {
		List<int[]> near = cells.get(key(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)));
		if (near == null) {
			return null;
		}
		double px = x + 0.5, pz = z + 0.5, least = SHORE;
		int[] best = null;
		for (int[] ws : near) {
			Polyline2 l = walls.get(ws[0]).line;
			double d = distance(l, ws[1], px, pz);
			if (d < least) {
				least = d;
				best = ws;
			}
		}
		if (best == null) {
			return null;
		}
		Wall wall = walls.get(best[0]);
		Polyline2 l = wall.line;
		int s = best[1];
		double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
		if (len < 1e-6) {
			return null;
		}
		ux /= len;
		uz /= len;
		double t = (px - ax) * ux + (pz - az) * uz, out = ((px - ax) * -uz + (pz - az) * ux) * wall.side;
		if ((s == 1 && t < -0.7 || s == l.size() - 1 && t > len + 0.7)) {
			return null; // beyond the ends of the wall
		}
		if (Math.abs(Math.abs(out) - least) > 0.05) {
			// round a corner of the line: the side is that of the corner, as seen from both its stretches
			out = Math.copySign(least, out);
		}
		// the line goes through the column: those it crosses have each a side in common with the next
		double half = (Math.abs(ux) + Math.abs(uz)) / 2;
		Part part = Math.abs(out) <= half ? Part.PARAPET : out > 0 ? Part.ROCKS : -out <= PAVEMENT + 0.5 ? Part.PAVEMENT : null;
		if (part == null) {
			return null;
		}
		double along = Math.clamp(t, 0.0, len);
		for (int k = 1; k < s; k++) {
			along += Math.hypot(l.x(k) - l.x(k - 1), l.z(k) - l.z(k - 1)) / 10.0;
		}
		int[] level = levels[best[0]];
		return new Place(part, wall, out, along, level[Math.clamp((int) Math.round(along), 0, level.length - 1)]);
	}

	/** Whether a column is on the street of a promenade or beside it, up to the houses on the other side. */
	public boolean by(int x, int z) {
		List<int[]> near = cells.get(key(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)));
		if (near != null) {
			for (int[] ws : near) {
				if (distance(walls.get(ws[0]).line, ws[1], x + 0.5, z + 0.5) < 24) {
					return true;
				}
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ which walls, which streets

	/** The walls that hold a street up over the sea. */
	public static List<Wall> walls(List<Barrier> barriers, List<Road> roads, LandMask land) {
		List<Wall> out = new ArrayList<>();
		for (int b = 0; b < barriers.size(); b++) {
			Barrier barrier = barriers.get(b);
			if (barrier.kind() != BarrierKind.RETAINING_WALL || barrier.line().size() < 2 || length(barrier.line()) < 25) {
				continue;
			}
			List<double[]> points = samples(barrier.line());
			int[] sea = new int[2];
			for (double[] p : points) {
				sea[0] += seaWithin(land, p[0], p[1], -p[3], p[2]) ? 1 : 0;
				sea[1] += seaWithin(land, p[0], p[1], p[3], -p[2]) ? 1 : 0;
			}
			int side = sea[0] >= sea[1] ? 1 : -1;
			if (Math.max(sea[0], sea[1]) < points.size() * 0.6) {
				continue;
			}
			Map<Integer, Integer> streets = new HashMap<>();
			for (double[] p : points) {
				int r = street(roads, p, -p[3] * side, p[2] * side);
				if (r >= 0) {
					streets.merge(r, 1, Integer::sum);
				}
			}
			int held = streets.values().stream().mapToInt(Integer::intValue).sum();
			if (held >= points.size() * 0.6) {
				int road = streets.entrySet().stream().max(Map.Entry.<Integer, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey())).orElseThrow().getKey();
				out.add(new Wall(b, barrier.line(), side, road));
			}
		}
		return List.copyOf(out);
	}

	/**
	 * The same streets, those of the promenades as wide as they are: OpenStreetMap says how many lanes they have, not that the cars park
	 * along them, up to the pavement under the parapet.
	 */
	public static List<Road> widened(List<Road> roads, List<Barrier> barriers, LandMask land) {
		Map<Integer, List<Double>> far = new HashMap<>();
		for (Wall w : walls(barriers, roads, land)) {
			for (double[] p : samples(w.line)) {
				int r = street(roads, p, -p[3] * w.side, p[2] * w.side);
				if (r >= 0) {
					double[] q = nearest(roads.get(r).line(), p[0], p[1]);
					far.computeIfAbsent(r, k -> new ArrayList<>()).add(Math.hypot(q[0] - p[0], q[1] - p[1]));
				}
			}
		}
		List<Road> out = new ArrayList<>(roads);
		far.forEach((r, distances) -> {
			Road road = roads.get(r);
			if (distances.size() * 5 < length(road.line()) * 0.2) {
				return; // it only passes by
			}
			distances.sort(null);
			int width = (int) Math.round(20 * (distances.get(distances.size() / 2) - PAVEMENT));
			if (width > road.widthDm()) {
				out.set(r, new Road(road.osmRef(), road.kind(), road.line(), Math.min(width, 140), road.surface(), road.name(), road.layer(), road.flags()));
			}
		});
		return out;
	}

	/** Points every five blocks of a line with its direction there: {x, z, ux, uz}. */
	private static List<double[]> samples(Polyline2 l) {
		List<double[]> out = new ArrayList<>();
		double rest = 2;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
			for (; rest < len; rest += 5) {
				out.add(new double[] {ax + ux / len * rest, az + uz / len * rest, ux / len, uz / len});
			}
			rest -= len;
		}
		return out;
	}

	private static boolean seaWithin(LandMask land, double x, double z, double nx, double nz) {
		for (double k = 2; k <= SEA; k += 3) {
			if (!land.isLand((int) Math.floor(x + nx * k), (int) Math.floor(z + nz * k))) {
				return true;
			}
		}
		return false;
	}

	/** The street for cars nearest to a point of a wall on the side away from the sea, going the same way; -1 for none. */
	private static int street(List<Road> roads, double[] p, double seaX, double seaZ) {
		int best = -1;
		double least = ROAD, dx = p[0] * 10, dz = p[1] * 10, reach = ROAD * 10;
		for (int r = 0; r < roads.size(); r++) {
			Road road = roads.get(r);
			Polyline2 l = road.line();
			if (l.minX > dx + reach || l.maxX < dx - reach || l.minZ > dz + reach || l.maxZ < dz - reach || !road.kind().carriesCars() || road.kind() == RoadKind.TRACK
					|| road.kind() == RoadKind.SERVICE || road.layer() != 0 || l.size() < 2) {
				continue;
			}
			double[] q = nearest(l, p[0], p[1]);
			double d = Math.hypot(q[0] - p[0], q[1] - p[1]);
			if (d < least && d > 3 && (q[0] - p[0]) * seaX + (q[1] - p[1]) * seaZ < -0.6 * d && Math.abs(q[2] * p[2] + q[3] * p[3]) > 0.85) {
				least = d;
				best = r;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ geometry

	private static double length(Polyline2 l) {
		return l.lengthMetres();
	}

	/** The point of a line nearest to another and the direction of the line there: {x, z, ux, uz}, in blocks. */
	private static double[] nearest(Polyline2 l, double px, double pz) {
		double least = Double.MAX_VALUE;
		double[] best = {l.x(0) / 10.0, l.z(0) / 10.0, 1, 0};
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len2 = ux * ux + uz * uz;
			if (len2 < 1e-9) {
				continue;
			}
			double t = Math.clamp(((px - ax) * ux + (pz - az) * uz) / len2, 0.0, 1.0), qx = ax + ux * t, qz = az + uz * t, d = (qx - px) * (qx - px) + (qz - pz) * (qz - pz);
			if (d < least) {
				least = d;
				double len = Math.sqrt(len2);
				best = new double[] {qx, qz, ux / len, uz / len};
			}
		}
		return best;
	}

	private static double distance(Polyline2 l, int s, double px, double pz) {
		double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len2 = ux * ux + uz * uz;
		double t = len2 < 1e-9 ? 0 : Math.clamp(((px - ax) * ux + (pz - az) * uz) / len2, 0.0, 1.0);
		return Math.hypot(ax + ux * t - px, az + uz * t - pz);
	}
}
