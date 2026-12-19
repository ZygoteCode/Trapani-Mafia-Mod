package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Casina delle Palme between Viale Regina Elena and Via Torrearsa, from its photograph: a white pavilion of the twenties, the ground
 * floor with its tall dark doors, a terrace behind a parapet of iron squares, and over a corner of it the belvedere, open on all sides,
 * under a wide flat roof with a band of tiles. Round it the garden with the palms, which have their place in Giardini.
 */
final class Casina extends Monument {
	static final long OSM = 153213335L;
	private static final int FLOOR = 5, EAVES = 10;
	private static final String TILES = "trapani_mafia:maiolica_scacchi";

	private final int x0, z0, x1, z1;

	Casina(List<Building> buildings, int index) {
		super(buildings, index);
		x0 = Math.floorDiv(shape.minX, 10);
		z0 = Math.floorDiv(shape.minZ, 10);
		x1 = Math.floorDiv(shape.maxX, 10) - 1;
		z1 = Math.floorDiv(shape.maxZ, 10) - 1;
	}

	@Override
	public String title() {
		return "Casina delle Palme";
	}

	@Override
	public int[] entrance() {
		return new int[] {x0 + 5, z1};
	}

	/** A rectangle, where the outline of OSM cuts a corner. */
	@Override
	public boolean covers(int x, int z) {
		return x >= x0 && x <= x1 && z >= z0 && z <= z1;
	}

	private boolean belvedere(int x, int z) {
		return x <= x0 + 4 && z <= z0 + 4;
	}

	@Override
	protected void column(int x, int z, Column c) {
		boolean tower = x >= x0 - 1 && x <= x0 + 5 && z >= z0 - 1 && z <= z0 + 5;
		if (tower) {
			boolean over = !(x >= x0 && belvedere(x, z) && z >= z0);
			c.set(EAVES, over ? "minecraft:smooth_quartz_slab[type=top]" : BIANCO);
			if (x == x0 + 2 && z == z0 + 2) {
				c.set(EAVES + 1, "minecraft:lightning_rod[facing=up]");
			}
		}
		if (!covers(x, z)) {
			return;
		}
		c.own().set(0, "trapani_mafia:lastre_grigie").set(FLOOR, BIANCO);
		boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1), edge = x == x0 || x == x1 || z == z0 || z == z1, alongZ = x == x0 || x == x1;
		int at = alongZ ? z - z0 : x - x0;
		if (edge) {
			c.fill(1, FLOOR - 1, BIANCO);
			boolean opening = !corner && at % 3 == 2;
			if (x == x0 + 5 && z == z1) {
				leaf(c, 1, "south", 0).set(3, VETRO);
			} else if (opening) {
				c.fill(1, 3, "minecraft:dark_oak_planks").set(2, VETRO); // tall doors, glazed in the middle
			}
		} else if (x == x0 + 3 && z == z0 + 4) {
			c.set(FLOOR - 1, LANTERNA);
		}
		if (belvedere(x, z)) {
			boolean post = (x == x0 || x == x0 + 4) && (z == z0 || z == z0 + 4), side = x == x0 || x == x0 + 4 || z == z0 || z == z0 + 4;
			if (post) {
				c.fill(FLOOR + 1, EAVES - 1, BIANCO);
			} else if (side) {
				c.set(FLOOR + 1, bars(x == x0 || x == x0 + 4)).set(EAVES - 1, TILES);
			} else if (x == x0 + 2 && z == z0 + 2) {
				c.set(EAVES - 1, LANTERNA);
			}
			if (post) {
				c.set(EAVES - 1, TILES);
			}
		} else if (edge) {
			c.set(FLOOR + 1, corner ? BIANCO : bars(alongZ));
			if (corner) {
				c.set(FLOOR + 2, "minecraft:lantern[hanging=false]");
			}
		}
	}
}
