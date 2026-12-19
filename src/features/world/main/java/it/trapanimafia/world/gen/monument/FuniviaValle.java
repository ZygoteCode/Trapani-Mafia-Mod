package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.live.funivia.Linea;

import java.util.List;

/**
 * The lower station of the cableway of Erice, at the corner of Via Capua and the road up the mountain, on its outline in OSM; how the real one is dressed is not
 * known to us, so it is dressed as stations of its years are, white render, glass and a vault of white steel along the line. One goes in from Via Capua into the hall of the
 * ticket windows and of the machines, climbs to the first floor where the cabins go slowly round the wheel, and gets in on the southern platform; who comes down gets
 * off on the northern one and goes out through the wing, down its stairs, onto Via Erice. Behind the wheel is the store: the cabins come out of it in the morning and
 * go back into it at night. The rope, the wheel, the rails and the cabins are drawn by the clients (FuniviaRenderer).
 */
final class FuniviaValle extends Monument {
	static final long OSM = 718502436L, WING = 105447154L;
	/** The platform; where the vault of the roof begins; the roof of the wing. */
	private static final int FLOOR = 5, EAVES = 12, WING_ROOF = 11;
	private static final String STEEL = "trapani_mafia:acciaio_bianco", BLUE = "trapani_mafia:acciaio_blu", TILES = "trapani_mafia:pavimento_gres", HALL = "trapani_mafia:graniglia",
			EDGE = "minecraft:yellow_concrete", TRENCH = "trapani_mafia:cemento_vista_lastra[type=bottom]", COVER = "trapani_mafia:acciaio_bianco_lastra[type=bottom]",
			LIGHT = "trapani_mafia:plafoniera_neon[facing=north,lit=true]";
	/** How far from the way of the cabins their trench reaches, and the yellow strip beyond it. */
	private static final double TRACK = 1.15, STRIP = 1.65;
	/** The store of the cabins, behind the wheel: from where to where along the line, how wide; the wall with the two doors the cabins go through. */
	private static final double STORE_FROM = -10, STORE_TO = -6, STORE_WIDE = 5.4;
	/** The stairs from the hall to the platforms: five steps eastwards, two blocks wide. */
	private static final int STAIRS_X = 3346, STAIRS_Z = -639;
	/** The wall at the back of the hall, with the ticket windows: the offices and the machines are behind it. */
	private static final int BACK = 3349;

	private final int wingIndex;
	private final Polygon2 wing;
	private final Mobilia things = new Mobilia();

	FuniviaValle(List<Building> buildings, int index) {
		super(buildings, index);
		int found = -1;
		for (int b = 0; b < buildings.size() && found < 0; b++) {
			found = buildings.get(b).osmRef() == WING ? b : -1;
		}
		wingIndex = found;
		wing = found < 0 ? null : buildings.get(found).shape();
		// the hall: two ticket windows, the machines against the northern wall, the benches; the turnstiles at the top of the stairs
		things.window(BACK, -649, "west").window(BACK, -646, "west");
		things.put("biglietteria_automatica", 3343, 1, -651, "south", 1, 2).put("biglietteria_automatica", 3345, 1, -651, "south", 1, 2);
		things.bench("panca_attesa", 3343, -643, "north", 2).bench("panca_attesa", 3346, -643, "north", 2);
		things.put("bacheca", 3342, 1, -649, "east", 1, 2);
		things.put("tornello", 3352, FLOOR + 1, -640, "east", 1, 1).put("tornello", 3352, FLOOR + 1, -638, "east", 1, 1);
	}

	@Override
	public String name() {
		return "funivia_valle";
	}

	@Override
	public String title() {
		return "Funivia di Erice, stazione di valle";
	}

	@Override
	public int[] also() {
		return wingIndex < 0 ? new int[0] : new int[] {wingIndex};
	}

	@Override
	public int margin() {
		return 10;
	}

	@Override
	public int[] entrance() {
		return new int[] {3341, -645};
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || wing(x, z);
	}

	@Override
	public List<int[]> posts() {
		return things.posts();
	}

	@Override
	public List<int[]> guests() {
		return things.guests();
	}

	private boolean wing(int x, int z) {
		return wing != null && !inside(x, z) && wing.containsBlock(x, z);
	}

	/** A column of the building with a side neighbour out of it. */
	private boolean border(int x, int z) {
		return covers(x, z) && !(covers(x - 1, z) && covers(x + 1, z) && covers(x, z - 1) && covers(x, z + 1));
	}

