package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo Senatorio, or Cavarretta (1671-72), which closes Corso Vittorio Emanuele: a front of three orders in rose
 * plaster and pale stone. Below, the great door between columns with the marble inscriptions beside them; on the columns
 * the balcony as wide as the palace; three arched windows; three niches with statues (plain draped figures); over the
 * cornice the two round dials, the date on the left and the hours on the right, and the eagle between them.
 */
final class PalazzoSenatorio extends Monument {
	/** The floors, the cornice and the middle of the dials, so that the terrace is twenty metres up and the dials reach 23 (laser). */
	private static final int HALL = 9, NICHES = 15, CORNICE = 19, DIALS = 21, BAY = 4;

	private final Front front;

	PalazzoSenatorio(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		// one plane for the whole front, thirteen rows: the bays are four blocks from each other
		front = new Front(this, frame(x0 + 3, z0, x0, z1 - 3, 12.6), 1, 0).flatten(0, 99);
	}

	@Override
	public int[] entrance() {
		return front.column(0, 0);
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 3, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, PIETRA);
			front(t, s, a, c);
		} else if (t == -1 || t == -2) {
			relief(t, a, c);
		} else if (inside(x, z) && (t == FAR || t > 1)) {
			body(x, z, c);
		}
		round(front, x, z, -BAY, DIALS, 0, "trapani_mafia:quadrante_data", PIETRA, c);
		round(front, x, z, BAY, DIALS, 0, "trapani_mafia:quadrante_ore", PIETRA, c);
		if (t == 1 && Math.abs(a - BAY) == 1) {
			// the plate of the dials is round too
			c.set(DIALS + 1, stairs("minecraft:smooth_sandstone", (a > BAY) == s > 0 ? front.left : front.right, false));
		}
	}

	/** The walls, the halls one over the other and the terrace. */
	private void body(int x, int z, Column c) {
		c.own();
		boolean wall = edge(x, z);
		c.set(0, wall ? PIETRA : "minecraft:polished_andesite");
		if (wall) {
			c.fill(1, CORNICE + 1, ROSA).set(HALL, LISCIA).set(CORNICE, LISCIA);
			if (Math.floorMod(x + z, 4) == 0) {
				for (int y : new int[] {3, 4, HALL + 2, HALL + 3, NICHES + 2}) {
					c.set(y, VETRO);
				}
			}
		} else {
			c.set(HALL, SOLAIO).set(NICHES, SOLAIO).set(CORNICE, "minecraft:smooth_stone");
			if (Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1) {
				c.set(HALL - 1, LANTERNA).set(NICHES - 1, LANTERNA).set(CORNICE - 1, LANTERNA);
			}
		}
	}

	private void front(int t, double s, double a, Column c) {
		double bay = Math.abs(a - BAY);
		c.fill(1, CORNICE, ROSA).set(NICHES, LISCIA).set(CORNICE, LISCIA).set(HALL, LISCIA);
		// the great door with its fanlight, and the marble of the inscriptions between the columns
		if (a <= 1) {
			if (t == 0) {
				leaf(c, 1, front.out, s).set(3, LEGNO).set(4, VETRO).set(5, a == 0 ? VETRO : stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true));
			} else {
				c.clear(1, 5);
			}
			c.set(6, PIETRA);
		} else if (a == 2) {
			c.fill(1, 6, PIETRA);
		} else if (bay <= 1 && a < 5) {
			c.fill(3, 5, BIANCO).set(2, PIETRA).set(6, PIETRA);
		}
		// the three arched windows of the hall, over the balcony: the one in the middle is wider
		if (a <= 1 || bay == 0) {
			c.fill(HALL + 1, HALL + 3, t == 0 ? VETRO : AIR);
			c.set(HALL + 4, a == 1 ? stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true) : PIETRA);
			if (t == 0 && a == 0) {
				c.set(HALL + 4, VETRO);
			}
		} else {
			c.fill(HALL + 1, HALL + 4, PIETRA);
		}
		// the niches of the third order with their statues
		if (a == 0 || bay == 0) {
			if (t == 0) {
				statue(c, NICHES + 1, front.out);
			} else {
				c.fill(NICHES + 1, NICHES + 2, PIETRA);
			}
			c.set(NICHES + 3, PIETRA);
		} else if (a == 1 || bay == 1) {
			c.fill(NICHES + 1, NICHES + 3, LISCIA);
		}
		// what the dials stand on, the curved top between them and the eagle
		if (bay <= 1) {
			c.fill(CORNICE + 1, DIALS - 2, PIETRA);
			if (bay == 0) {
				c.set(DIALS + 2, cap());
			}
		} else if (a <= 2) {
			c.set(CORNICE + 1, PIETRA);
			if (a <= 1 && t == 0) {
				c.set(CORNICE + 2, a == 0 ? PIETRA : stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
			}
			if (a == 0 && t == 0) {
				c.set(CORNICE + 3, "trapani_mafia:aquila_pietra[facing=" + front.out + "]");
			}
		} else {
			c.set(CORNICE + 1, cap());
		}
	}

	/** What stands out over the street: the columns, the balcony with its railing, the cornices. */
	private void relief(int t, double a, Column c) {
		if (t == -1) {
			if (a == 2 || a == 5) {
				c.set(1, LISCIA).fill(2, HALL - 2, COLONNA);
			}
			c.set(HALL - 1, mould(front.in)).set(HALL, LISCIA).set(NICHES, mould(front.in)).set(CORNICE, mould(front.in));
			if (a == 6) {
				c.set(HALL + 1, bars(!front.alongZ()));
			}
			if (a == 0 || a == BAY) {
				c.set(NICHES + 3, cap()); // the little roofs over the niches
			}
		} else {
			if (a == 2 || a == 5) {
				c.set(HALL - 1, mould(front.in));
			}
			c.set(HALL, LISCIA).set(HALL + 1, bars(front.alongZ()));
		}
	}
}
