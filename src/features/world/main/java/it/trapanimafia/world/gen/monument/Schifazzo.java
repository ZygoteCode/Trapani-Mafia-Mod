package it.trapanimafia.world.gen.monument;

/**
 * The schifazzo (E-58), the boat that carried the salt and the stone of Favignana: fourteen metres, the mast that leans
 * forward, the long yard across it and the great lateen sail, the shape everybody here draws when asked for a boat.
 */
final class Schifazzo extends Nave {
	private static final int LENGTH = 14, MAST = 8;

	Schifazzo(int x, int z, String bow, String title) {
		super(x, z, bow, LENGTH, 3, 0, title);
	}

	@Override
	public String name() {
		return "schifazzo";
	}

	@Override
	protected int[] name(boolean painted) {
		return new int[] {10, -3, 1};
	}

	@Override
	protected void draw(int u, int v, Column c) {
		int a = Math.abs(v), beam = u == LENGTH - 1 || u == 0 ? 0 : u >= LENGTH - 3 ? 1 : 2;
		if (a > beam) {
			return;
		}
		boolean edge = a == beam;
		c.own();
		if (!edge || beam == 0) {
			c.set(-1, "trapani_mafia:legno_rosso");
		}
		c.set(0, edge ? "trapani_mafia:legno_rosso" : "trapani_mafia:legno_rosso").set(1, edge ? "trapani_mafia:legno_verde" : PONTE);
		if (edge) {
			c.set(2, beam == 0 ? "trapani_mafia:legno_verde" : slab("trapani_mafia:legno_bianco", false));
		} else if (u >= 2 && u <= 5) {
			c.set(2, u == 3 || u == 4 ? "trapani_mafia:sale" : slab("trapani_mafia:sale", false)); // her cargo
		}
		if (v != 0) {
			return;
		}
		if (u == MAST) {
			c.fill(2, 11, "minecraft:stripped_spruce_log[axis=y]");
		}
		// the yard from low at the bow to high over the stern, the sail under it
		int yard = 4 + (LENGTH - 2 - u);
		if (u >= 1 && u <= LENGTH - 2) {
			for (int y = Math.max(4, yard - 8); y < yard; y++) {
				if (u != MAST || y > 11) {
					c.set(y, "minecraft:white_wool");
				}
			}
			c.set(yard, "minecraft:spruce_fence");
		}
	}
}