	/** A column of the main building beside the wing: the wall between the two. */
	private boolean between(int x, int z) {
		return inside(x, z) && (wing(x - 1, z) || wing(x + 1, z) || wing(x, z - 1) || wing(x, z + 1));
	}

	/** How far a column is from the way of the cabins: along the two platforms, round the wheel, straight back into the store. */
	static double track(double s, double side) {
		double along = Math.abs(Math.abs(side) - Linea.HALF);
		if (s >= 0) {
			return along;
		}
		double round = Math.abs(Math.hypot(s, side) - Linea.HALF);
		return s > STORE_FROM + 1 ? Math.min(round, along) : round;
	}

	private static boolean stairwell(int x, int z) {
		return x >= STAIRS_X && x <= STAIRS_X + 3 && (z == STAIRS_Z || z == STAIRS_Z + 1);
	}

	private static boolean store(double s, double side) {
		return s >= STORE_FROM && s < STORE_TO && Math.abs(side) <= STORE_WIDE;
	}

	@Override
	protected void column(int x, int z, Column c) {
		double[] l = Linea.along(x + 0.5, z + 0.5);
		double s = l[0], side = l[1];
		if (!covers(x, z)) {
			outside(x, z, s, side, c);
			return;
		}
		c.own();
		if (wing(x, z)) {
			wingColumn(x, z, s, side, c);
			return;
		}
		c.set(0, HALL);
		int top = vault(side);
		c.set(top, STEEL);
		if (Math.floorMod((int) Math.floor(s), 6) == 2 && !border(x, z) && Math.abs(Math.abs(side) - 5) < 0.5) {
			c.set(top - 1, "minecraft:sea_lantern"); // the lamps under the vault
		}
		floor(x, z, s, side, c);
		if (border(x, z)) {
			wall(x, z, s, side, top, c);
			return;
		}
		if (between(x, z)) {
			c.fill(1, 4, BIANCO).fill(FLOOR + 1, EAVES - 1, BIANCO);
			if (s > -0.5 && s < 1.5) {
				c.clear(FLOOR + 1, FLOOR + 3); // the way out, to the stairs of the wing
			}
			return;
		}
		ground(x, z, s, side, c);
		upstairs(x, z, s, side, c);
		things.column(x, z, c);
	}

	/** The vault of the roof along the line: half a block at a time, highest over the middle of the platforms. */
	private static int vault(double side) {
		double u = Math.clamp((side - 2) / 10.5, -1, 1);
		return EAVES + (int) Math.round(3 * (1 - u * u));
	}

	/** The floor of the platforms: the trench the cabins hang in, the yellow strip at its edge, the island between the two ways, the hole of the stairs. */
	private void floor(int x, int z, double s, double side, Column c) {
		if (stairwell(x, z)) {
			c.set(FLOOR, Column.AIR);
			return;
		}
		double d = track(s, side);
		boolean island = s >= 0 && Math.abs(side) < Linea.HALF - TRACK || s < 0 && Math.hypot(s, side) < Linea.HALF - TRACK;
		if (d <= TRACK && s > STORE_FROM) {
			c.set(FLOOR, TRENCH);
		} else if (island) {
			c.set(FLOOR, TILES).set(FLOOR + 1, COVER);
		} else {
			c.set(FLOOR, d <= STRIP && s > STORE_TO ? EDGE : TILES);
		}
	}

	/** The walls: glass on Via Capua below, white render elsewhere, the blue band of the floor; glass between white posts above, open where the cabins go out. */
	private void wall(int x, int z, double s, double side, int top, Column c) {
		boolean street = x <= 3342, east = s > 12.6 && Math.abs(side) < 5.6;
		boolean post = Math.floorMod(street ? z : (int) Math.floor(s), 3) == 0;
		if (street) {
			c.set(1, STEEL).fill(2, 4, post ? STEEL : VETRO);
			if (z == -645 || z == -646) {
				c.clear(1, 3); // the way in, open while the cableway runs
			}
		} else {
			c.fill(1, 4, BIANCO);
			if (!post && Math.floorMod((int) Math.floor(s), 3) == 1) {
				c.set(3, VETRO);
			}
		}
		c.set(FLOOR, BLUE);
		if (east) {
			floor(x, z, s, side, c);
			return; // open, from the platform to the vault
		}
		c.fill(FLOOR + 1, top - 1, post ? STEEL : VETRO);
	}

