package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * San Giovanni Battista of Erice, at the edge of the mountain over the gulf of Bonagia: a box of bare rubble with a flat
 * top and a single window to the south, the pale dome that one sees from everywhere on its drum over the crossing, the
 * slender bell tower at the corner with an arch to each side, roofs of tiles over the arms. The thirteenth-century pointed
 * portal opens in the long western wall.
 */
final class SanGiovanniErice extends Church {
	static final long OSM = 232224982L;
	private static final int WALLS = 12, ARMS = 9, DX = 6825, DZ = -2057, TX = 6817, TZ = -2031, DOOR = -2043;

	SanGiovanniErice(List<Building> buildings, int index) {
		super(buildings, index);
		f = frame(6818, -2051.3, 6817.8, -2033.9, 14); // the western wall of the nave, from the street
		front = new Front(this, f);
		mid = f.width() / 2;
	}

	@Override
	public int[] entrance() {
		int x = 6814;
		while (!inside(x, DOOR) && x < 6822) {
			x++;
		}
		return new int[] {x, DOOR};
	}

	@Override
	public Plaque plaque() {
		return new Plaque(entrance()[0] - 1, 3, DOOR + 3, "west");
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || Math.max(Math.abs(x - TX), Math.abs(z - TZ)) <= 2;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (Math.max(Math.abs(x - TX), Math.abs(z - TZ)) <= 3 && tower(x - TX, z - TZ, c)) {
			return;
		}
		if (!inside(x, z)) {
			return;
		}
		boolean nave = z > -2051, arms = !nave && z > -2063, outer = distance(x, z) < 1.6, edge = edge(x, z);
		int top = nave ? WALLS : arms ? ARMS : ARMS - 2;
		c.own().set(0, Math.floorMod(x + z, 2) == 0 ? "minecraft:polished_diorite" : "minecraft:polished_andesite");
		if (outer) {
			c.fill(-2, top, ERICE);
			if (edge && corner(x, z)) {
				c.fill(1, top, CONCI);
			}
			c.set(top + 1, nave ? CONCI : null);
			if (nave && Math.abs(x - DX) <= 0 && z > -2033 || !nave && Math.floorMod(z, 5) == 1) {
				c.fill(6, 7, edge ? VETRO : AIR).set(8, CONCI);
			}
			int d = Math.abs(z - DOOR);
			if (nave && x < DX - 4 && d <= 2) {
				// the pointed portal in its splayed frame
				for (int y = 1; y <= 6; y++) {
					boolean open = d == 0 && y <= 4 || d == 1 && y <= 3;
					c.set(y, open ? AIR : PIETRA);
				}
				if (edge && d <= 1) {
					leaf(c, 1, "west", z < DOOR ? -1 : 1);
					c.set(3, LEGNO).set(4, d == 0 ? LEGNO : PIETRA);
				}
			}
		} else {
			c.clear(1, top - 1).set(top, nave ? LASTRE : SOLAIO);
			if (nave) {
				c.set(top - 1, BIANCO);
				if (x == DX && Math.floorMod(z, 6) == 2) {
					c.fill(8, top - 2, "minecraft:iron_chain[axis=y]").set(7, LANTERNA);
				}
				if (bench(x, z)) {
					c.set(1, pew("north", x, z, SanGiovanniErice::bench)); // towards the altar
				}
			}
			if (nave && z < -2049 && Math.abs(x - DX) > 4) {
				c.fill(1, top - 1, BIANCO); // the piers of the arch under the dome
			}
		}
		if (!nave) {
			// tiles that slope down from the crossing
			int in = (int) Math.floor(distance(x, z));
			tiled(c, top + 1, 1 + Math.min(5, in), Math.abs(x - DX) > Math.abs(z - DZ), COPPI_VECCHI, ERICE);
			if (z < -2064 && Math.abs(x - DX) <= 1 && z > -2067) {
				c.set(1, "minecraft:smooth_quartz").set(2, AIR); // bare
			}
		}
		int dx = x - DX, dz = z - DZ;
		double r = Math.hypot(dx, dz);
		if (r <= 6.3) {
			if (r > 5.2) {
				c.fill(ARMS, WALLS + 1, dx == 0 || dz == 0 ? CREMA : ERICE).set(WALLS + 2, slab(CONCI, false));
				if (Math.abs(dx) == Math.abs(dz)) {
					c.fill(WALLS + 2, WALLS + 3, CREMA); // the little buttresses of the dome
				}
				if (dx == 0 || dz == 0) {
					c.set(WALLS, VETRO);
				}
			} else {
				c.clear(1, WALLS + 1);
				if (Math.max(Math.abs(dx), Math.abs(dz)) == 0) {
					c.set(0, "minecraft:polished_granite");
				}
				dome(dx, dz, new Dome(4.7, WALLS + 2, 5, BIANCO, false, 0), c);
				if (dx == 0 && dz == 0) {
					c.fill(WALLS + 8, WALLS + 8, BIANCO).set(WALLS + 9, "minecraft:sandstone_wall").set(WALLS + 10, "minecraft:lightning_rod[facing=up]");
				}
			}
		}
	}

	private boolean corner(int x, int z) {
		return !inside(x - 1, z) != !inside(x + 1, z) && !inside(x, z - 1) != !inside(x, z + 1);
	}

	private boolean tower(int dx, int dz, Column c) {
		int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz));
		if (a <= 2) {
			c.own().set(0, CONCI).fill(1, WALLS - 2, a < 2 ? AIR : b == 2 ? CONCI : CREMA).set(6, a == 2 ? LISCIA : SOLAIO);
			if (dx == 1 && dz == -1) {
				c.fill(1, WALLS - 3, "minecraft:ladder[facing=west]");
			}
			if (dx == -2 && dz == 0) {
				c.set(1, door("dark_oak", "west", true, false)).set(2, door("dark_oak", "west", false, false));
			}
		}
		if (!belfry(dx, dz, 2, WALLS - 1, WALLS + 5, CREMA, "west", c)) {
			return false;
		}
		if (a <= 2) {
			c.set(WALLS + 6, a == 2 ? slab(CONCI, false) : LASTRE);
		}
		return a <= 2;
	}

	/** Whether the column is in one of the rows of benches of the nave. */
	private static boolean bench(int x, int z) {
		return Math.abs(x - DX) > 1 && Math.abs(x - DX) < 5 && Math.floorMod(z, 3) == 0 && z < -2034 && z > -2049;
	}
}
