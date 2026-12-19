package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.FalceNuova;

/**
 * The confiscated concrete works «Falce Nuova» (phase 10 [5]), an invention of the game, in an unnamed industrial lot on the Strada Mazara-Erice: a yard of
 * grey dust behind a fence, three silos of cement on their legs, the mixing tower with the chute over the lane of the trucks, the belt that climbs to it from the
 * bins of gravel, sand, crushed stone and rubble, the office in a white box with its plaque. Whether it works or stands still, whether it is still the firm under
 * the judicial administrator or the cooperative of its former workers, is told by the plaque and by who is in the yard ({@code civic/Impresa}), not by the
 * blocks.
 */
final class Calcestruzzi extends Monument {
	private static final int X0 = FalceNuova.X0, Z0 = FalceNuova.Z0, W = FalceNuova.W, D = FalceNuova.D;
	private static final String WHITE = "minecraft:white_concrete", GREY = "minecraft:light_gray_concrete", DARK = "minecraft:gray_concrete",
			BAND = "minecraft:light_blue_concrete", CURB = "minecraft:polished_andesite", WALL = "minecraft:smooth_stone";
	/** The silos, by the u of their middle; all on the same v. */
	private static final int[] SILOS = {22, 28, 34};
	private static final int SILO_V = 6;
	/** The mixing tower, from (U0, V0) to (U1, V1). */
	private static final int TU0 = 12, TU1 = 18, TV0 = 3, TV1 = 9;
	/** The bins, between walls at these u, from BIN_V to the back wall. */
	private static final int[] BIN_WALLS = {3, 10, 17, 24, 31};
	private static final int BIN_V = 21;
	private static final String[] HEAPS = {"minecraft:gravel", "minecraft:sand", "minecraft:andesite", "minecraft:cobblestone"};

	Calcestruzzi() {
		super(new Polygon2(new int[][] {{X0 * 10, (X0 + W) * 10, (X0 + W) * 10, X0 * 10}}, new int[][] {{Z0 * 10, Z0 * 10, (Z0 + D) * 10, (Z0 + D) * 10}}));
	}

	@Override
	public String name() {
		return "calcestruzzi_falce_nuova";
	}

