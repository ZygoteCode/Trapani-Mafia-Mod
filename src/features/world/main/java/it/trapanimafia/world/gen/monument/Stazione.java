package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.List;

/**
 * The railway station of Trapani, on Piazza Umberto I, from its photographs: two storeys of yellow stone, eleven arches with green
 * doors below and as many windows with their shutters above, two pavilions of three that stand a step forward, the attic in the middle
 * with the clock between its volutes; the same order goes round the corner, along the wing towards the tracks. One goes in by the arch
 * on the left of the middle, as everybody does, through the hall and out onto the platforms.
 * <p>
 * OSM has its front slanting five degrees on the blocks, in three steps; here it is straight, as a front is, and the pavement before it
 * takes the difference.
 */
final class Stazione extends Monument {
	static final long OSM = 105182341L;
	private static final long WING = 105182342L;
	/** The string course, the cornice. */
	private static final int FIRST = 6, TOP = 12;
	/** The face of the pavilions and the back, towards the platforms; the two ends. */
	private static final int FRONT = 460, BACK = 470, NORTH = 64, SOUTH = 111;
	private static final int JOINT = 468; // where the wing starts
	private static final int LENGTH = 24; // of the part between the pavilions
	/** The first of the two columns of each opening: along z on the front and on the back, along x on the other sides. */
	private static final int[] WEST = {65, 69, 73, 77, 82, 87, 92, 97, 101, 105, 109}, EAST = {77, 82, 87, 92, 97, 102, 107}, ENDS_NORTH = {461, 465}, ENDS_SOUTH = {462, 467},
			SIDE = {470, 474, 478, 482, 488, 492, 496, 500, 506, 510};
	/** The arch that stands open, on the front and on the back. */
	private static final int OPEN = 77;

	private final int wingIndex;
	private final Polygon2 wing;

	Stazione(List<Building> buildings, int index) {
		super(buildings, index);
		int found = -1;
		for (int k = 0; k < buildings.size() && found < 0; k++) {
			found = buildings.get(k).osmRef() == WING ? k : -1;
		}
		wingIndex = found;
		wing = found < 0 ? null : buildings.get(found).shape();
	}

	@Override
	public String title() {
		return "Stazione di Trapani";
	}

	@Override
	public int[] entrance() {
		return new int[] {FRONT + 1, OPEN};
	}

	@Override
	public int[] also() {
		return wingIndex < 0 ? new int[0] : new int[] {wingIndex};
	}

	@Override
	public int maxX() {
		return Math.max(super.maxX(), wing == null ? Integer.MIN_VALUE : Math.floorDiv(wing.maxX, 10) + margin());
	}

	@Override
	public int minZ() {
		return Math.min(super.minZ(), wing == null ? Integer.MAX_VALUE : Math.floorDiv(wing.minZ, 10) - margin());
	}

	@Override
	public boolean covers(int x, int z) {
		return head(x, z) || wing(x, z);
	}

	private static boolean pavilion(int z) {
		return z < NORTH + (SOUTH - NORTH + 1 - LENGTH) / 2 || z > SOUTH - (SOUTH - NORTH + 1 - LENGTH) / 2;
	}

	private static int face(int z) {
		return pavilion(z) ? FRONT : FRONT + 1;
	}

	private static boolean head(int x, int z) {
		return z >= NORTH && z <= SOUTH && x >= face(z) && x <= (z < 77 ? JOINT - 1 : BACK);
	}

	/** The wing in three lengths, each straight on its street and on the platforms, where OSM has it slanting. */
	private boolean wing(int x, int z) {
		int street = x < 485 ? 65 : x < 505 ? 64 : 62, tracks = x < 482 ? 75 : x < 491 ? 76 : x < 499 ? 75 : 74;
		return wing != null && x >= JOINT && x <= 513 && z >= street && z <= tracks && !head(x, z);
	}

	/** Which of the two columns of an opening this is: 0 the first, 1 the second, -1 none. */
	private static int in(int[] openings, int at) {
		for (int o : openings) {
			if (at == o || at == o + 1) {
				return at - o;
			}
		}
		return -1;
	}

	/** Two blocks by five of a piece; {@code dx} counts its columns from the right of whoever looks at it. */
	private static void bay(Column c, int y, String id, String facing, int dx) {
		for (int k = 0; k < 5; k++) {
			c.set(y + k, "trapani_mafia:" + id + "[facing=" + facing + ",part=" + (2 * k + dx) + "]");
		}
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (covers(x, z)) {
			c.own().set(0, LASTRE);
			String wall = side(x, z);
			if (wall == null) {
				rooms(x, z, c);
			} else {
				wall(x, z, wall, c);
			}
		} else {
			before(x, z, c);
		}
	}

	/** The side a column of wall looks to; at the corners the front wins; null indoors. */
	private String side(int x, int z) {
		if (head(x, z) && x == face(z)) {
			return "west";
		}
		return !covers(x, z - 1) && z <= NORTH + 1 ? "north" : !covers(x, z + 1) && z > NORTH + 1 ? "south" : !covers(x + 1, z) ? "east" : !covers(x - 1, z) ? "west" : null;
	}

