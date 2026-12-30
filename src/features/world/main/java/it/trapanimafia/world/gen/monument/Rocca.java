package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.List;

/**
 * What the castles of Erice share (TF-23): they stand on their crag, not on a street, so every wall goes down to the rock
 * wherever it is ({@link #ground}); square towers of rubble with corners of squared stone, storeys of wood, a ladder up to
 * the terrace, loopholes, square merlons, a parapet on corbels; curtain walls; ruins that have lost their crest.
 * <p>
 * The towers stand straight on the grid whatever their outline does, as the belfries of the churches do, so that their
 * battlements come out whole; the curtain walls follow the outline of OSM.
 */
abstract class Rocca extends Monument {
	protected static final int STOREY = 4;

	protected Rocca(List<Building> buildings, int index) {
		super(buildings, index);
	}

	@Override
	public boolean onCrag() {
		return true;
	}

	/** Nobody lives in a castle, nor in a bastion. */
	@Override
	public boolean abitato() {
		return false;
	}

	/** No plain door in a wall of these: one goes in where their plan has it. */
	@Override
	public boolean keepsDoor(int x, int z) {
		return false;
	}

	/** Every other block, from the corners of a tower with an odd number of blocks to a side: the merlons, the corbels. */
	protected static boolean even(int a, int b) {
		return Math.floorMod(a + b, 2) == 0;
	}

	// ------------------------------------------------------------------ the towers

	/**
	 * A square tower on the grid, from column (x0, z0) to column (x1, z1), both included.
	 *
	 * @param floor   its ground floor; the tower is solid under it, down to the rock
	 * @param top     its terrace
	 * @param thick   blocks of its walls
	 * @param corbels whether the parapet stands out a block on corbels
	 * @param door    the side of its door, or null when one comes in from somewhere else
	 */
	protected record Torre(int x0, int z0, int x1, int z1, int floor, int top, int thick, boolean corbels, String door) {
		/** Blocks from the nearest outer face: 0 on it, less than 0 outside. */
		int depth(int x, int z) {
			return Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
		}

		/** The side whose face is the nearest. */
		String side(int x, int z) {
			int d = depth(x, z);
			return x - x0 == d ? "west" : x1 - x == d ? "east" : z - z0 == d ? "north" : "south";
		}

		boolean corner(int x, int z) {
			return (x == x0 || x == x1) && (z == z0 || z == z1);
		}

		/** Blocks from the middle of the side the column is nearest to. */
		int across(int x, int z) {
			String s = side(x, z);
			return s.equals("west") || s.equals("east") ? z - (z0 + z1) / 2 : x - (x0 + x1) / 2;
		}

		/** The column before its door. */
		int[] threshold() {
			int[] d = Frame.step(door);
			return new int[] {d[0] == 0 ? (x0 + x1) / 2 : d[0] > 0 ? x1 + 1 : x0 - 1, d[1] == 0 ? (z0 + z1) / 2 : d[1] > 0 ? z1 + 1 : z0 - 1};
		}
	}

	/** The column of a tower, when it is on it. */
	protected final boolean torre(int x, int z, Torre t, Column c) {
		int in = t.depth(x, z), g = ground(x, z), across = t.across(x, z);
		if (in < 0) {
			return false;
		}
		String side = t.side(x, z);
		c.own();
		if (in < t.thick) {
			c.fill(Math.min(Math.min(g - 1, t.floor), 0), t.top, t.corner(x, z) ? CONCI : ERICE);
			if (across == 0) {
				for (int floor = t.floor; floor + 4 <= t.top; floor += STOREY) {
					if (side.equals(t.door) && floor == t.floor) {
						c.set(floor + 1, in == 0 ? door("dark_oak", side, true, false) : AIR).set(floor + 2, in == 0 ? door("dark_oak", side, false, false) : AIR)
								.set(floor + 3, CONCI);
					} else if (floor + 2 > g) {
						c.fill(floor + 2, floor + 3, in == 0 ? bars(side.equals("west") || side.equals("east")) : AIR);
					}
				}
			}
		} else {
			c.fill(Math.min(g, 0), t.floor - 1, ROCCIA).clear(t.floor + 1, t.top - 1).set(t.floor, LASTRE);
			boolean middle = x == (t.x0 + t.x1) / 2 && z == (t.z0 + t.z1) / 2;
			for (int floor = t.floor + STOREY; floor + 3 <= t.top; floor += STOREY) {
				c.set(floor, SOLAIO).set(floor - 1, middle ? LANTERNA : AIR);
			}
			c.set(t.top, LASTRE);
			if (middle) {
				c.set(t.top - 1, LANTERNA);
			}
			if (x == t.x0 + t.thick && z == t.z0 + t.thick) {
				c.fill(t.floor + 1, t.top, "minecraft:ladder[facing=south]");
			}
		}
		if (in == 0 && !t.corbels) {
			merlon(c, t.top, even(x - t.x0, z - t.z0), CONCI);
		}
		return true;
	}

