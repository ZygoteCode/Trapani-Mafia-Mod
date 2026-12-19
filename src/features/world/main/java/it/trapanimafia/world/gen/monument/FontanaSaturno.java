package it.trapanimafia.world.gen.monument;

/**
 * The Fontana di Saturno (the fountain of the Chiaramonte, 1342, with the statue added later), in its little square by
 * Sant'Agostino, with its back to the houses: on a round step, the low basin of pale stone; in it the sculpture made in
 * Blockbench, three shells under a wider one, the dolphins and the figure of Saturn over them.
 */
final class FontanaSaturno extends Monument {
	static final long OSM = 6551367985L;

	private final int cx, cz;

	FontanaSaturno(int x, int z) {
		// OSM has it against the wall of the houses behind: its basin needs three blocks
		super(square(x, z - 2, 3));
		cx = x;
		cz = z - 2;
	}

	@Override
	public int[] entrance() {
		return new int[] {cx, cz - 4};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return Math.hypot(x - cx, z - cz) < 3.3;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int dx = x - cx, dz = z - cz;
		double r = Math.hypot(dx, dz);
		if (r >= 3.3) {
			return;
		}
		c.own().set(-1, PIETRA).set(0, LASTRE);
		if (dx == 0 && dz == 0) {
			c.set(1, PIETRA);
			for (int part = 0; part < 5; part++) {
				c.set(1 + part, "trapani_mafia:fontana_saturno[facing=north,part=" + part + "]");
			}
		} else if (r < 1.5) {
			c.set(1, "minecraft:water");
		} else if (r < 2.5) {
			c.set(1, "minecraft:smooth_sandstone");
		} else {
			c.set(1, cap());
		}
	}
}
