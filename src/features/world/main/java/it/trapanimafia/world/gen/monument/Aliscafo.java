package it.trapanimafia.world.gen.monument;

/**
 * A hydrofoil for the Egadi (TF-21): thirty-one metres, white over a blue belt, one long cabin with its dark windows, the
 * wheelhouse forward over the roof, the nose that slopes down to the water, and at her sides the wings she rises on. One goes in
 * by the door astern: eight rows of armchairs two and two, the rack for the bags, the life jackets, the screen that says where she is.
 */
final class Aliscafo extends Nave {
	private static final int LENGTH = 31;

	private final int number;

	Aliscafo(int x, int z, String bow, int raise, int number, String title) {
		super(x, z, bow, LENGTH, 5, raise, title);
		this.number = number;
	}

	@Override
	public String name() {
		return "aliscafo" + number;
	}

	@Override
	public boolean minor() {
		return number != 0;
	}

	@Override
	protected int[] name(boolean painted) {
		return new int[] {21, -4, 2};
	}

	private static int beam(int u) {
		return u <= 22 ? 3 : u <= 25 ? 2 : u <= 28 ? 1 : 0;
	}

	@Override
	protected void draw(int u, int v, Column c) {
		int a = Math.abs(v), beam = beam(u);
		if (a > beam) {
			if (a >= 4 && (u >= 20 && u <= 22 || u == 4 || u == 5)) {
				c.set(1, a == 5 ? slab(ACCIAIO, false) : slab(ACCIAIO, true)); // the foils, up out of the water at the berth
			}
			return;
		}
		boolean edge = a == beam || u == 0;
		c.own();
		if (a < beam || beam == 0) {
			c.set(-1, BLU);
		}
		c.set(0, edge ? BLU : ACCIAIO).set(1, edge ? BLU : "minecraft:light_gray_concrete");
		if (u <= 2) {
			// the open deck astern, over the engines
			if (edge) {
				c.set(2, u == 0 ? sternRail() : rail());
			} else if (u == 1 && a <= 1) {
				c.set(2, slab(ACCIAIO, false));
			}
			return;
		}
		if (u >= 23) {
			nose(u, beam, c);
			return;
		}
		boolean end = u == 3 || u == 22;
		if (edge || end) {
			boolean door = u == 3 && v == 0;
			c.set(2, ACCIAIO).set(3, u >= 4 && u <= 21 && a == 3 ? OSCURATO : ACCIAIO);
			if (door) {
				c.clear(2, 3);
			}
		} else {
			c.clear(2, 3);
			if (v == 0) {
				if (u == 20) {
					c.set(3, "trapani_mafia:monitor_nave[facing=" + astern + "]");
				}
			} else if (u >= 6 && u <= 20 && u % 2 == 0) {
				// the seats, two and two beside the aisle, looking ahead
				c.set(2, "trapani_mafia:poltroncina_nave[facing=" + ahead + ",part=0]").set(3, "trapani_mafia:poltroncina_nave[facing=" + ahead + ",part=1]");
			} else if (u == 4 && a == 2) {
				if (v < 0) { // by the door: the bags on one side, the life jackets on the other
					c.set(2, "trapani_mafia:portabagagli_nave[facing=" + ahead + ",part=0]").set(3, "trapani_mafia:portabagagli_nave[facing=" + ahead + ",part=1]");
				} else {
					c.set(2, "trapani_mafia:cassa_giubbotti[facing=" + ahead + "]");
				}
			}
		}
		c.set(4, v == 0 && u % 5 == 2 ? "minecraft:sea_lantern" : ACCIAIO);
		if (u >= 15 && u <= 21 && a <= 2) {
			boolean wall = a == 2 || u == 15 || u == 21;
			c.set(5, wall ? u == 15 ? ACCIAIO : OSCURATO : u == 19 && v == 0 ? "minecraft:lectern[facing=" + astern + "]" : AIR).set(6, slab(ACCIAIO, false));
			if (u == 17 && v == 0) {
				c.set(6, ACCIAIO).set(7, "minecraft:lightning_rod[facing=up]").set(8, "minecraft:lightning_rod[facing=up]");
			}
		} else if (u >= 5 && u <= 13 && a == 1) {
			c.set(5, slab(BLU, false)); // the vents
		}
	}

	private void nose(int u, int beam, Column c) {
		if (u <= 24) {
			c.set(2, ACCIAIO).set(3, u == 23 ? ACCIAIO : stairs(ACCIAIO, astern, false));
			if (u == 23) {
				c.set(4, stairs(ACCIAIO, astern, false));
			}
		} else if (u <= 27) {
			c.set(2, u == 27 ? stairs(ACCIAIO, astern, false) : ACCIAIO);
		} else if (u == 30) {
			c.set(1, stairs(BLU, astern, false));
		}
	}
}