	/** The parapet of a tower on its corbels, one block out of its walls: over whatever stands there already. */
	protected final void corbels(int x, int z, Torre t, Column c) {
		if (!t.corbels || t.depth(x, z) != -1) {
			return;
		}
		boolean even = even(x - t.x0, z - t.z0), corner = (x < t.x0 || x > t.x1) && (z < t.z0 || z > t.z1);
		if (even) {
			c.set(t.top - 2, corner ? AIR : stairs(CONCI, opposite(t.side(x, z)), true)).set(t.top - 1, corner ? stairs(CONCI, opposite(t.side(x, z)), true) : CONCI);
		} else {
			c.set(t.top - 1, slab(CONCI, true)); // the little arch from a corbel to the next
		}
		c.set(t.top, CONCI);
		merlon(c, t.top, even, CONCI);
	}

	/** The parapet over {@code top}: waist high, and every other block a merlon. */
	protected static void merlon(Column c, int top, boolean merlon, String stone) {
		c.set(top + 1, stone);
		if (merlon) {
			c.set(top + 2, stone);
		}
	}

	// ------------------------------------------------------------------ the walls

	/** A column of wall from the rock to {@code top}, its stones larger at the foot. */
	protected final void wall(int x, int z, int top, String stone, Column c) {
		int g = ground(x, z);
		c.own().fill(Math.min(g - 1, 0), top, stone);
		for (int y = Math.min(g, 0); y <= Math.min(g + 1, top); y++) {
			c.set(y, hash(x, z, y) % 3 == 0 ? CONCI : stone);
		}
	}

	/** How high over the paving of the door the ground is inside a wall near the column: the plateau a ruin is measured from. */
	protected final int inner(int x, int z, int reach) {
		int best = Integer.MIN_VALUE;
		for (int k = 0; k < 8; k++) {
			double a = Math.PI / 4 * k;
			int px = x + (int) Math.round(Math.cos(a) * reach), pz = z + (int) Math.round(Math.sin(a) * reach);
			if (inside(px, pz)) {
				best = Math.max(best, ground(px, pz));
			}
		}
		return best == Integer.MIN_VALUE ? ground(x, z) : best;
	}

	/** How much of its crest a ruined wall keeps here: from {@code low} to {@code high}, a few blocks at a time. */
	protected static int crest(int x, int z, int low, int high) {
		int a = hash(Math.floorDiv(x + z, 4), Math.floorDiv(x - z, 5), 31) % (high - low + 1);
		return low + a;
	}

	/** Whether the column is within {@code half} blocks of a way that goes through some points. */
	protected static boolean way(int x, int z, double half, double... points) {
		for (int k = 0; k + 3 < points.length; k += 2) {
			if (Polygon2.segmentDistance(x + 0.5, z + 0.5, points[k], points[k + 1], points[k + 2], points[k + 3]) <= half) {
				return true;
			}
		}
		return false;
	}

	/** The paving of a way over the natural ground, with a half slab on the lower side of each step. */
	protected final void paving(int x, int z, String stone, String half, java.util.function.IntBinaryOperator on, Column c) {
		int g = ground(x, z);
		c.set(g, stone);
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			if (on.applyAsInt(x + d[0], z + d[1]) != 0 && ground(x + d[0], z + d[1]) == g + 1) {
				c.set(g + 1, slab(half, false));
				return;
			}
		}
	}

	/** A small round tree on the natural ground, its trunk at (tx, tz). */
	protected final void tree(int x, int z, int tx, int tz, int trunk, String log, String leaves, Column c) {
		int dx = x - tx, dz = z - tz;
		if (Math.abs(dx) > 3 || Math.abs(dz) > 3) {
			return;
		}
		int g = ground(tx, tz), crown = g + trunk + 1;
		for (int y = crown - 2; y <= crown + 2; y++) {
			double dy = (y - crown) * 1.25;
			if (dx * dx + dz * dz + dy * dy <= 8.5 + hash(x, z, y) % 3 && c.get(y) == null) {
				c.set(y, "trapani_mafia:" + leaves + "[persistent=true]");
			}
		}
		if (dx == 0 && dz == 0) {
			c.fill(g + 1, crown, log);
		}
	}
}
