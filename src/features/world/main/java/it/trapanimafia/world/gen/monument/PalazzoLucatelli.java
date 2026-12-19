package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo Lucatelli, the old hospital on the square that has its name, from its photographs and from the laser: the front looks east on the fountain, three bays of white plaster between strips of tufa. In
 * the two side ones the door of the stores between two little barred windows, and over it a great window with a balcony of stone and another small one on top; in the middle the portal, four columns of grey
 * marble on their pedestals, with the balcony of iron over it. One goes up to it by two flights of steps along the wall, behind a parapet of tufa that goes up with them. The front is straight, where OSM
 * has it slanting on the blocks; the other sides are plain.
 */
final class PalazzoLucatelli extends Palazzo {
	static final long OSM = -20814987L;
	/** The front: its row, the column on the left of whoever looks at it from the square (the southern end), how many there are. */
	private static final int PLANE = -409, LEFT = 324, LONG = 27;
	/** How deep the part is that the straight front adds to the outline, or takes from it. */
	private static final int NEW = 4;
	/** The middle bay, from its first column to its last; the floor of the portal over the square; how deep the hall behind it is. */
	private static final int MIDDLE = 10, LAST = 16, LANDING = 2, HALL = 6;
	private static final Storeys STOREYS = new Storeys(new int[] {7, 12, 16}, BIANCO, TUFO, 2, TUFO);
	private static final String OUT = "east", GREY = "trapani_mafia:marmo";

	PalazzoLucatelli(List<Building> buildings, int index) {
		super(buildings, index);
	}

	/** Which column of the front a row is, from the left of whoever looks at it. */
	private static int u(int z) {
		return LEFT - z;
	}

	private static boolean across(int u) {
		return u >= 0 && u < LONG;
	}

	/** How far the column is from the middle of the front: the two sides are alike. */
	private static int aside(int u) {
		return Math.abs(u - LONG / 2);
	}

	@Override
	public String title() {
		return "Palazzo Lucatelli";
	}

	/** The door of the stores on the left: on the paving, as every door of a lot. */
	@Override
	public int[] entrance() {
		return new int[] {PLANE, LEFT - 5};
	}

	@Override
	public int margin() {
		return 4;
	}

	@Override
	public Plaque plaque() {
		return new Plaque(PLANE + 1, 3, LEFT - 1, OUT);
	}

	@Override
	public boolean covers(int x, int z) {
		int depth = PLANE - x;
		return depth >= 0 && (inside(x, z) || depth < NEW && across(u(z)));
	}

	@Override
	public boolean keepsDoor(int x, int z) {
		return PLANE - x > NEW || !across(u(z));
	}

	@Override
	protected void column(int x, int z, Column c) {
		int depth = PLANE - x, u = u(z);
		boolean across = across(u);
		if (depth < 0) {
			if (depth >= -3) {
				steps(u, -depth, c);
			}
			if (depth == -1 && across) {
				c.set(STOREYS.top(), mould("west"));
			}
			return;
		}
		if (depth == 0 && across) {
			front(u, c);
		} else if (depth < NEW && across) {
			behind(u, c);
		} else if (inside(x, z)) {
			storeys(x, z, STOREYS, c);
		} else {
			return;
		}
		if (depth > 0 && u >= MIDDLE && u <= LAST) {
			hall(u, depth, c);
		}
	}

	private static void piece(Column c, int y, int rows, int wide, String id, int k) {
		for (int row = 0; row < rows; row++) {
			c.set(y + row, "trapani_mafia:" + id + "[facing=" + OUT + ",part=" + (wide * row + wide - 1 - k) + "]"); // the parts go from the right of whoever looks at it
		}
	}

	private void front(int u, Column c) {
		int top = STOREYS.top(), side = aside(u);
		boolean strip = side >= 11 || side == 4 || side == 5;
		c.own().set(0, TUFO).fill(1, top, strip ? TUFO : BIANCO).set(7, TUFO).set(top, TUFO).set(top + 1, cap());
		if (side >= 11) {
			c.set(2, PIETRA); // the moulding round the foot of the corners
		}
		if (side <= 3) { // the portal, the columns on both sides of it, the balcony
			c.fill(1, LANDING, TUFO);
			if (side >= 2) {
				piece(c, LANDING + 1, 6, 2, "colonne_lucatelli", u < LONG / 2 ? u - MIDDLE : u - LAST + 1);
			} else {
				piece(c, LANDING + 1, 6, 3, "portale_lucatelli", u - MIDDLE - 2);
				piece(c, 9, 7, 3, "balcone_lucatelli", u - MIDDLE - 2);
			}
			if (side == 0) {
				leaf(c, LANDING + 1, OUT, 0);
			}
		} else if (!strip) {
			int k = u < LONG / 2 ? u - 4 : u - 20;
			if (k >= 0 && k < 3) {
				piece(c, 1, 6, 3, "portone_lucatelli", k);
				piece(c, 7, 8, 3, "finestra_lucatelli", k);
				if (k == 1) {
					leaf(c, 1, OUT, 0);
				}
			} else {
				piece(c, 2, 2, 1, "finestrella_lucatelli", 0);
			}
		}
	}

	/** The rooms right behind the front, where its line and the outline do not agree: the floors, the walls at the two ends. */
	private void behind(int u, Column c) {
		boolean end = u == 0 || u == LONG - 1;
		c.own().set(0, end ? TUFO : "minecraft:polished_andesite").fill(1, STOREYS.top() - 1, end ? TUFO : AIR);
		for (int floor : STOREYS.floors()) {
			c.set(floor, end ? TUFO : floor == STOREYS.top() ? "minecraft:smooth_stone" : SOLAIO);
		}
		if (end) {
			c.set(STOREYS.top() + 1, cap());
		}
	}

	/** The hall behind the portal, its floor as high as the landing, and at the end of it the steps that go down to the rooms. */
	private void hall(int u, int depth, Column c) {
		if (depth > HALL + 2 * LANDING) {
			return;
		}
		boolean wall = u == MIDDLE || u == LAST;
		c.fill(1, 6, wall ? BIANCO : AIR);
		if (wall) {
			return;
		}
		if (depth <= HALL) {
			c.fill(1, LANDING - 1, TUFO).set(LANDING, GREY);
			if (depth == 3 && u == LONG / 2) {
				c.set(6, LANTERNA);
			}
		} else {
			rise(c, 2 * LANDING - (depth - HALL), GREY);
		}
	}

	/** A step as high as {@code halves} half blocks. */
	private static void rise(Column c, int halves, String stone) {
		c.fill(1, halves / 2, stone);
		if (halves % 2 != 0) {
			c.set(halves / 2 + 1, slab(stone, false));
		}
	}

	/** The two flights along the wall up to the landing before the portal, and the parapet {@code out} blocks from the front, as high over each step. */
	private void steps(int u, int out, Column c) {
		int gone = Math.max(0, aside(u) - 3), halves = 2 * LANDING - gone;
		if (halves < 0 || halves == 0 && out != 3) {
			return;
		}
		if (out == 3) {
			rise(c, halves + 2, TUFO);
		} else {
			c.fill(1, (halves - 1) / 2, TUFO);
			rise(c, halves, LASTRE);
		}
	}
}
