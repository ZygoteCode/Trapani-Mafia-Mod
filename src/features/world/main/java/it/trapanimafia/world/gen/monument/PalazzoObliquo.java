package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * A palace of Via Garibaldi, the Rua Nova of the old city, drawn from its photographs along the line of its front. The street goes two blocks along for every one across, so the front is a flight of wide
 * steps: whatever opens on it is two blocks wide, one step, or four, two steps brought to the same line. Behind it the rooms, with who works there; the other sides are plain.
 */
abstract class PalazzoObliquo extends Palazzo {
	/** The column where the first step begins, at the western end, and its row. */
	protected final int x0, z0;
	/** Whether the front looks south, from the northern side of the street. */
	protected final boolean south;
	protected final Storeys storeys;
	protected final Mobilia mobilia = new Mobilia();
	protected static final String NEON = "trapani_mafia:plafoniera_neon[facing=north,lit=true]";
	/** The first and the last column of the front: the corners may be a column by themselves. */
	private final int west, east;

	protected PalazzoObliquo(List<Building> buildings, int index, int x0, int z0, int west, int east, boolean south, Storeys storeys) {
		super(buildings, index);
		this.x0 = x0;
		this.z0 = z0;
		this.west = west;
		this.east = east;
		this.south = south;
		this.storeys = storeys;
	}

	/** Draws a column of the front from the paving to the roof. */
	protected abstract void face(int x, Column c);

	/** The first step of the portal, two steps wide. */
	protected abstract int portal();

	/** What stands out of the roof or of the wall, in whatever column. */
	protected void over(int x, int z, Column c) {
	}

	/**
	 * A room of the ground floor with a purpose: the columns and the rows of its walls (on the side of the street they may go past the front, which closes it), its floor, its lamps, and the openings in the
	 * walls, {x, z} after {x, z}.
	 */
	protected record Sala(int x0, int z0, int x1, int z1, String floor, String lamp, int... doors) {
		boolean has(int x, int z) {
			return x >= x0 && x <= x1 && z >= z0 && z <= z1;
		}

		boolean wall(int x, int z) {
			for (int k = 0; k < doors.length; k += 2) {
				if (doors[k] == x && doors[k + 1] == z) {
					return false;
				}
			}
			return x == x0 || x == x1 || z == z0 || z == z1;
		}
	}

	protected final java.util.List<Sala> halls = new java.util.ArrayList<>();

	/** The rooms with a purpose instead of the plain ones. */
	private void room(int x, int z, Column c) {
		int ceiling = storeys.floors()[0];
		for (Sala sala : halls) {
			if (!sala.has(x, z)) {
				continue;
			}
			c.set(0, sala.floor).fill(1, ceiling - 1, sala.wall(x, z) ? BIANCO : AIR).set(ceiling, SOLAIO);
			if (!sala.wall(x, z) && Math.floorMod(x, 5) == 2 && Math.floorMod(z, 4) == 1) {
				c.set(ceiling - 1, sala.lamp);
			}
			return;
		}
	}

	/** Whether a moulding runs under the roof, or the pieces of the front have their own. */
	protected boolean moulded() {
		return true;
	}

	/** How high the portal stands out with its second step brought forward: the whole front, or only its foot. */
	protected int foot() {
		return storeys.top();
	}

	protected final String out() {
		return south ? "south" : "north";
	}

	protected final int step(int x) {
		return Math.floorDiv(x - x0, 2);
	}

	/** The row of the front at a step, at height {@code y}: the step of the portal that is drawn back comes to the line of the other. */
	protected final int row(int step, int y) {
		int forward = south ? portal() : portal() + 1;
		return z0 - Math.max(0, (step == portal() || step == portal() + 1) && y <= foot() ? forward : step);
	}

	protected final int depth(int x, int z, int y) {
		int row = row(step(x), y);
		return south ? row - z : z - row;
	}

	protected final boolean across(int x) {
		return x >= west && x <= east;
	}

	/** Two columns of the portal have the leaves of the door: the first of them. */
	@Override
	public int[] entrance() {
		return new int[] {x0 + 2 * portal() + 1, row(portal(), 1)};
	}

	@Override
	public boolean covers(int x, int z) {
		if (!across(x)) {
			return inside(x, z);
		}
		int depth = Math.max(depth(x, z, 1), depth(x, z, storeys.top()));
		return depth >= 0 && (depth <= 2 || inside(x, z));
	}

	@Override
	public boolean keepsDoor(int x, int z) {
		return !across(x) || Math.abs(depth(x, z, 1)) > 4;
	}

	@Override
	public List<int[]> posts() {
		return mobilia.posts();
	}

	@Override
	public List<int[]> guests() {
		return mobilia.guests();
	}

	@Override
	protected final void column(int x, int z, Column c) {
		build(x, z, c);
		mobilia.column(x, z, c);
		over(x, z, c);
	}

