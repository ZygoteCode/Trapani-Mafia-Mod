package it.trapanimafia.world.gen.monument;

/**
 * The monument to Vittorio Emanuele II between the gardens of the square that has his name: the king standing with his hand
 * on the sabre, on a tall pedestal (a piece made in Blockbench), three steps round it and four urns at the corners.
 */
final class StatuaRe extends Monument {
	static final long OSM = 1211824569L;

	private final int cx, cz;

	StatuaRe(int x, int z) {
		super(square(x, z, 4));
		cx = x;
		cz = z;
	}

	@Override
	public int[] entrance() {
		return new int[] {cx, cz + 6};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int a = Math.max(Math.abs(x - cx), Math.abs(z - cz)), b = Math.min(Math.abs(x - cx), Math.abs(z - cz));
		if (a > 4) {
			return;
		}
		c.own().set(-1, PIETRA).set(0, a == 4 ? LASTRE : LISCIA);
		if (a == 3 && b == 3) {
			c.set(1, LISCIA).set(2, urn("south"));
		} else if (a == 3) {
			c.set(1, cap());
		} else if (a <= 2) {
			c.set(1, LISCIA);
			for (int part = 0; a == 0 && part < 4; part++) {
				c.set(2 + part, "trapani_mafia:statua_re[facing=south,part=" + part + "]");
			}
		}
	}
}
