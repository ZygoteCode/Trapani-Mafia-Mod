package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Mura di Tramontana as they stand (TF-20, docs/studi/TRAPANI_FEDELTA_VISIVA.md section 4): the promenade runs on top of the
 * sea walls, some four metres over the beach on one side and over the streets of the old town on the other, so that the
 * Porta delle Botteghelle goes through under it. The terrain of the Regione Siciliana sees only the ground round the
 * walls, so the promenade, the flights of steps that OSM has up to it and the top of the wall between the two bastions
 * have heights of their own here: the square of the fish market, where the promenade starts, is on the terrain at 4.5 m;
 * the rest is read on photographs against the people who walk there (the arch of the gate three metres high, its floor at
 * two, a metre of masonry over it: six metres over the sea).
 * <p>
 * The generator, the levels of the streets and of the doors ({@link StreetLevels}) and whoever places something all ask
 * here first. Pure function of the dataset.
 */
public final class WallWalk {
	/** The promenade, from the fish market to the Bastione Conca: {metres from its start, metres over the sea, ...}. */
	private static final long WALK = 162153092L;
	private static final double[] WALK_LEVELS = {0, 4.1, 53, 4.7, 84, 5.4, 130, 6.5, 500, 6.6, 530, 7, 571, 8.1};
	/** The steps and the short ways that go up to it, as OSM draws them, from their first point. */
	private static final Map<Long, double[]> WAYS = Map.of(
			342011966L, new double[] {0, 8.5, 16.5, 8.1},
			162275051L, new double[] {0, 2, 1, 2, 21, 6.5, 22, 6.5},
			341786220L, new double[] {0, 6.6, 2, 6.6, 11, 2.4, 12.4, 2.4},
			1243468012L, new double[] {0, 5.9, 5, 2.4},
			285115128L, new double[] {0, 6.5, 4, 6.5},
			285115127L, new double[] {0, 1.6, 14.4, 6.5},
			1243469795L, new double[] {0, 7, 4, 7},
			1243469794L, new double[] {0, 7, 16.7, 1.9},
			1554694887L, new double[] {0, 6.6, 3, 6.6},
			1554694888L, new double[] {0, 2.8, 9.1, 6.6});
	/** The outer faces of the promenade: the garden wall of the first stretch and the city walls. */
	private static final long[] FACES = {285115129L, 1243551700L, 285115130L};
	/** The wall between the bastions, which holds up the ground behind it: {metres from its western end, metres over the sea, ...}. */
	private static final long BANK = 162153711L;
	private static final double[] BANK_LEVELS = {0, 10.4, 40, 10.3, 55, 9.9, 95, 9.5, 133, 9.4, 170, 8.8, 178, 8.7};
	/** The ways under the promenade: Porta delle Botteghelle, the new Porta sul Mare. */
	private static final long[] GATES = {711547480L, 1554694883L};

	/** Half the width of a city wall, of the steps, how far the paving goes on the side of the town, how far a wall can be from the axis. */
	private static final double HALF = 1.5, STEPS = 1.05, TOWN = 2.3, FAR = 9;
	/** Half the width of the ways under the promenade. */
	private static final double GATE = 1.5;

	/** A line with its heights. */
	private record Way(Polyline2 line, double half, double[] levels) {
		/** {distance, metres along, side: more than 0 to the right of who walks it, point x, point z} of the nearest point of the line. */
		double[] nearest(double px, double pz) {
			double best = Double.MAX_VALUE, walked = 0;
			double[] found = null;
			for (int i = 1; i < line.size(); i++) {
				double ax = line.x(i - 1) / 10.0, az = line.z(i - 1) / 10.0, dx = line.x(i) / 10.0 - ax, dz = line.z(i) / 10.0 - az, len = Math.hypot(dx, dz);
				double t = len < 1e-9 ? 0 : Math.clamp(((px - ax) * dx + (pz - az) * dz) / (len * len), 0.0, 1.0);
				double qx = ax + t * dx, qz = az + t * dz, d = Math.hypot(px - qx, pz - qz);
				if (d < best) {
					best = d;
					found = new double[] {d, walked + t * len, (px - qx) * -dz + (pz - qz) * dx, qx, qz};
				}
				walked += len;
			}
			return found;
		}

		double level(double along) {
			int n = levels.length;
			if (along <= levels[0]) {
				return levels[1];
			}
			for (int i = 2; i < n; i += 2) {
				if (along <= levels[i]) {
					double t = (along - levels[i - 2]) / (levels[i] - levels[i - 2]);
					return levels[i - 1] + t * (levels[i + 1] - levels[i - 1]);
				}
			}
			return levels[n - 1];
		}
	}

