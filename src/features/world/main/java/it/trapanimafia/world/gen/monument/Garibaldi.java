package it.trapanimafia.world.gen.monument;

/**
 * The monument to Garibaldi in the square that has his name, before the quay (1890), from its photographs: two steps of stone, the
 * pedestal of white marble with its four words, the general in his poncho who looks at the sea, and at his feet the lion of bronze
 * gone green with its paws on a shield. Round it the little garden inside the iron railing, which OSM has.
 */
final class Garibaldi extends Monument {
	static final long OSM = 1213843854L;
	private static final int HALF = 5;

	private final int cx, cz;

	Garibaldi(int x, int z) {
		super(square(x, z, HALF));
		cx = x;
		cz = z;
	}

	@Override
	public String title() {
		return "Monumento a Garibaldi";
	}

	@Override
	public int[] entrance() {
		return new int[] {cx, cz + HALF + 1};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int dx = x - cx, dz = z - cz, a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz));
		if (a > HALF) {
			return;
		}
		c.own().set(-1, PIETRA).set(0, LISCIA);
		if (a >= 4 && b >= 3) {
			// the beds at the corners: yellow daisies, an agave
			c.set(0, "minecraft:grass_block").set(1, a == 5 && b == 5 ? "minecraft:azalea" : (dx * 3 + dz) % 2 == 0 ? "minecraft:dandelion" : "minecraft:short_grass");
		} else if (a >= 4) {
			c.set(0, LASTRE).set(1, a == 4 ? cap() : null);
		} else {
			c.set(1, LISCIA);
			if (a <= 1) {
				c.set(2, LISCIA);
			} else if (a == 2 && dz != 2) {
				c.set(2, cap());
			}
		}
		if (a == 0) {
			for (int part = 0; part < 4; part++) {
				c.set(3 + part, "trapani_mafia:piedistallo_garibaldi[facing=south,part=" + part + "]");
			}
			for (int part = 0; part < 3; part++) {
				c.set(7 + part, "trapani_mafia:statua_garibaldi[facing=south,part=" + part + "]");
			}
		}
		// the lion on the first step, towards the sea: its parts from the right of whoever comes from there, the head the last
		if (dz == 2 && dx >= -1 && dx <= 1) {
			int part = 1 - dx;
			c.set(2, lion(part));
			if (part == 2) {
				c.set(3, lion(3));
			}
		} else if (dz == 3 && dx == -1) {
			c.set(2, lion(4));
		}
	}

	private static String lion(int part) {
		return "trapani_mafia:leone_bronzo[facing=south,part=" + part + "]";
	}
}
