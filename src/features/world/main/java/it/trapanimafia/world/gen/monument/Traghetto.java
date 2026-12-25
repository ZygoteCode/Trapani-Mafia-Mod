package it.trapanimafia.world.gen.monument;

/**
 * The ferry of the islands (TF-21): ninety-seven metres, dark blue up to the main deck and white above, a hold for the
 * lorries as long as she is with its ramp at the stern, two decks for the passengers, the bridge from side to side, the red
 * funnel, the orange lifeboats. One goes aboard by the door in her side, level with the quay, and up her stairs to the top.
 */
final class Traghetto extends Nave {
	private static final int LENGTH = 97, HALF = 8, MAIN = 7, UPPER = 11, BOAT = 15;
	/** The door in her side, from the stern. */
	private static final int DOOR = 8;

	Traghetto(int x, int z, String bow, String title) {
		super(x, z, bow, LENGTH, HALF + 6, 0, title);
	}

	@Override
	public String name() {
		return "traghetto";
	}

	@Override
	protected int[] name(boolean painted) {
		return new int[] {76, -HALF - 1, 5};
	}

	/** Half her width at height {@code y}: fine under the water, full at the deck. */
	private static double beam(int u, int y) {
		if (u < 0 || u >= LENGTH) {
			return -1;
		}
		double from = 60 + 2.2 * Math.max(0, Math.min(8, y + 1)), t = Math.max(0, (u - from) / (LENGTH - 0.5 - from));
		return (u == 0 ? HALF - 1 : HALF) * Math.sqrt(Math.max(0, 1 - t * t)) + 0.2;
	}

	private static boolean hull(int u, int a, int y) {
		return a <= beam(u, y);
	}

	private static boolean shell(int u, int a, int y) {
		return hull(u, a, y) && !(hull(u, a + 1, y) && hull(u - 1, a, y) && hull(u + 1, a, y));
	}

	@Override
	protected void draw(int u, int v, Column c) {
		int a = Math.abs(v);
		if (a > HALF) {
			outside(u, v, a, c);
			return;
		}
		if (!hull(u, a, MAIN)) {
			return;
		}
		c.own();
		for (int y = -2; y <= MAIN; y++) {
			if (!hull(u, a, y)) {
				continue;
			}
			boolean shell = shell(u, a, y);
			c.set(y, y <= 0 ? RUGGINE : shell ? y == MAIN ? ACCIAIO : BLU : y == 1 ? "minecraft:gray_concrete" : y == MAIN ? "minecraft:light_gray_concrete" : AIR);
		}
		boolean side = shell(u, a, MAIN);
		hold(u, v, a, c);
		if (u >= 80) {
			// the bow: a whole bulwark, the windlass, the fore mast
			if (side) {
				c.set(MAIN + 1, ACCIAIO);
			} else if (v == 0 && u == 86) {
				c.fill(MAIN + 1, MAIN + 7, ACCIAIO).set(MAIN + 8, "minecraft:lightning_rod[facing=up]");
			} else if (a == 1 && u == 90) {
				c.set(MAIN + 1, "trapani_mafia:bitta[facing=" + ahead + "]");
			} else if (v == 0 && u == 89) {
				c.set(MAIN + 1, "trapani_mafia:cima_avvolta[facing=" + astern + "]");
			}
			return;
		}
		if (side) {
			c.set(MAIN + 1, u == 0 ? sternRail() : rail());
		}
		storey(u, v, a, MAIN, 10, 78, HALF - 1, c);
		storey(u, v, a, UPPER, 14, 74, HALF - 2, c);
		boats(u, a, c);
		bridge(u, v, a, c);
		funnel(u, a, c);
		climb(u, v, c);
	}

	/** The hold: its ramp shut astern with the striped edge, the lamps along the ceiling, the door in her side. */
	private void hold(int u, int v, int a, Column c) {
		if (u == 0 && a <= 5) {
			c.fill(2, 5, "minecraft:light_gray_concrete").set(6, (v & 1) == 0 ? "minecraft:yellow_concrete" : "minecraft:black_concrete");
		}
		if (a == 3 && u > 2 && u < 74 && u % 6 == 3) {
			c.set(MAIN, "minecraft:sea_lantern");
		}
		if (v == -HALF && (u == DOOR || u == DOOR + 1)) {
			c.clear(2, 4);
		}
		if (a == 3 && u > 24 && u < 60 && u % 12 < 6) {
			// two rows of lorry boxes, lashed
			c.fill(2, 4, hash(u / 12, v, 5) % 2 == 0 ? "minecraft:white_terracotta" : "minecraft:cyan_terracotta");
		} else if (a == 4 && u > 24 && u < 60 && u % 12 < 6) {
			c.fill(2, 4, hash(u / 12, v > 0 ? 3 : -3, 5) % 2 == 0 ? "minecraft:white_terracotta" : "minecraft:cyan_terracotta");
		}
	}

