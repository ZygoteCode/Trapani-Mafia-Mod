package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Torretta Pepoli, the little castle the count Agostino Pepoli had built on a spur of rock under the Castello di Venere
 * to study and to see his friends: to the north the square tower with its low pink dome and an arched window to each side,
 * to the south the round one with square merlons, its band of white and blue tiles, ivy at the foot; between them a roof of
 * tiles and the narrow balcony that joins the two; under them all the lower storey, with its terrace over the rock.
 */
final class TorrettaPepoli extends Rocca {
	static final long OSM = 144327013L;
	/** The terrace, the balcony, the cornice of the square tower, the terrace of the round one; the top of the spur of rock under them. */
	private static final int SPUR = -5, T = 5, BALCONY = 9, SQUARE = 14, ROUND = 15, RX = 6909, RZ = -1838, DOOR_Z = -1842;

	private final int door;

	TorrettaPepoli(List<Building> buildings, int index) {
		super(buildings, index);
		int x = 6896;
		while (!inside(x, DOOR_Z) && x < 6908) {
			x++;
		}
		door = x;
	}

	@Override
	public int[] entrance() {
		return new int[] {door, DOOR_Z};
	}

	@Override
	protected int base() {
		return terrain(6901, DOOR_Z);
	}

	@Override
	public Plaque plaque() {
		return new Plaque(door - 1, 3, DOOR_Z + 2, "west");
	}

	private static double round(int x, int z) {
		return Math.hypot(x - RX, z - RZ);
	}

	/** Blocks from the nearest face of the square tower, less than 0 outside. */
	private static int square(int x, int z) {
		return Math.min(Math.min(x - 6905, 6913 - x), Math.min(z + 1854, -1846 - z));
	}

	private static boolean balcony(int x, int z) {
		return x >= 6905 && x <= 6906 && z > -1846 && z < -1838 && round(x, z) > 2.6;
	}