	private void build(int x, int z, Column c) {
		int top = storeys.top(), low = depth(x, z, 1), high = depth(x, z, top);
		if (!across(x)) {
			if (inside(x, z)) {
				storeys(x, z, storeys, c);
			}
			return;
		}
		if (Math.max(low, high) < 0) {
			cornice(x, z, c);
			return;
		}
		boolean end = x == west || x == east;
		if (low == 0 || high == 0) {
			face(x, c);
			if (high < 0) { // only the portal comes this far
				for (int y = foot() + 1; y < Column.MAX; y++) {
					c.set(y, null);
				}
				cornice(x, z, c);
			} else if (low > 0) {
				c.set(0, "minecraft:polished_andesite").clear(1, foot() - 1).set(foot(), SOLAIO);
				turns(x, z, low, high, c);
			}
		} else if (Math.min(low, high) <= 2) {
			c.own().set(0, end ? storeys.base() : "minecraft:polished_andesite").fill(1, top - 1, end ? storeys.wall() : AIR);
			for (int floor : storeys.floors()) {
				c.set(floor, end ? storeys.course() : floor == top ? "minecraft:smooth_stone" : SOLAIO);
			}
			if (end) {
				c.set(top + 1, cap());
			}
			turns(x, z, low, high, c);
		} else if (inside(x, z)) {
			storeys(x, z, storeys, c);
		} else {
			return;
		}
		if (low > 0 && !end && !beside(x, z, 1)) {
			room(x, z, c);
		}
	}

	/** Whether the street, or what is before the front, is right beside the column at height {@code y}: the line comes forward there by more than a block. */
	private boolean beside(int x, int z, int y) {
		return across(x - 1) && depth(x - 1, z, y) < 0 || across(x + 1) && depth(x + 1, z, y) < 0;
	}

	/** The wall that turns the corner where the portal comes forward by more than the front does at each step: its foot, what is over it. */
	private void turns(int x, int z, int low, int high, Column c) {
		int top = storeys.top();
		if (low > 0 && beside(x, z, 1)) {
			c.fill(1, Math.min(foot(), storeys.foot()), storeys.base()).fill(storeys.foot() + 1, Math.min(foot(), top), storeys.wall());
		}
		if (high > 0 && foot() < top && beside(x, z, top)) {
			c.fill(foot() + 1, top, storeys.wall());
		}
		if (high > 0 && beside(x, z, top)) {
			c.set(top, storeys.course()).set(top + 1, cap());
		}
	}

	private boolean wall(int x, int z) {
		return across(x) && depth(x, z, storeys.top()) >= 0;
	}

	/** The moulding under the roof, carried along the steps of the front and round their corners. */
	private void cornice(int x, int z, Column c) {
		if (!moulded()) {
			return;
		}
		boolean n = wall(x, z - 1), e = wall(x + 1, z), s = wall(x, z + 1), w = wall(x - 1, z);
		String facing = n ? "north" : e ? "east" : s ? "south" : w ? "west" : null, shape = "straight";
		if (facing == null) {
			for (int oz = -1; oz <= 1 && facing == null; oz += 2) {
				for (int ox = -1; ox <= 1 && facing == null; ox += 2) {
					if (wall(x + ox, z + oz)) {
						facing = oz < 0 ? "north" : "south";
						shape = oz < 0 == ox > 0 ? "outer_right" : "outer_left";
					}
				}
			}
		} else if (n && (e || w)) {
			shape = e ? "inner_right" : "inner_left";
		} else if (e && s) {
			shape = "inner_right";
		} else if (s && w) {
			shape = "inner_right";
		}
		if (facing != null) {
			c.set(storeys.top(), "trapani_mafia:cornicione[facing=" + facing + ",half=top,shape=" + shape + "]");
		}
	}

	/** The part on the column x of a piece that begins at the step {@code from}. */
	protected final void piece(Column c, int x, int from, int wide, int y, int rows, String id) {
		int k = x - x0 - 2 * from;
		if (k < 0 || k >= wide) {
			return;
		}
		int part = south ? wide - 1 - k : k; // the parts go from the right of whoever looks at it
		for (int row = 0; row < rows; row++) {
			c.set(y + row, "trapani_mafia:" + id + "[facing=" + out() + (wide * rows > 1 ? ",part=" + (wide * row + part) : "") + "]");
		}
	}

	protected final String one(String id) {
		return "trapani_mafia:" + id + "[facing=" + out() + "]";
	}

	/** The two leaves in the middle of the portal. */
	protected final void leaves(int x, Column c) {
		int k = x - x0 - 2 * portal();
		if (k == 1 || k == 2) {
			leaf(c, 1, out(), (k == 2) == south ? 1 : -1);
		}
	}
}
