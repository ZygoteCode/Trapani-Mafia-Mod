package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The shape of the Torre di Ligny (TF-19, docs/studi/TRAPANI_FEDELTA_VISIVA.md section 4), from its outline in OSM
 * and the door of its lot alone, so that every chunk builds the same tower: a square of 13 metres, turned by some 37
 * degrees on the block grid, with battered walls that draw in as they rise. The walls are three rings thick at the
 * foot: the outer one ends in a sloping step at {@link #FIRST_STEP}, the second at {@link #SECOND_STEP}, the inner one
 * carries the terrace, with a balustrade at waist height and a garitta at each of its four corners. The set-backs stay
 * inside the outline: round the foot of the tower OSM has a walkway on the rock, which must stay free.
 * <p>
 * Heights are in blocks above the ground of the tower; columns are block coordinates.
 */
public final class LignyTower {
	/** The ring of the columns inside the tower, where its rooms are (0, 1 and 2 are the walls, from outside in). */
	public static final int INSIDE = 3;
	/** The heights of the sloping steps that end the outer ring of the wall and the second one. */
	public static final int FIRST_STEP = 5, SECOND_STEP = 9;
	/** The lower block of the windows of the top storey, two blocks tall, in the wall over the second step. */
	public static final int WINDOW = 10;
	/** Where the rings end, in blocks from the outline. The inner wall is 1.4 thick: enough, at any angle, for its edge to be a line of blocks joined side by side. */
	private static final double FIRST = 1, SECOND = 2, WALLS = 3.4;

	private static final Derivato<LignyTower> KEPT = new Derivato<>(LignyTower::find);

	private final Polygon2 shape;
	private int doorX, doorZ, outX, outZ;
	private final int[] ladder;
	private final int[] middle;
	/** The way in through the thickness of the wall, from the door to the last column before the rooms. */
	private final List<int[]> passage = new ArrayList<>();
	private final Set<Long> passageKeys = new HashSet<>(), garitte = new HashSet<>(), windows = new HashSet<>(), embrasures = new HashSet<>();

	/** The tower of the city data, or null if it has none. */
	public static LignyTower of(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	private static LignyTower find(CityData data, CityIndex index) {
		for (Building b : data.buildings()) {
			if (b.landmark() == CityEnums.Landmark.TORRE_DI_LIGNY) {
				int dx = Integer.MIN_VALUE, dz = 0, ox = 0, oz = 0;
				for (Lot l : b.lots()) {
					int[] out = l.doorX() == Integer.MIN_VALUE ? null : CityTerrain.doorSide(data, index, l.doorX(), l.doorZ());
					if (out != null) {
						dx = l.doorX();
						dz = l.doorZ();
						ox = out[0] - dx;
						oz = out[1] - dz;
						break;
					}
				}
				return new LignyTower(b.shape(), dx, dz, ox, oz);
			}
		}
		return null;
	}

	/**
	 * @param doorX the column of the door of the lot, or {@code Integer.MIN_VALUE} when it has none; used only when the
	 *              outline does not say where the street arrives
	 * @param outX  the side that door opens onto, one step along x or z
	 */
	LignyTower(Polygon2 shape, int doorX, int doorZ, int outX, int outZ) {
		this.shape = shape;
		this.doorX = doorX;
		this.doorZ = doorZ;
		this.outX = outX;
		this.outZ = outZ;
		entrance();
		int[] north = null, centre = null;
		double deepest = -1;
		for (int z = minZ(); z <= maxZ(); z++) {
			for (int x = minX(); x <= maxX(); x++) {
				if (ring(x, z) != INSIDE) {
					continue;
				}
				if (north == null) {
					north = new int[] {x, z}; // the first row of the rooms: the inner wall is right to the north of it
				}
				double in = inset(x, z);
				if (in > deepest) {
					deepest = in;
					centre = new int[] {x, z};
				}
			}
		}
		ladder = north;
		middle = centre;
		if (this.doorX != Integer.MIN_VALUE && !wayIn(true)) {
			wayIn(false); // a door by a corner: straight in it would run along the wall
		}
		corners();
	}

	/**
	 * The door where the street ends on the tower: the mapper of Via Torre di Ligny joined it to the outline with a
	 * vertex in the middle of the side towards the land, which is where one goes in. The door of the lot, the point of
	 * the outline nearest to a street, falls on a corner instead.
	 */
	private void entrance() {
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		int n = xs.length;
		if (n > 1 && xs[0] == xs[n - 1] && zs[0] == zs[n - 1]) {
			n--;
		}
		double[] c = shape.centroid();
		for (int k = 0; k < n; k++) {
			double ax = xs[(k - 1 + n) % n] - xs[k], az = zs[(k - 1 + n) % n] - zs[k], bx = xs[(k + 1) % n] - xs[k], bz = zs[(k + 1) % n] - zs[k];
			double l = Math.hypot(ax, az) * Math.hypot(bx, bz);
			if (l == 0 || (ax * bx + az * bz) / l > -0.95) {
				continue; // a corner
			}
			double vx = xs[k] - c[0], vz = zs[k] - c[1];
			int ox = Math.abs(vx) > Math.abs(vz) ? (int) Math.signum(vx) : 0, oz = ox == 0 ? (int) Math.signum(vz) : 0;
			double best = Double.MAX_VALUE;
			for (int z = minZ(); z <= maxZ(); z++) {
				for (int x = minX(); x <= maxX(); x++) {
					double d = Math.hypot(x * 10.0 + 5 - xs[k], z * 10.0 + 5 - zs[k]);
					if (d < best && ring(x, z) == 0 && ring(x + ox, z + oz) < 0) {
						best = d;
						doorX = x;
						doorZ = z;
						outX = ox;
						outZ = oz;
					}
				}
			}
			return;
		}
	}

	/** Opens the way from the door to the rooms, straight in or always towards the depth of the tower; false if it does not get there. */
	private boolean wayIn(boolean straight) {
		passage.clear();
		passageKeys.clear();
		int x = doorX, z = doorZ;
		for (int k = 0; k < 8 && ring(x, z) >= 0 && ring(x, z) != INSIDE; k++) {
			passage.add(new int[] {x, z});
			passageKeys.add(key(x, z));
			int[] in = straight ? new int[] {-outX, -outZ} : inward(x, z);
			x += in[0];
			z += in[1];
		}
		return ring(x, z) == INSIDE;
	}

	/** The garitte at the corners of the terrace, and two windows on each side between them. */
	private void corners() {
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		int n = xs.length;
		if (n > 1 && xs[0] == xs[n - 1] && zs[0] == zs[n - 1]) {
			n--;
		}
		double depth = (SECOND + 0.5) * 10;
		List<double[]> inner = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			double ax = xs[(k - 1 + n) % n] - xs[k], az = zs[(k - 1 + n) % n] - zs[k], bx = xs[(k + 1) % n] - xs[k], bz = zs[(k + 1) % n] - zs[k];
			double la = Math.hypot(ax, az), lb = Math.hypot(bx, bz);
			if (la == 0 || lb == 0) {
				continue;
			}
			double cos = (ax * bx + az * bz) / (la * lb), sin = Math.sqrt(Math.max(0, 1 - cos * cos));
			// a vertex in the middle of a side (where the street arrives) is not a corner: there the sides go straight on
			if (cos < -0.5 || sin < 0.5) {
				continue;
			}
			inner.add(new double[] {xs[k] + depth / sin * (ax / la + bx / lb), zs[k] + depth / sin * (az / la + bz / lb)});
		}
		for (double[] c : inner) {
			garitte.add(nearestOfTheWall(c[0], c[1]));
		}
		for (int k = 0; k < inner.size(); k++) {
			double[] a = inner.get(k), b = inner.get((k + 1) % inner.size());
			for (double t : new double[] {0.28, 0.72}) {
				window(nearestOfTheWall(a[0] + t * (b[0] - a[0]), a[1] + t * (b[1] - a[1])));
			}
		}
	}

	/** A window in a column of the wall, opened through its thickness into the room, unless the ladder hangs there. */
	private void window(long at) {
		List<Long> depth = new ArrayList<>();
		int x = (int) (at >> 32), z = (int) at;
		for (int k = 0; k < 4 && ring(x, z) == 2; k++) {
			if (garitte.contains(key(x, z)) || ladder != null && x == ladder[0] && z == ladder[1] - 1) {
				return;
			}
			depth.add(key(x, z));
			int[] in = inward(x, z);
			x += in[0];
			z += in[1];
		}
		if (ring(x, z) == INSIDE) {
			windows.add(at);
			embrasures.addAll(depth.subList(1, depth.size()));
		}
	}

	/** The column on the outer edge of the inner wall nearest to a point in decimetres. */
	private long nearestOfTheWall(double px, double pz) {
		long best = 0;
		double bestD = Double.MAX_VALUE;
		for (int z = minZ(); z <= maxZ(); z++) {
			for (int x = minX(); x <= maxX(); x++) {
				double d = Math.hypot(x * 10.0 + 5 - px, z * 10.0 + 5 - pz);
				if (d < bestD && rail(x, z)) {
					bestD = d;
					best = key(x, z);
				}
			}
		}
		return best;
	}

	/** How far inside the outline the middle of a column is, in blocks; negative outside. */
	private double inset(int x, int z) {
		return shape.containsBlock(x, z) ? shape.distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10.0 : -1;
	}

	/** The ring a column belongs to: 0, 1 and 2 the walls from the outside in, {@link #INSIDE} the rooms, -1 outside the tower. */
	public int ring(int x, int z) {
		double in = inset(x, z);
		return in < 0 ? -1 : in < FIRST ? 0 : in < SECOND ? 1 : in < WALLS ? 2 : INSIDE;
	}

	/** Whether the balustrade runs over the column: the outer edge of the inner wall, all round, joined side by side. */
	public boolean rail(int x, int z) {
		if (ring(x, z) != 2) {
			return false;
		}
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (ring(x + dx, z + dz) < 2) {
					return true;
				}
			}
		}
		return false;
	}

	/** The side of a column the tower rises on, {dx, dz}: its sloping step turns its high side there. */
	public int[] inward(int x, int z) {
		int[] best = {0, -1};
		double bestIn = -2;
		for (int[] d : new int[][] {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
			double in = inset(x + d[0], z + d[1]);
			if (in > bestIn) {
				bestIn = in;
				best = d;
			}
		}
		return best;
	}

	/** Whether the column is on the way in through the wall, the door's own column included. */
	public boolean onPassage(int x, int z) {
		return passageKeys.contains(key(x, z));
	}

	/** The way in, column by column, from the door inwards. */
	public List<int[]> passage() {
		return Collections.unmodifiableList(passage);
	}

	public boolean door(int x, int z) {
		return x == doorX && z == doorZ;
	}

	/** The side the door opens onto, {dx, dz}. */
	public int[] doorOut() {
		return new int[] {outX, outZ};
	}

	/** The column of the door, or {@code Integer.MIN_VALUE} when the tower has none. */
	public int doorX() {
		return doorX;
	}

	public int doorZ() {
		return doorZ;
	}

	/** Whether a garitta, a little sentry box of stone, stands on the column, at a corner of the terrace. */
	public boolean garitta(int x, int z) {
		return garitte.contains(key(x, z));
	}

	/** Whether the top storey has the glass of a window in the column. */
	public boolean window(int x, int z) {
		return windows.contains(key(x, z));
	}

	/** Whether the column is the hollow of the wall between the glass of a window and the room. */
	public boolean embrasure(int x, int z) {
		return embrasures.contains(key(x, z));
	}

	public int garitte() {
		return garitte.size();
	}

	public int windows() {
		return windows.size();
	}

	/** The column of the ladder up to the terrace, {x, z}, against the inner wall to its north. */
	public int[] ladder() {
		return ladder.clone();
	}

	/** The column in the middle of the rooms, {x, z}. */
	public int[] middle() {
		return middle.clone();
	}

	/** How far outside the tower the middle of a column is, in blocks; 0 inside it. */
	public double outside(int x, int z) {
		return shape.containsBlock(x, z) ? 0 : shape.distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10.0;
	}

	/** Whether a column is within {@code margin} blocks of the box round the tower. */
	public boolean near(int x, int z, int margin) {
		return x >= minX() - margin && x <= maxX() + margin && z >= minZ() - margin && z <= maxZ() + margin;
	}

	public int minX() {
		return Math.floorDiv(shape.minX, 10);
	}

	public int maxX() {
		return Math.floorDiv(shape.maxX, 10);
	}

	public int minZ() {
		return Math.floorDiv(shape.minZ, 10);
	}

	public int maxZ() {
		return Math.floorDiv(shape.maxZ, 10);
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