	/** The hall of the ground floor, with the stairs; behind its back wall the offices and the rooms of the machines. */
	private void ground(int x, int z, double s, double side, Column c) {
		if (stairwell(x, z)) {
			int step = x - STAIRS_X + 1;
			c.fill(1, step - 1, HALL).set(step, stairs("trapani_mafia:graniglia", "east", false));
			return;
		}
		if (x == STAIRS_X + 4 && (z == STAIRS_Z || z == STAIRS_Z + 1)) {
			c.fill(1, 4, HALL).set(FLOOR, stairs("trapani_mafia:graniglia", "east", false)); // the last step, as high as the platform
			return;
		}
		if (x == BACK && z < STAIRS_Z) {
			c.fill(1, 4, BIANCO);
			if (z == -643) {
				c.clear(1, 2); // the door of the offices
			}
			return;
		}
		if (x > BACK && z >= STAIRS_Z) {
			c.fill(1, 4, HALL); // under the landing at the top of the stairs
			return;
		}
		if (Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1) {
			c.set(4, LIGHT);
		}
	}

	/** Over the hall: the store of the cabins behind the wheel, the room where one waits, the glass round the hole of the stairs. */
	private void upstairs(int x, int z, double s, double side, Column c) {
		if (store(s, side)) {
			boolean shell = s < STORE_FROM + 1 || Math.abs(side) > STORE_WIDE - 1, doors = s >= STORE_TO - 1;
			if (shell) {
				c.fill(FLOOR + 1, EAVES - 1, BIANCO);
			} else if (doors) {
				c.fill(FLOOR + 1, EAVES - 1, BIANCO);
				if (Math.abs(Math.abs(side) - Linea.HALF) < 1.3) {
					c.clear(FLOOR + 1, FLOOR + 3); // where the cabins go in and come out
				}
			} else {
				c.set(EAVES - 2, BIANCO); // a low ceiling: the store is dark
			}
			return;
		}
		// glass round the hole of the stairs, on the side of the room and at its low end
		if (z == STAIRS_Z - 1 && x >= STAIRS_X && x <= STAIRS_X + 3) {
			c.set(FLOOR + 1, "minecraft:glass_pane[east=true,west=true]");
		} else if (x == STAIRS_X - 1 && (z == STAIRS_Z || z == STAIRS_Z + 1)) {
			c.set(FLOOR + 1, "minecraft:glass_pane[north=true,south=true]");
		}
		if (s < STORE_FROM && Math.floorMod(x, 5) == 2 && z == -647) {
			c.set(FLOOR + 1, stairs("minecraft:spruce", "south", false)); // the benches of the room upstairs, towards the platforms
		}
	}

	/** The wing: a landing as high as the platform, four steps down, the corridor to the door on Via Erice. */
	private void wingColumn(int x, int z, double s, double side, Column c) {
		c.set(1, HALL).set(WING_ROOF, "trapani_mafia:terrazza_guaina");
		if (border(x, z) && !between(x, z)) {
			c.fill(2, WING_ROOF - 1, BIANCO);
			if (x == 3357 && z == -663 || x == 3356 && z == -663) {
				c.clear(2, 3); // onto Via Erice
			} else if (Math.floorMod((int) Math.floor(s), 3) == 1) {
				c.set(3, VETRO).set(7, VETRO).set(8, VETRO);
			}
			return;
		}
		c.clear(2, WING_ROOF - 1);
		if (side > -10.4) {
			// the lane of the stairs, along the wall of the platform
			if (s < 1) {
				c.fill(2, FLOOR, HALL);
			} else if (s < 4) {
				int step = 4 - (int) Math.floor(s - 1); // 4, 3, 2
				c.fill(2, step - 1, HALL).set(step, stairs("trapani_mafia:graniglia", "west", false));
			}
		} else if (side > -11.2 && s < 4) {
			// the glass along the stairs, over the corridor below
			c.set(s < 1 ? FLOOR + 1 : 5 - (int) Math.floor(s - 1), "minecraft:glass_pane[east=true,west=true]");
		}
		if (Math.floorMod(x, 4) == 2 && Math.floorMod(z, 3) == 0) {
			c.set(WING_ROOF - 1, LIGHT);
		}
	}

	/** Round it: the name over the door on Via Capua, the canopy over the way out of the cabins, the hedge under them. */
	private void outside(int x, int z, double s, double side, Column c) {
		if (x == 3340 && z >= -646 && z <= -644) {
			c.set(8, "trapani_mafia:scritta_funivia[facing=west,part=" + (z + 646) + "]");
			return;
		}
		if (s > 13 && s < 17.5 && Math.abs(side) < 5.6) {
			c.set(EAVES + 1, slab(STEEL, false));
		}
		if (s > 13 && s < 22 && Math.abs(side) < 4.8) {
			c.set(ground(x, z) + 1, "trapani_mafia:siepe"); // nobody walks under the cabins as they leave
		}
	}
}