	@Override
	public String title() {
		return "Calcestruzzi Falce Nuova";
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int[] entrance() {
		return new int[] {FalceNuova.GATE_X, FalceNuova.GATE_Z};
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	public boolean covers(int x, int z) {
		return x >= X0 && x < X0 + W && z >= Z0 && z < Z0 + D;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int u = x - X0, v = z - Z0;
		if (u < 0 || u >= W || v < 0 || v >= D) {
			return;
		}
		int g = ground(x, z);
		c.own();
		// the yard is level: cut into the slope, filled where it falls
		c.clear(1, Math.max(g, 0) + 4);
		c.fill(Math.min(g, 0) - 2, -1, "minecraft:stone");
		long h = CityHash.mix(x * 73_856_093L ^ z * 19_349_663L);
		int roll = (int) Math.floorMod(h, 100L);
		c.set(0, roll < 68 ? "minecraft:light_gray_concrete_powder" : roll < 88 ? "minecraft:gravel" : "minecraft:andesite");
		fence(u, v, c);
		office(u, v, c);
		for (int s : SILOS) {
			silo(u - s, v - SILO_V, s == SILOS[SILOS.length - 1], c);
		}
		if ((u == 19 || u == 25 || u == 31) && v == SILO_V) {
			c.set(20, "minecraft:iron_chain[axis=x]"); // the pipes of the cement, from silo to silo and into the tower
		}
		tower(u, v, c);
		belt(u, v, c);
		bins(u, v, h, c);
	}

	private static void fence(int u, int v, Column c) {
		boolean rim = u == 0 || u == W - 1 || v == 0 || v == D - 1;
		if (!rim) {
			return;
		}
		if (u == 0 && v > FalceNuova.GATE_V0 && v < FalceNuova.GATE_V1) {
			return; // the gate, open in the day
		}
		if (u == 0 && (v == FalceNuova.GATE_V0 || v == FalceNuova.GATE_V1)) {
			c.fill(1, 3, DARK).set(4, "minecraft:lantern[hanging=false]");
			return;
		}
		boolean corner = (u == 0 || u == W - 1) && (v == 0 || v == D - 1);
		c.set(1, CURB);
		if (corner) {
			c.fill(2, 3, CURB);
		} else {
			boolean alongZ = u == 0 || u == W - 1;
			c.fill(2, 3, bars(alongZ));
		}
	}

	/** The office: a white box with a flat roof, the door and two windows to the yard, the plaque beside the door. */
	private static void office(int u, int v, Column c) {
		int u0 = FalceNuova.OFFICE_U0, u1 = FalceNuova.OFFICE_U1, v0 = FalceNuova.OFFICE_V0, v1 = FalceNuova.OFFICE_V1;
		if (u < u0 || u > u1 || v < v0 || v > v1) {
			return;
		}
		c.set(0, "minecraft:smooth_stone").set(4, "minecraft:smooth_stone_slab[type=bottom]");
		boolean wall = u == u0 || u == u1 || v == v0 || v == v1;
		if (!wall) {
			return;
		}
		c.fill(1, 3, WHITE);
		if (v == v1 && u == FalceNuova.DOOR_U) {
			c.set(1, door("spruce", "south", true, false)).set(2, door("spruce", "south", false, false)).set(3, WHITE);
		} else if (v == v1 && (u == u1 - 2 || u == u1 - 1)) {
			c.set(2, "minecraft:glass_pane[east=true,west=true]");
		} else if (u == u1 && v > v0 && v < v1) {
			c.set(2, "minecraft:glass_pane[north=true,south=true]");
		}
	}

	/** A silo of cement: four legs, the cone with the outlet, the white body with the blue band, the roof with its railing; a ladder on the last one. */
	private static void silo(int du, int dv, boolean ladder, Column c) {
		int d2 = du * du + dv * dv;
		if (Math.abs(du) == 2 && Math.abs(dv) == 2) {
			c.fill(1, 5, DARK);
		}
		if (d2 == 0) {
			c.set(4, "minecraft:hopper[facing=down]");
		}
		if (d2 <= 1) {
			c.set(5, GREY);
		}
		if (d2 <= 2) {
			c.set(6, GREY);
		}
		if (d2 <= 5) {
			c.set(7, GREY).fill(8, 20, WHITE).set(17, BAND).set(21, GREY);
			if (d2 > 2) {
				c.set(22, "minecraft:iron_bars");
			}
		}
		if (ladder && du == 3 && dv == 0) {
			c.fill(8, 22, "minecraft:ladder[facing=east]");
		}
	}

	/** The mixing tower: four posts, the platform with the chute over the lane, the housing of the mixer with its windows, the cabin on top. */
	private static void tower(int u, int v, Column c) {
		if (u == TU0 - 1 && v == TV0) {
			c.fill(1, 16, "minecraft:ladder[facing=west]");
		}
		if (u < TU0 || u > TU1 || v < TV0 || v > TV1) {
			return;
		}
		boolean post = (u == TU0 || u == TU1) && (v == TV0 || v == TV1);
		boolean rim = u == TU0 || u == TU1 || v == TV0 || v == TV1;
		int mu = (TU0 + TU1) / 2, mv = (TV0 + TV1) / 2;
		if (post) {
			c.fill(1, 16, DARK);
		}
		c.set(6, u == mu && v == mv ? "minecraft:hopper[facing=down]" : "minecraft:smooth_stone");
		if (rim && !post) {
			c.fill(7, 11, GREY).set(11, BAND);
			if (v == TV1 && Math.abs(u - mu) <= 1) {
				c.set(9, "minecraft:glass_pane[east=true,west=true]");
			}
			if (u == TU1 && Math.abs(v - mv) <= 1) {
				c.set(9, "minecraft:glass_pane[north=true,south=true]");
			}
		}
		c.set(12, DARK);
		boolean cabin = Math.abs(u - mu) <= 1 && Math.abs(v - mv) <= 1;
		if (cabin) {
			boolean edge = Math.abs(u - mu) == 1 || Math.abs(v - mv) == 1;
			if (edge) {
				c.fill(13, 15, GREY);
				if (v == mv + 1 && u == mu) {
					c.set(14, "minecraft:glass_pane[east=true,west=true]");
				}
			}
			c.set(16, "minecraft:smooth_stone_slab[type=bottom]");
		}
	}

	/** The belt that carries the aggregates from the bins up into the tower, on thin posts. */
	private static void belt(int u, int v, Column c) {
		if (u != FalceNuova.BELT_U || v <= TV1 || v > BIN_V) {
			return;
		}
		double y = 3 + (BIN_V - v) * 8.0 / (BIN_V - TV1 - 1);
		int floor = (int) Math.floor(y);
		boolean upper = y - floor >= 0.5;
		c.set(floor, upper ? "minecraft:blackstone_slab[type=top]" : "minecraft:blackstone_slab[type=bottom]");
		if (v % 3 == 0) {
			c.fill(1, floor - 1, "minecraft:iron_bars");
		}
	}

	/** The bins: low walls, and in each the heap of its material, highest against the back wall. */
	private static void bins(int u, int v, long h, Column c) {
		if (v < BIN_V || v >= D - 1 || u < BIN_WALLS[0] || u > BIN_WALLS[BIN_WALLS.length - 1]) {
			return;
		}
		for (int w : BIN_WALLS) {
			if (u == w) {
				c.fill(1, 3, WALL);
				return;
			}
		}
		if (v == D - 2) {
			c.fill(1, 3, WALL);
			return;
		}
		int bay = 0;
		while (bay < BIN_WALLS.length - 2 && u > BIN_WALLS[bay + 1]) {
			bay++;
		}
		double mid = (BIN_WALLS[bay] + BIN_WALLS[bay + 1]) / 2.0;
		double high = 3.6 - Math.abs(u - mid) * 0.6 - (D - 3 - v) * 0.45;
		int top = (int) Math.floor(high);
		String heap = HEAPS[bay];
		if (bay == 3 && Math.floorMod(h >>> 9, 3L) == 0) {
			heap = "minecraft:bricks"; // the rubble of the demolitions, with its broken bricks
		}
		if (top >= 1) {
			c.fill(1, top, heap);
		}
	}
}
