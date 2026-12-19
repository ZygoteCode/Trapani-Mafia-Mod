package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;

/**
 * The little lake of the Villa Margherita, on its outline in OSM: a rim of rocks, two blocks of water, water lilies, and
 * the five Doric columns of the old Teatro Garibaldi (once Ferdinando), pulled down after the war, where the map has them.
 */
final class Laghetto extends Monument {
	static final long OSM = 561244507L;
	/** The first of the columns and the step from one to the next, across the narrow end of the lake. */
	private static final int FIRST_X = 254, FIRST_Z = 118, STEP = 2, COLUMNS = 5;

	Laghetto(Polygon2 shape) {
		super(shape);
	}

	@Override
	public int[] entrance() {
		return new int[] {Math.floorDiv(shape.minX, 10) - 2, Math.floorDiv(shape.minZ + shape.maxZ, 20)};
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!inside(x, z)) {
			return;
		}
		int k = Math.floorDiv(x - FIRST_X, STEP);
		boolean column = k >= 0 && k < COLUMNS && x == FIRST_X + k * STEP && z == FIRST_Z - k * STEP;
		c.own().set(-3, "minecraft:gravel").set(-2, "minecraft:gravel").set(-1, "minecraft:water").set(0, "minecraft:water");
		if (column) {
			c.fill(-2, 0, PIETRA).set(1, LISCIA).fill(2, 5, COLONNA).set(6, LISCIA);
		} else if (distance(x, z) < 1.1) {
			int h = hash(x, z, 9);
			c.fill(-2, 0, h % 3 == 0 ? "minecraft:mossy_cobblestone" : h % 3 == 1 ? "minecraft:dripstone_block" : "minecraft:stone");
			c.set(1, h % 5 == 0 ? "minecraft:stone_slab[type=bottom]" : null);
		} else if (hash(x, z, 10) % 11 == 0) {
			c.set(1, "minecraft:lily_pad");
		} else if (distance(x, z) < 2.4 && hash(x, z, 11) % 4 == 0) {
			c.set(-1, "minecraft:gravel");
		}
	}
}