	/** A deck for the passengers between {@code u0} and {@code u1}: the walls with their windows, the seats, the ceiling, which is the floor over it. */
	private void storey(int u, int v, int a, int floor, int u0, int u1, int half, Column c) {
		if (u < u0 || u > u1) {
			return;
		}
		int top = floor + 4;
		if (a > half) {
			c.set(top, ACCIAIO); // the deck over it covers the passage outside
			if (a == half + 1 && shellOf(u, a, half)) {
				c.set(top + 1, rail());
			}
			return;
		}
		boolean wall = a == half || u == u0 || u == u1;
		if (wall) {
			c.fill(floor + 1, floor + 3, ACCIAIO);
			if (a == half ? u % 4 != 0 : a % 3 != 0) {
				c.set(floor + 2, OSCURATO);
			}
			if (a == half && (u == u0 + 8 || u == u1 - 10)) {
				c.clear(floor + 1, floor + 2); // out to the side deck
			}
		} else {
			c.set(floor, floor == MAIN ? "minecraft:blue_terracotta" : c.get(floor)).clear(floor + 1, floor + 3);
			if (u > u0 + 12 && u < u1 - 12 && u % 3 == 0 && a >= 2 && a < half - 1) {
				c.set(floor + 1, "trapani_mafia:poltroncina_nave[facing=" + ahead + ",part=0]").set(floor + 2, "trapani_mafia:poltroncina_nave[facing=" + ahead + ",part=1]");
			} else if (a == half - 1 && (u == u0 + 11 || u == u1 - 13)) {
				c.set(floor + 1, "trapani_mafia:cassa_giubbotti[facing=" + (v > 0 ? port : starboard) + "]");
			} else if (v == 0 && u > u0 + 12 && u < u1 - 12 && u % 12 == 3) {
				c.set(floor + 3, "trapani_mafia:monitor_nave[facing=" + astern + "]");
			} else if (u == u1 - 4 && a <= 3) {
				c.set(floor + 1, "minecraft:smooth_quartz"); // the bar
			}
		}
		c.set(top, !wall && a == 0 && u % 6 == 0 ? "minecraft:sea_lantern" : ACCIAIO);
	}

	private static boolean shellOf(int u, int a, int half) {
		return a == half + 1 && hull(u, a, MAIN);
	}

	private void boats(int u, int a, Column c) {
		int k = (u - 32) % 13;
		if (u < 32 || u > 64 || k > 6 || a < HALF - 1) {
			return;
		}
		boolean end = k == 0 || k == 6;
		c.set(UPPER + 1, "minecraft:orange_concrete").set(UPPER + 2, end ? slab(ACCIAIO, false) : "minecraft:orange_concrete").set(UPPER + 3, end ? AIR : slab(ACCIAIO, false));
	}

	private void bridge(int u, int v, int a, Column c) {
		if (u < 64 || u > 73) {
			return;
		}
		boolean wall = u == 64 || u == 73 || a == HALF;
		if (u == 64 && a > 5) {
			return;
		}
		c.set(BOAT, ACCIAIO).fill(BOAT + 1, BOAT + 3, wall ? ACCIAIO : AIR).set(BOAT + 4, ACCIAIO);
		if (wall && u > 64) {
			c.set(BOAT + 2, OSCURATO);
		}
		if (u == 64 && v == 0) {
			c.clear(BOAT + 1, BOAT + 2);
		}
		if (u == 71 && a <= 2) {
			c.set(BOAT + 1, v == 0 ? "minecraft:lectern[facing=" + astern + "]" : "minecraft:smooth_quartz");
		}
		if (u == 68 && v == 0) {
			c.fill(BOAT + 5, BOAT + 8, ACCIAIO).set(BOAT + 9, "minecraft:lightning_rod[facing=up]");
		} else if (u == 68 && a == 1) {
			c.set(BOAT + 7, "minecraft:iron_bars[" + (Frame.step(ahead)[0] != 0 ? "north=true,south=true" : "east=true,west=true") + "]");
		}
	}

	private void funnel(int u, int a, Column c) {
		if (u >= 22 && u <= 29 && a <= 2 && !(a == 2 && (u == 22 || u == 29))) {
			c.fill(BOAT + 1, BOAT + 3, ACCIAIO).fill(BOAT + 4, BOAT + 7, "minecraft:red_concrete").set(BOAT + 8, "minecraft:black_concrete");
		}
	}

	/** Her stairs: from the hold to the main deck, from there to the upper one, and up to the foot of the bridge. */
	private void climb(int u, int v, Column c) {
		flight(u, v, 13, -5, 1, MAIN, c);
		flight(u, v, 26, 4, MAIN, UPPER, c);
		flight(u, v, 52, -4, UPPER, BOAT, c);
	}

	private void flight(int u, int v, int u0, int lane, int from, int to, Column c) {
		int step = u - u0; // the step it treads on, from 0
		if (v != lane || step < 0 || step >= to - from) {
			return;
		}
		c.set(from + 1 + step, stairs(ACCIAIO, ahead, false));
		for (int y = from + 2 + step; y <= Math.min(to, from + 4 + step); y++) {
			c.set(y, AIR); // room for the head, through the deck over it
		}
		for (int y = from + 1; y <= from + step; y++) {
			c.set(y, ACCIAIO);
		}
		if (step == to - from - 1) {
			c.set(to, stairs(ACCIAIO, ahead, false)).clear(to + 1, to + 2);
		}
	}

	/** Beyond her side: the gangway from her door to the quay. */
	private void outside(int u, int v, int a, Column c) {
		if (v < 0 && (u == DOOR || u == DOOR + 1)) {
			c.set(1, slab(ACCIAIO, true));
		}
	}
}
