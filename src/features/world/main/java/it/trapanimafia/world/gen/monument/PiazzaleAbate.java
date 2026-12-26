package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.Spianate;
import it.trapanimafia.world.city.Polygon2;

/**
 * The forecourt of the Sant'Antonio Abate (phase 27 [OS-13, OS-14]): between its two wings and via Cosenza, on the slope. The map has only grass there; the drive that goes round it, the car park
 * before the door, the steps up from the emergency room, the building site of the extension on the side of via Tripi are the game's: the works are told as works, without a date. Pure.
 */
final class PiazzaleAbate extends Monument {
	private static final int QUOTA = PiantaPronto.QUOTA;
	/** The car park before the door, level: {x0, z0, x1, z1}; its ground block. */
	static final int[] ALTO = {3206, -1078, 3216, -1018};
	static final int ALTO_Y = 94;
	/** The yard of the emergency room, level. */
	static final int[] BASSO = {3169, -1061, 3202, -1027};
	/** The rows of the two arms of the drive, from via Cosenza up. */
	private static final int NORD0 = -1077, NORD1 = -1072, SUD0 = -1024, SUD1 = -1019, STRADA = 3168;
	/** The steps from the emergency room to the car park. */
	private static final int SCALA0 = -1047, SCALA1 = -1043;
	/** The building site: {x0, z0, x1, z1}; the foot of its crane, how high it is, how far its arm reaches. */
	private static final int[] CANTIERE = {3204, -998, 3242, -981};
	private static final int GRU_X = 3226, GRU_Z = -990, GRU_ALTA = 30, BRACCIO = 20, CONTRO = 7;
	private static final String ASFALTO = "trapani_mafia:asfalto", MURO = "trapani_mafia:pietra_da_taglio", CORDOLO = "trapani_mafia:cordolo", SIEPE = "trapani_mafia:siepe", MATTONELLE = "trapani_mafia:autobloccanti",
			CEMENTO = "trapani_mafia:cemento_vista", GIALLO = "minecraft:yellow_concrete";

	private final Mobilia cose = new Mobilia();

	PiazzaleAbate() {
		super(new Polygon2(new int[][] {{3160 * 10, 3244 * 10, 3244 * 10, 3160 * 10}}, new int[][] {{-1079 * 10, -1079 * 10, -978 * 10, -978 * 10}}));
		cose.put("totem_ospedale", 3170, 2, -1026, "west", 1, 2).put("cartello_pronto", 3171, 2, -1018, "west", 2, 2);
		cose.put("cartello_h", 3170, 3, -1070, "west", 1, 2);
		// before the door: somewhere to sit, to throw a paper, to leave a bicycle
		for (int side : new int[] {-1, 1}) {
			int z = -1046 + side * 7;
			cose.put("panchina_villa", 3216, 5, side < 0 ? z : z - 1, "west", 2, 1).put("cestino_rifiuti", 3216, 5, z + side * 2, "west", 1, 1).put("fioriera", 3216, 5, z - side * 2, "west", 1, 1);
		}
		cose.put("rastrelliera", 3216, 5, -1057, "west", 1, 1).put("colonnina_ricarica", 3216, 5, -1062, "west", 1, 2).put("parchimetro", 3216, 5, -1034, "west", 1, 1);
	}

	@Override
	public String name() {
		return "piazzale_sant_antonio_abate";
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int[] entrance() {
		return new int[] {3200, -1040}; // in the yard of the emergency room: its level
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return false; // it is the open ground, only paved
	}

	private static boolean in(int[] r, int x, int z) {
		return x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3];
	}

	/** The ground block of a column over the level of the yard. */
	private static int quota(int x, int z) {
		int yard = Spianate.y(x, z);
		return (yard != Integer.MIN_VALUE ? yard : terrain(x, z)) - QUOTA;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (in(CANTIERE, x, z)) {
			cantiere(x, z, c);
			return;
		}
		if (x < STRADA || x > ALTO[2] || z > -1017) {
			return;
		}
		int g = quota(x, z);
		boolean drive = x <= 3211 && (z >= NORD0 && z <= NORD1 || z >= SUD0 && z <= SUD1) || x >= ALTO[0] && x <= 3211 && z >= NORD0 && z <= SUD1;
		if (drive) {
			strada(g, "trapani_mafia:asfalto", c);
		} else if (in(ALTO, x, z)) {
			posti(x, z, g, c);
		} else if (in(BASSO, x, z)) {
			sponda(x, z, c);
		} else if (z >= SCALA0 && z <= SCALA1 && x > BASSO[2] && x < ALTO[0]) {
			gradini(x, z, c);
		} else if (x == ALTO[0] - 1 && z > NORD1 + 1 && z < SUD0 - 1) { // the hedge over the drop
			c.set(g + 1, SIEPE).clear(g + 2, g + 3);
		} else if ((z == NORD0 - 1 || z == NORD1 + 1 || z == SUD0 - 1 || z == SUD1 + 1) && x < ALTO[0]) {
			strada(g, CORDOLO, c);
			if (x >= 3172 && x <= 3183 && z == SUD0 - 1) { // the way down to the emergency room
				strada(g, ASFALTO, c);
			}
		} else if (z > BASSO[3] && z < SUD0 - 1 && x >= 3172 && x <= 3183) {
			strada(g, ASFALTO, c);
		}
		cose.column(x, z, c);
	}

