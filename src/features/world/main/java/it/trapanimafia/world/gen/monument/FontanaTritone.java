package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;

/**
 * The Fontana del Tritone in the middle of Piazza Vittorio Emanuele (late nineteenth century), on the octagon OSM has,
 * twenty metres across: a low rim of pale stone, the water over a light bottom, and in the middle the rocks with the Triton
 * who blows his shell between two sea horses (a piece made in Blockbench).
 */
final class FontanaTritone extends Monument {
	static final long OSM = 561245814L;

	private final int cx, cz;

	FontanaTritone(Polygon2 shape) {
		super(shape);
		double[] c = shape.centroid();
		cx = (int) Math.floor(c[0] / 10);
		cz = (int) Math.floor(c[1] / 10);
	}

	@Override
	public int[] entrance() {
		return new int[] {cx, (int) Math.floor(shape.maxZ / 10.0) + 3};
	}

	@Override
	public int margin() {
		return 2;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int dx = x - cx, dz = z - cz;
		double r = Math.hypot(dx, dz);
		if (!inside(x, z)) {
			return;
		}
		c.own().set(-2, "minecraft:smooth_sandstone").set(-1, "minecraft:smooth_sandstone");
		if (distance(x, z) < 1.1) {
			c.set(0, LISCIA).set(1, cap()); // the rim, where people sit
			return;
		}
		c.set(0, "minecraft:water");
		if (dx == 0 && dz == 0) {
			c.set(0, "minecraft:dripstone_block");
			for (int part = 0; part < 4; part++) {
				c.set(1 + part, "trapani_mafia:fontana_tritone[facing=south,part=" + part + "]");
			}
		} else if (r < 3.3) {
			// the rocks go on under the sculpture and come out of the water round it
			boolean high = r < 2.3 || hash(x, z, 3) % 3 == 0;
			c.set(0, "minecraft:dripstone_block").set(1, high && r >= 1.5 ? hash(x, z, 4) % 2 == 0 ? "minecraft:dripstone_block" : TUFO : null);
		}
	}
}
