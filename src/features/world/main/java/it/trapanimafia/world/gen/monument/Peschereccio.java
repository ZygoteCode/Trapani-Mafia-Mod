package it.trapanimafia.world.gen.monument;

/**
 * A trawler of the fishing harbour (TF-21): eighteen metres of painted wood, red under the water, the wheelhouse amidships,
 * the gallows for the nets over the stern, the mast with its stays; nets, crates and traps about the deck, old tyres along
 * her sides.
 */
final class Peschereccio extends Nave {
	private static final int LENGTH = 18, MAST = 6;
	private static final String[] HULLS = {"trapani_mafia:legno_azzurro", "trapani_mafia:legno_bianco", "trapani_mafia:legno_verde", "trapani_mafia:legno_bianco"};
	private static final String[] TRIMS = {"trapani_mafia:legno_bianco", "trapani_mafia:legno_azzurro", "trapani_mafia:legno_bianco", "trapani_mafia:legno_rosso"};

	private final String hull, trim;
	private final int number;

	Peschereccio(int x, int z, String bow, int raise, int number, String title) {
		super(x, z, bow, LENGTH, 3, raise, title);
		this.number = number;
		hull = HULLS[number % HULLS.length];
		trim = TRIMS[number % TRIMS.length];
	}

	@Override
	public String name() {
		return "peschereccio" + number;
	}

	@Override
	public boolean minor() {
		return number != 0;
	}

	@Override
	protected int[] name(boolean painted) {
		return new int[] {13, -3, 2};
	}

	@Override
	protected void draw(int u, int v, Column c) {
		int a = Math.abs(v), beam = u == LENGTH - 1 ? 0 : u >= LENGTH - 3 ? 1 : 2;
		if (a > beam) {
			if (a == beam + 1 && (u == 4 || u == 10)) {
				c.set(1, "trapani_mafia:parabordo[facing=" + outboard(v) + "]");
			}
			return;
		}
		boolean edge = a == beam || u == 0;
		c.own();
		if (a < beam || beam == 0) {
			c.set(-1, "trapani_mafia:legno_rosso");
		}
		c.set(0, "trapani_mafia:legno_rosso").set(1, edge ? hull : PONTE);
		if (edge) {
			c.set(2, u >= 12 ? hull : slab(trim, false)); // the bulwark, whole at the bow
		}
		if (u >= 14) {
			c.set(2, edge ? hull : PONTE);
			if (edge) {
				c.set(3, u == LENGTH - 1 ? trim : slab(trim, false));
			} else if (u == 15) {
				c.set(3, "trapani_mafia:cima_avvolta[facing=" + astern + "]");
			}
			return;
		}
		if (u >= 8 && u <= 11 && a <= 1) {
			house(u, v, a, c);
		} else if (u >= 7 && u <= 12 && a == 2) {
			c.set(5, slab(trim, false)); // the roof of the wheelhouse reaches over the side decks
		} else if (u == 7 || u == 12) {
			c.set(5, slab(trim, false));
		}
		gear(u, v, a, c);
	}

	private void house(int u, int v, int a, Column c) {
		boolean wall = a == 1 || u == 8 || u == 11;
		if (wall) {
			c.set(2, trim).set(3, u == 11 || a == 1 && (u == 9 || u == 10) ? VETRO : trim).set(4, trim);
			if (u == 8 && v == 0) {
				c.clear(2, 3);
			}
		} else {
			c.clear(2, 4);
			if (u == 10) {
				c.set(2, "minecraft:lectern[facing=" + astern + "]");
			}
		}
		c.set(5, slab(trim, false));
		if (v == 0 && u == 9) {
			c.set(5, trim).set(6, "trapani_mafia:lampara[facing=" + ahead + "]");
		} else if (v == 0 && u == 10) {
			c.set(5, trim).set(6, "minecraft:lightning_rod[facing=up]").set(7, "minecraft:lightning_rod[facing=up]");
		}
	}

	private void gear(int u, int v, int a, Column c) {
		String along = Frame.step(ahead)[0] != 0 ? "x" : "z", across = along.equals("x") ? "z" : "x";
		if (u == MAST && v == 0) {
			c.fill(2, 9, "minecraft:spruce_fence");
		} else if (v == 0 && u > 1 && u < MAST) {
			c.set(6, "minecraft:iron_chain[axis=" + along + "]"); // the stay from the gallows to the mast
		}
		if (u == 1) {
			// the gallows: two posts and their beam
			if (a == 2) {
				c.fill(2, 5, ACCIAIO);
			}
			c.set(6, a == 2 ? ACCIAIO : slab(ACCIAIO, false));
			if (a == 1) {
				c.set(5, "minecraft:iron_chain[axis=y]").set(4, "minecraft:iron_chain[axis=y]");
			}
		}
		if (u == 3 && a <= 1) {
			c.set(2, "trapani_mafia:rete_pesca[facing=" + (v == 0 ? ahead : outboard(v)) + "]");
		} else if (u == 4 && v == (number % 2 == 0 ? 1 : -1)) {
			c.set(2, "trapani_mafia:nassa[facing=" + astern + "]");
		} else if (u == 5 && v == (number % 2 == 0 ? -1 : 1)) {
			c.set(2, "trapani_mafia:cassetta_pesce[facing=" + outboard(v) + "]");
		} else if (u == 13 && v == 1) {
			c.set(2, "trapani_mafia:cassetta_pesce[facing=" + ahead + "]");
		}
		if (u == 0 && v == 0) {
			c.set(2, slab(trim, false));
		}
	}
}
