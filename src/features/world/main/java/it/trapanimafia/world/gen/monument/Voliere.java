package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.ArrayList;
import java.util.List;

/**
 * The aviaries of the Villa Margherita (OSM has them as "Zoo"), on their comb-shaped outline: the keeper's rooms along the
 * northern side under a low roof of tiles, and to the south the three cages, walls and roof of netting painted green on a
 * plinth of stone, with perches, bushes and bowls of water. The parrots come with the chunk (VillaBirds).
 */
public final class Voliere extends Monument {
	static final long OSM = 424273370L;
	private static final String RETE = "minecraft:waxed_oxidized_copper_grate";

	private final int rooms;
	private final int[] door;

	Voliere(List<Building> buildings, int index) {
		super(buildings, index);
		rooms = Math.floorDiv(shape.minZ, 10) + 6;
		// the keeper's door, on the northern side
		int x = Math.floorDiv(shape.minX + shape.maxX, 20) + 3, z = minZ();
		while (z < rooms && !inside(x, z)) {
			z++;
		}
		door = new int[] {x, z};
	}

	@Override
	public int[] entrance() {
		return door.clone();
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	public Plaque plaque() {
		return null;
	}

	/** Where a bird of cage {@code k} is let out: the columns of the three cages farthest from their nets. */
	public List<int[]> perches() {
		List<int[]> out = new ArrayList<>();
		for (int z = rooms + 2; z <= maxZ(); z++) {
			for (int x = minX(); x <= maxX(); x++) {
				if (inside(x, z) && distance(x, z) > 1.4 && Math.floorMod(x, 3) == 0 && Math.floorMod(z, 4) == 2) {
					out.add(new int[] {x, z});
				}
			}
		}
		return out;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!inside(x, z)) {
			return;
		}
		boolean edge = edge(x, z);
		c.own();
		if (z <= rooms) {
			boolean wall = edge || z == rooms;
			c.set(0, wall ? PIETRA : "minecraft:smooth_stone").fill(1, 3, wall ? CREMA : AIR).set(4, COPPI + "[axis=x]");
			if (x == door[0] && z == door[1]) {
				leaf(c, 1, "north", 0);
			} else if (edge && Math.floorMod(x + z, 4) == 0) {
				c.set(2, VETRO);
			} else if (!wall && Math.floorMod(x, 5) == 2 && z == rooms - 2) {
				c.set(3, LANTERNA);
			}
			return;
		}
		c.set(0, edge ? PIETRA : "minecraft:grass_block");
		if (edge) {
			boolean post = Math.floorMod(x + z, 4) == 0;
			c.set(1, PIETRA).fill(2, 4, post ? "minecraft:stripped_dark_oak_log[axis=y]" : RETE).set(5, RETE);
			return;
		}
		c.set(5, RETE);
		int h = hash(x, z, 21);
		if (Math.floorMod(z, 5) == 1 && h % 4 != 0) {
			c.set(3, "minecraft:stripped_oak_log[axis=x]"); // the perches
		} else if (h % 9 == 0) {
			c.set(1, "minecraft:azalea");
		} else if (h % 23 == 0) {
			c.set(1, "minecraft:water_cauldron[level=3]");
		} else if (h % 7 == 0) {
			c.set(1, "minecraft:short_grass");
		}
	}
}
