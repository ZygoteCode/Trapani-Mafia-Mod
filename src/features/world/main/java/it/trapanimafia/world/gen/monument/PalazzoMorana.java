package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo Riccio di Morana on Via Garibaldi, where the province has its offices, from its photographs: all cream, two square pillars at the door under a long balcony of black iron; over it the window with
 * the three putti, and on both sides of it, between pilasters, a queen on her throne with a king over her; the twin window of the last floor, the pediment with the arms and two lying figures, the statues
 * along the roof. Inside, the hall with the desks of the offices.
 */
final class PalazzoMorana extends PalazzoObliquo {
	static final long OSM = -19971658L;
	private static final int[] BAYS = {0, 2, 9, 11};
	/** The pediment, on the line of the portal: its first column, its row. */
	private static final int GABLE_X = -24, GABLE_Z = -42;
	private static final int[] STATUES = {-30, -26, -17, -13};

	PalazzoMorana(List<Building> buildings, int index) {
		super(buildings, index, -33, -37, -34, -9, true, new Storeys(new int[] {6, 12, 17}, CREMA, CREMA, 0, CREMA));
		halls.add(new Sala(-25, -52, -12, -30, "trapani_mafia:marmo", NEON, -19, -52));
		mobilia.desk(-20, -48, "south").desk(-14, -49, "south").desk(-17, -50, "south");
		mobilia.put("bandiere_ufficio", -24, 1, -44, "south", 1, 2).put("schedario", -23, -51, "south").put("schedario", -22, -51, "south").put("fotocopiatrice", -13, -51, "south");
		mobilia.put("pianta_salotto", -24, -51, "south").post(-23, -50, "east").seat("sedia_moderna", -24, -46, "east").seat("sedia_moderna", -24, -47, "east");
	}

	@Override
	public String title() {
		return "Palazzo Riccio di Morana";
	}

	@Override
	protected int portal() {
		return 5;
	}

	@Override
	protected boolean moulded() {
		return false;
	}

	@Override
	public Plaque plaque() {
		return new Plaque(x0 + 9, 2, row(4, 1) + 1, out());
	}

	@Override
	protected void face(int x, Column c) {
		String band = one("marcapiano_morana");
		c.own().set(0, LISCIA).fill(1, 5, CREMA).set(6, band).fill(7, 11, CREMA).set(12, band).fill(13, 15, CREMA).set(16, band).set(17, CREMA).set(18, slab("trapani_mafia:marmo", false));
		piece(c, x, portal(), 4, 1, 6, "portale_morana");
		piece(c, x, portal(), 4, 7, 6, "balcone_morana");
		piece(c, x, portal(), 4, 13, 4, "bifora_morana");
		piece(c, x, portal() - 1, 2, 7, 6, "rilievo_morana");
		piece(c, x, portal() + 2, 2, 7, 6, "rilievo_morana_b");
		for (int bay : BAYS) {
			piece(c, x, bay, 2, 1, 5, "porta_morana");
			piece(c, x, bay, 2, 7, 6, "finestra_morana");
			piece(c, x, bay, 2, 13, 4, "finestra_morana_alta");
		}
		for (int s : STATUES) {
			if (x == s) {
				statue(c, 18, out());
			}
		}
		if (x >= GABLE_X && x < GABLE_X + 6) { // the parapet makes room for the pediment
			c.set(17, null).set(18, null);
		}
		leaves(x, c);
	}

	@Override
	protected void over(int x, int z, Column c) {
		int k = x - GABLE_X;
		if (z == GABLE_Z && k >= 0 && k < 6) {
			for (int row = 0; row < 3; row++) {
				c.set(17 + row, "trapani_mafia:timpano_morana[facing=" + out() + ",part=" + (6 * row + 5 - k) + "]");
			}
			if (depth(x, z, 17) < 0) {
				c.set(16, stairs("trapani_mafia:marmo", "north", true)); // its end hangs over the step of the front
			}
		}
		if (x == GABLE_X + 2 && z == GABLE_Z + 1) {
			c.set(9, "trapani_mafia:bandiere_facciata[facing=" + out() + "]");
		}
	}
}