	private static final Derivato<WallWalk> KEPT = new Derivato<>((data, index) -> find(data));

	private final Way walk, bank;
	private final List<Way> ways = new ArrayList<>(), gates = new ArrayList<>();
	private final List<Polyline2> faces = new ArrayList<>();
	private final int x0, z0, x1, z1;

	/** The promenade of the city data, or null when the data lacks it. */
	public static WallWalk of(CityData data) {
		return KEPT.of(data);
	}

	private static WallWalk find(CityData data) {
		Road road = null;
		for (Road r : data.roads()) {
			road = r.osmRef() == WALK ? r : road;
		}
		return road == null ? null : new WallWalk(data, road);
	}

	private WallWalk(CityData data, Road road) {
		walk = new Way(road.line(), road.widthDm() / 20.0, WALK_LEVELS);
		for (Road r : data.roads()) {
			if (WAYS.containsKey(r.osmRef())) {
				ways.add(new Way(r.line(), STEPS, WAYS.get(r.osmRef())));
			}
			for (long g : GATES) {
				if (r.osmRef() == g) {
					gates.add(new Way(r.line(), GATE, new double[] {0, 0}));
				}
			}
		}
		Way found = null;
		for (Barrier b : data.barriers()) {
			if (b.osmRef() == BANK) {
				found = new Way(b.line(), HALF, BANK_LEVELS);
			}
			for (long f : FACES) {
				if (b.osmRef() == f) {
					faces.add(b.line());
				}
			}
		}
		bank = found;
		Polyline2 l = road.line();
		x0 = Math.min(l.minX, bank == null ? l.minX : bank.line().minX) / 10 - 60;
		x1 = l.maxX / 10 + 60;
		z0 = Math.min(l.minZ, bank == null ? l.minZ : bank.line().minZ) / 10 - 60;
		z1 = l.maxZ / 10 + 40;
	}

	/** Whether a rectangle of blocks is near the walls at all. */
	public boolean near(int ax, int az, int bx, int bz) {
		return ax <= x1 && bx >= x0 && az <= z1 && bz >= z0;
	}

	/**
	 * How high the paving of column (x, z) is, in metres over the sea, when the column belongs to the walls: the promenade, the
	 * wall in front of it, the steps, the top of the wall between the bastions. NaN elsewhere.
	 */
	public double level(int x, int z) {
		if (!near(x, z, x, z)) {
			return Double.NaN;
		}
		double px = x + 0.5, pz = z + 0.5;
		double[] w = walk.nearest(px, pz);
		if (w[0] <= walk.half()) {
			return walk.level(w[1]);
		}
		Way step = way(px, pz, 0);
		if (step != null) {
			return step.level(step.nearest(px, pz)[1]);
		}
		if (w[0] <= FAR && w[2] > 0) {
			double face = face(px, pz);
			if (face <= HALF || face <= FAR && !beyond(w[3], w[4], px, pz)) {
				return walk.level(w[1]);
			}
		} else if (w[0] <= walk.half() + TOWN && (w[0] <= walk.half() + 1 || way(px, pz, 2) == null)) {
			return walk.level(w[1]);
		}
		Way beside = way(px, pz, HALF); // the wall that goes down with the steps
		if (beside != null && face(px, pz) <= HALF) {
			return beside.level(beside.nearest(px, pz)[1]);
		}
		if (bank != null) {
			double[] b = bank.nearest(px, pz);
			if (b[0] <= HALF) {
				return bank.level(b[1]);
			}
		}
		return Double.NaN;
	}

	/** The ground block of a column of the walls, or MIN_VALUE for any other column. */
	public int block(int x, int z) {
		double level = level(x, z);
		return Double.isNaN(level) ? Integer.MIN_VALUE : it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + (int) Math.round(level);
	}

	/** Whether the column is on the steps or the short ways that lead to the promenade, where no parapet may stand. */
	public boolean onWay(int x, int z) {
		return near(x, z, x, z) && way(x + 0.5, z + 0.5, 0) != null;
	}

	/** Whether the column is part of the promenade itself. */
	public boolean onWalk(int x, int z) {
		return near(x, z, x, z) && walk.nearest(x + 0.5, z + 0.5)[0] <= walk.half();
	}

	private Way way(double px, double pz, double more) {
		Way best = null;
		double near = Double.MAX_VALUE;
		for (Way w : ways) {
			double d = w.nearest(px, pz)[0];
			if (d <= w.half() + more && d < near) {
				best = w;
				near = d;
			}
		}
		return best;
	}