	private void wall(int x, int z, String facing, Column c) {
		boolean corner = head(x, z) && (x == FRONT && (z == NORTH || z == SOUTH || z == 75 || z == 100) || x == FRONT + 1 && (z == 76 || z == 99) || z == SOUTH && x == BACK);
		c.set(0, LISCIA).fill(1, TOP - 1, corner ? PIETRA : TUFO).set(FIRST, LISCIA).set(TOP, LISCIA).set(TOP + 1, PIETRA).set(TOP + 2, cap());
		boolean onHead = head(x, z), alongZ = facing.equals("west") || facing.equals("east");
		int[] openings = facing.equals("west") ? onHead ? WEST : new int[0] : facing.equals("east") ? onHead ? EAST : new int[0] : !onHead ? SIDE : facing.equals("north") ? ENDS_NORTH : ENDS_SOUTH;
		int at = alongZ ? z : x, k = corner ? -1 : in(openings, at);
		if (k >= 0) {
			// the parts go from the right of whoever looks at the wall
			int dx = facing.equals("west") || facing.equals("south") ? 1 - k : k;
			boolean open = alongZ && onHead && at - k == OPEN;
			bay(c, 1, open ? "arco_stazione_aperto" : "arco_stazione", facing, dx);
			bay(c, FIRST + 1, "finestra_stazione", facing, dx);
		}
		if (facing.equals("west") && onHead) {
			attic(z, c);
		}
	}

	/** Over the cornice in the middle of the front: a higher parapet and on it the clock, between two volutes, under a small pediment. */
	private static void attic(int z, Column c) {
		double s = Math.abs(z + 0.5 - 88);
		if (s < 6) {
			c.set(TOP + 2, PIETRA).set(TOP + 3, cap());
		}
		if (s < 3) {
			c.set(TOP + 3, LISCIA);
			String towards = z < 88 ? "south" : "north";
			if (s < 1) {
				for (int k = 0; k < 2; k++) {
					c.set(TOP + 4 + k, "trapani_mafia:orologio_stazione[facing=west,part=" + (2 * k + (z < 88 ? 1 : 0)) + "]");
				}
				c.set(TOP + 6, LISCIA).set(TOP + 7, cap());
			} else if (s < 2) {
				c.fill(TOP + 4, TOP + 5, LISCIA).set(TOP + 6, stairs("minecraft:smooth_sandstone", towards, false));
			} else {
				c.set(TOP + 4, stairs("minecraft:smooth_sandstone", towards, false));
			}
		}
	}

	/** What stands out of the front and before it: the cornice, the name, the pots between the doors. */
	private void before(int x, int z, Column c) {
		boolean west = z >= NORTH && z <= SOUTH && x == face(z) - 1;
		if (west) {
			c.set(TOP, mould("east"));
			if (z == 87 || z == 88) {
				c.set(FIRST + 5, "trapani_mafia:scritta_stazione[facing=west,part=" + (z == 88 ? 0 : 1) + "]");
			}
			if (z == 90 || z == 95 || z == 99 || z == 85) {
				c.set(1, "trapani_mafia:palma_vaso[facing=west,part=0]").set(2, "trapani_mafia:palma_vaso[facing=west,part=1]");
			}
		} else if (covers(x, z + 1) && z < NORTH + 1) {
			c.set(TOP, mould("south"));
		} else if (z == SOUTH + 1 && head(x, z - 1)) {
			c.set(TOP, mould("north"));
		}
	}

	/** The hall as long as the front between the pavilions, the waiting room and the ticket office in them; the offices above. */
	private void rooms(int x, int z, Column c) {
		c.set(FIRST, SOLAIO).set(TOP, "minecraft:smooth_stone");
		if (x == 462 && z == 80) {
			// the ticket machine of the trains, against the front by the way in
			c.set(1, "trapani_mafia:biglietteria_automatica[facing=east,part=0]").set(2, "trapani_mafia:biglietteria_automatica[facing=east,part=1]");
			return;
		}
		if (head(x, z)) {
			boolean across = z == 75 || z == 100, door = x == 465 || x == 466;
			if (across) {
				c.fill(1, FIRST - 1, BIANCO).fill(FIRST + 1, TOP - 1, BIANCO);
				if (door) {
					c.clear(1, 3).clear(FIRST + 1, FIRST + 3);
				} else if (z == 100 && (x == 463 || x == 468)) {
					c.set(1, LEGNO).fill(2, 3, VETRO); // the windows of the ticket office
				}
			} else if (z == 88) {
				c.fill(FIRST + 1, TOP - 1, door ? AIR : BIANCO).fill(FIRST + 4, TOP - 1, BIANCO);
			}
			if (x == BACK - 1 && z > 83 && z < 99 && in(EAST, z) < 0) {
				c.set(1, stairs("minecraft:spruce", "east", false)); // the benches
			}
			if (x == 465 && Math.floorMod(z, 6) == 4 && !across) {
				c.set(FIRST - 1, LANTERNA).set(TOP - 1, LANTERNA);
			}
			flight(x, z, c);
		} else {
			boolean across = x == JOINT || x == 486 || x == 505;
			if (across) {
				c.fill(1, FIRST - 1, BIANCO).fill(FIRST + 1, TOP - 1, BIANCO);
				if (z == 69 || z == 70) {
					c.clear(1, 3).clear(FIRST + 1, FIRST + 3);
				}
			} else if (z == 70 && Math.floorMod(x, 6) == 3) {
				c.set(FIRST - 1, LANTERNA).set(TOP - 1, LANTERNA);
			}
		}
	}

	/** The stairs to the offices, along the southern wall of the hall's pavilion. */
	private static void flight(int x, int z, Column c) {
		int step = x - 462;
		if (z != 106 || step < 0 || step > 6) {
			return;
		}
		if (step < 6) {
			c.fill(1, step, LISCIA).set(step + 1, stairs("minecraft:smooth_sandstone", "east", false));
			if (step > 1) {
				c.clear(step + 2, FIRST + 3); // the head of whoever climbs
			}
		}
	}
}