	private static boolean roof(int x, int z) {
		return x > 6906 && x <= 6912 && z > -1846 && z <= -1838 && round(x, z) > 2.6;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || round(x, z) <= 2.6 || square(x, z) >= 0 || balcony(x, z) || roof(x, z);
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			outside(x, z, c);
			return;
		}
		int g = ground(x, z);
		boolean open = covers(x - 1, z) && covers(x + 1, z) && covers(x, z - 1) && covers(x, z + 1);
		c.own();
		if (round(x, z) <= 2.6) {
			roundTower(x - RX, z - RZ, g, c);
			return;
		}
		// the lower storey: plaster on the rock, small arched windows
		if (!open) {
			c.fill(Math.min(g - 1, 0), T, CREMA).fill(Math.min(g - 1, 0), Math.min(g + 1, 0), ERICE).fill(g - 1, SPUR, ROCCIA);
			if (Math.floorMod(x + z, 4) == 0) {
				for (int y : new int[] {2, -3}) {
					if (y > g + 1) {
						c.set(y, VETRO).set(y + 1, CONCI);
					}
				}
			}
		} else {
			c.fill(Math.min(g, 0), -1, ROCCIA).set(0, "minecraft:polished_diorite").clear(1, T - 1).set(T, SOLAIO);
			if (x == 6907 && z == -1843) {
				c.set(T - 1, LANTERNA);
			}
		}
		if (x <= door + 1 && Math.abs(z - DOOR_Z) <= 1) {
			c.set(0, LASTRE).clear(1, 2).set(3, z == DOOR_Z ? AIR : stairs("minecraft:smooth_sandstone", z < DOOR_Z ? "north" : "south", true));
		}
		int q = square(x, z);
		if (q >= 0) {
			squareTower(x, z, q, g, c);
		} else if (balcony(x, z)) {
			c.fill(T, BALCONY - 1, CREMA).set(BALCONY, "minecraft:smooth_quartz");
			if (x == 6905) {
				c.set(BALCONY + 1, bars(true));
			}
		} else if (roof(x, z)) {
			int halves = 9 - (x - 6906);
			c.fill(T, T, CREMA);
			tiled(c, T, Math.max(2, halves), true, COPPI_VECCHI, CREMA);
		} else {
			c.set(T, "minecraft:smooth_quartz");
			if (!open) {
				c.set(T + 1, balustrade(!covers(x - 1, z) || !covers(x + 1, z)));
			}
		}
	}

	private void squareTower(int x, int z, int q, int g, Column c) {
		int across = x - 6905 == q || 6913 - x == q ? z + 1850 : x - 6909;
		boolean corner = (x == 6905 || x == 6913) && (z == -1854 || z == -1846), alongZ = x == 6905 || x == 6913;
		if (q == 0) {
			c.fill(Math.min(g - 1, 0), SQUARE, CONCI).fill(g - 1, SPUR, ROCCIA).set(SQUARE, LISCIA);
			if (corner) {
				c.fill(1, SQUARE - 1, PIETRA);
			}
			if (across == 0) {
				c.fill(BALCONY + 1, BALCONY + 3, AIR).set(BALCONY + 4, LISCIA).set(BALCONY + 1, bars(alongZ)); // the arched window under the dome
				c.set(T + 2, VETRO).set(2, VETRO);
			} else if (Math.abs(across) == 1) {
				c.fill(BALCONY + 1, BALCONY + 3, PIETRA);
			}
			if (z == -1846 && x == 6906) {
				c.clear(BALCONY + 1, BALCONY + 2); // out onto the balcony
			}
			if (z == -1846 && x == 6908 || x == 6905 && z == -1848) {
				c.clear(T + 1, T + 2).clear(1, z == -1846 ? 2 : 0); // out onto the terrace, and into the rooms below
			}
		} else {
			c.fill(Math.min(g, 0), -1, ROCCIA).set(0, "minecraft:polished_diorite").clear(1, SQUARE - 1);
			c.set(T, SOLAIO).set(BALCONY, "minecraft:smooth_quartz").set(SQUARE, BIANCO);
			if (x == 6909 && z == -1850) {
				c.set(T - 1, LANTERNA).set(BALCONY - 1, LANTERNA).set(SQUARE - 1, LANTERNA);
			}
			if (x == 6912 && z == -1853) {
				c.fill(1, BALCONY, "minecraft:ladder[facing=south]");
			}
		}
		// the low dome, pink, inside its parapet
		double r = Math.hypot(x - 6909, z + 1850);
		if (r <= 4.4) {
			int h = (int) Math.round(2.75 * Math.sqrt(Math.max(0, 1 - r * r / 21)));
			c.fill(SQUARE + 1, SQUARE + Math.max(1, h), ROSA);
		} else if (q == 0) {
			c.set(SQUARE + 1, cap());
		}
	}

	private void roundTower(int dx, int dz, int g, Column c) {
		boolean wall = Math.hypot(dx, dz) > 1.5, middle = dx == 0 && dz == 0;
		if (wall) {
			c.fill(Math.min(g - 1, 0), ROUND, PIETRA).set(ROUND - 2, "trapani_mafia:maiolica_scacchi").set(ROUND - 1, LISCIA);
			if (dx == 0 || dz == 0) {
				c.fill(BALCONY + 1, BALCONY + 2, dz < 0 || dx < 0 ? AIR : VETRO).set(BALCONY + 3, LISCIA); // tall arched windows, the door of the balcony
				if (dz > 0) {
					c.fill(T - 1, T + 1, VETRO);
				}
			}
			if (dz == -2 && dx == 0) {
				c.clear(1, 2); // in from the rooms
			}
			merlon(c, ROUND, even(dx, dz), PIETRA);
		} else {
			c.fill(Math.min(g, 0), -1, ROCCIA).set(0, "minecraft:polished_diorite").clear(1, ROUND - 1).set(T, SOLAIO).set(BALCONY, SOLAIO).set(ROUND, LASTRE);
			if (middle) {
				c.set(ROUND - 1, LANTERNA).set(T - 1, LANTERNA);
			}
			if (dx == 1 && dz == 0) {
				c.fill(1, ROUND, "minecraft:ladder[facing=west]");
			}
		}
	}

	private boolean near(int x, int z, int d) {
		for (int dz = -d; dz <= d; dz++) {
			int dx = d - Math.abs(dz);
			if (covers(x - dx, z + dz) || covers(x + dx, z + dz)) {
				return true;
			}
		}
		return false;
	}

	/** Beside the house: the spur of rock it stands on, the ivy on the round tower, the cornice of the square one. */
	private void outside(int x, int z, Column c) {
		int g = ground(x, z);
		for (int d = 1; d <= 3; d++) {
			if (near(x, z, d)) {
				// the rock comes down in steps from the foot of the walls
				c.fill(g, SPUR - 3 * d + 2 - hash(x / 2, z / 2, 8) % 3, ROCCIA);
				break;
			}
		}
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			if (round(x + d[0], z + d[1]) <= 2.6 && (d[0] > 0 || d[1] < 0)) {
				int top = 3 + hash(x, z, 4) % 6;
				c.fill(Math.max(g, 0) + 1, top, "minecraft:vine[" + Frame.facing(d[0], d[1]) + "=true]");
			}
			if (square(x + d[0], z + d[1]) == 0) {
				c.set(SQUARE, mould(Frame.facing(d[0], d[1])));
			}
		}
	}
}