	private double face(double px, double pz) {
		double best = Double.MAX_VALUE;
		for (Polyline2 f : faces) {
			best = Math.min(best, f.distance(px * 10, pz * 10) / 10);
		}
		return best;
	}

	/** Whether the way from a point of the promenade to another point goes through its outer wall. */
	private boolean beyond(double ax, double az, double bx, double bz) {
		for (Polyline2 f : faces) {
			for (int i = 1; i < f.size(); i++) {
				double cx = f.x(i - 1) / 10.0, cz = f.z(i - 1) / 10.0, dx = f.x(i) / 10.0, dz = f.z(i) / 10.0;
				if (side(ax, az, bx, bz, cx, cz) * side(ax, az, bx, bz, dx, dz) <= 0 && side(cx, cz, dx, dz, ax, az) * side(cx, cz, dx, dz, bx, bz) <= 0) {
					return true;
				}
			}
		}
		return false;
	}

	private static double side(double ax, double az, double bx, double bz, double px, double pz) {
		return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
	}

	/**
	 * The shore under the walls: the land between their outer face and the water. It keeps the height the terrain gives it.
	 */
	public boolean shore(int x, int z) {
		if (!near(x, z, x, z) || !Double.isNaN(level(x, z))) {
			return false;
		}
		double px = x + 0.5, pz = z + 0.5;
		double[] w = walk.nearest(px, pz);
		if (w[0] < 45 && w[1] > 35 && w[1] < walk.line().lengthMetres() - 1) {
			return w[2] > 0 && (w[0] > FAR || beyond(w[3], w[4], px, pz));
		}
		if (bank == null) {
			return false;
		}
		double[] b = bank.nearest(px, pz);
		return b[0] < 45 && b[2] < 0 && b[1] > 0; // it goes from west to east: the sea is on its left
	}

	/** How far behind the walls the ground may have a pit in it that is not there, in blocks. */
	private static final double BEHIND = 16;
	private final Terrapieno earth = new Terrapieno((x, z) -> {
		double level = level(x, z);
		return !Double.isNaN(level) ? block(x, z) : shore(x, z) ? Integer.MIN_VALUE : CityTerrain.terrainY(x, z);
	});

	/** The ground behind the walls, on the side of the town, without the pits that are not there ({@link Terrapieno}); {@link Integer#MIN_VALUE} anywhere else. */
	public int behind(int x, int z) {
		if (!near(x, z, x, z) || shore(x, z)) {
			return Integer.MIN_VALUE;
		}
		double px = x + 0.5, pz = z + 0.5;
		return walk.nearest(px, pz)[0] < BEHIND || bank != null && bank.nearest(px, pz)[0] < BEHIND ? earth.y(x, z) : Integer.MIN_VALUE;
	}

	/** The ground behind the walls from one end to the other, worked out before anybody walks there. */
	void prepara() {
		for (int z = z0; z <= z1; z += 8) {
			for (int x = x0; x <= x1; x += 8) {
				behind(x, z);
			}
		}
	}

	/**
	 * The way under the promenade at column (x, z): how far from its axis the column is, in blocks, or -1 outside it and its
	 * arch. Its floor is the terrain there.
	 */
	public double gate(int x, int z) {
		if (!near(x, z, x, z)) {
			return -1;
		}
		for (Way g : gates) {
			Polyline2 l = g.line();
			double ax = l.x(0) / 10.0, az = l.z(0) / 10.0, bx = l.x(l.size() - 1) / 10.0, bz = l.z(l.size() - 1) / 10.0, len = Math.hypot(bx - ax, bz - az);
			double ux = (bx - ax) / len, uz = (bz - az) / len;
			// a little longer than OSM draws it, to come out on both sides of the wall
			double d = Polygon2.segmentDistance(x + 0.5, z + 0.5, ax - ux * 3, az - uz * 3, bx + ux * 3, bz + uz * 3);
			if (d <= g.half() + 1) {
				return d;
			}
		}
		return -1;
	}

	/** The floor of the nearest way under the promenade: the ground block of the terrain in its middle. */
	public int gateFloor(int x, int z) {
		Way best = null;
		double near = Double.MAX_VALUE;
		for (Way g : gates) {
			double d = g.nearest(x + 0.5, z + 0.5)[0];
			if (d < near) {
				near = d;
				best = g;
			}
		}
		if (best == null) {
			return it.trapanimafia.world.geo.TrapaniGrid.GROUND_Y;
		}
		Polyline2 l = best.line();
		return TerrainModel.groundBlock((l.x(0) + l.x(l.size() - 1)) / 20.0, (l.z(0) + l.z(l.size() - 1)) / 20.0);
	}
}
