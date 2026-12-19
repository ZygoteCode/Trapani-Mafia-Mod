package it.trapanimafia.world.gen.monument;

/**
 * The fountain in the middle of Piazza Lucatelli, from its photographs (OSM has only the square): two round steps of grey stone, a basin
 * like a cup, and on the rock in it the siren of white marble.
 */
final class FontanaLucatelli extends Monument {
	/** The square it stands in. */
	static final long SQUARE = 711547461L;
	private static final int CX = -397, CZ = 313;

	FontanaLucatelli() {
		super(square(CX, CZ, 4));
	}

	@Override
	public String title() {
		return "Fontana di Piazza Lucatelli";
	}

	@Override
	public int[] entrance() {
		return new int[] {CX + 6, CZ};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return Math.hypot(x - CX, z - CZ) <= 4.4;
	}

	@Override
	protected void column(int x, int z, Column c) {
		double r = Math.hypot(x - CX, z - CZ);
		if (r > 4.4) {
			return;
		}
		c.own().set(-1, PIETRA).set(0, "trapani_mafia:lastre_grigie");
		if (r > 3.4) {
			c.set(1, slab("trapani_mafia:lastre_grigie", false));
			return;
		}
		c.set(1, "trapani_mafia:lastre_grigie");
		if (r > 2.5) {
			return;
		}
		if (r > 1.6) {
			c.set(2, LISCIA); // the rim of the cup
		} else if (r > 0.5) {
			c.set(2, "minecraft:water");
		} else {
			c.set(2, LISCIA).set(3, "trapani_mafia:sirena_lucatelli[facing=east,part=0]").set(4, "trapani_mafia:sirena_lucatelli[facing=east,part=1]");
		}
	}
}