	/** The surface of what is paved: nothing grows on it. */
	private static void strada(int g, String block, Column c) {
		c.set(g, block).clear(g + 1, g + 4);
	}

	/** The places of the cars, five deep, and before the door the paving with its ramp. */
	private void posti(int x, int z, int g, Column c) {
		if (z >= -1054 && z <= -1038) {
			strada(g, MATTONELLE, c);
			return;
		}
		strada(g, ASFALTO, c);
		if (Math.floorMod(z, 3) == 0 && z > -1077 && z < -1019) {
			c.set(g + 1, "trapani_mafia:riga_bianca[angolo=0,asse=x,posto=1]");
		}
	}

	/** Round the yard of the emergency room a wall holds the slope: as high as the ground behind it, and one more. */
	private void sponda(int x, int z, Column c) {
		boolean east = x == BASSO[2], north = z == BASSO[1], south = z == BASSO[3];
		if (!east && !north && !south) {
			return;
		}
		int behind = east ? quota(x + 1, z) : north ? quota(x, z - 1) : quota(x, z + 1);
		if (east && z >= SCALA0 && z <= SCALA1) {
			gradini(x, z, c);
		} else if (behind >= 1) {
			c.fill(1, behind, MURO).set(behind + 1, "trapani_mafia:copertina");
		}
	}

	/** Four steps, going east. */
	private void gradini(int x, int z, Column c) {
		int k = x - BASSO[2]; // 0 … 3
		c.fill(0, k, CEMENTO).set(k + 1, stairs(CEMENTO, "east", false)).clear(k + 2, k + 6);
	}

	// ------------------------------------------------------------------ the works

	/** The site of the extension: a fence, foundations with their iron, a cabin, a heap of earth, the crane. It never changes the date of anything: works, that is all. */
	private void cantiere(int x, int z, Column c) {
		int g = quota(x, z), u = x - CANTIERE[0], v = z - CANTIERE[1], w = CANTIERE[2] - CANTIERE[0], h = CANTIERE[3] - CANTIERE[1];
		boolean rim = u == 0 || v == 0 || u == w || v == h;
		c.clear(g + 1, g + 3).set(g, hash(x, z, 27) % 7 < 5 ? "minecraft:coarse_dirt" : "minecraft:gravel");
		if (rim) {
			boolean gate = v == h && u >= 14 && u <= 18;
			if (!gate) {
				boolean alongZ = u == 0 || u == w;
				c.set(g + 1, (u + v) % 6 == 0 ? "minecraft:orange_concrete" : "minecraft:white_concrete").set(g + 2, (u == 0 || u == w) && (v == 0 || v == h) ? "minecraft:iron_bars" : bars(alongZ));
			}
			if (v == h && (u == 12 || u == 20)) {
				c.set(g + 3, "trapani_mafia:cartello_lavori[facing=south]");
			}
			return;
		}
		// the foundations: a grid of beams, the iron that waits
		if (u >= 22 && u <= 34 && v >= 3 && v <= 13) {
			boolean beam = (u - 22) % 4 == 0 || (v - 3) % 5 == 0, knot = (u - 22) % 4 == 0 && (v - 3) % 5 == 0;
			if (beam) {
				c.set(g, CEMENTO).set(g + 1, knot ? CEMENTO : AIR);
				if (knot) {
					c.set(g + 2, "trapani_mafia:ferri_attesa");
				}
			}
		} else if (u >= 2 && u <= 7 && v >= 2 && v <= 4) { // the cabin of the works
			boolean wall = u == 2 || u == 7 || v == 2 || v == 4;
			c.set(g + 3, "minecraft:light_gray_concrete");
			if (wall) {
				c.fill(g + 1, g + 2, v == 4 && u == 4 ? AIR : v == 4 && u == 6 ? "minecraft:glass" : "minecraft:light_blue_concrete");
			}
		} else {
			double far = Math.hypot(u - 6, v - 11);
			if (far < 3.6) {
				c.fill(g + 1, g + 1 + (int) ((3.6 - far) * 0.7), "minecraft:coarse_dirt");
			}
		}
		gru(x, z, g, c);
	}

	/** The crane: its mast of truss, the cabin, the arm over the site and the shorter one with the weight. It stands still: nobody ever sees it fall. */
	private void gru(int x, int z, int g, Column c) {
		int foot = quota(GRU_X, GRU_Z), top = foot + GRU_ALTA, dx = x - GRU_X, dz = z - GRU_Z;
		if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
			c.fill(g - 1, foot + 1, CEMENTO);
		}
		if (dx == 0 && dz == 0) {
			c.fill(foot + 2, top + 3, "trapani_mafia:palco_traliccio[facing=north]");
		}
		if (dz == 0 && dx >= -CONTRO && dx <= BRACCIO && dx != 0) {
			c.set(top, "trapani_mafia:palco_trave[facing=north]");
			if (dx <= -CONTRO + 1) {
				c.fill(top - 2, top - 1, CEMENTO);
			}
			if (dx == 14) { // the hook on its cable
				c.fill(top - 9, top - 1, "minecraft:iron_chain[axis=y]").set(top - 10, "minecraft:iron_block");
			}
		}
		if (dx == 1 && dz == 1) {
			c.set(top - 1, "minecraft:glass").set(top - 2, GIALLO);
		}
		// the ropes that hold the arm, from the top of the mast
		if (dz == 0 && (dx == 5 || dx == -3)) {
			c.set(top + 1, "minecraft:iron_chain[axis=x]");
		}
	}
}
