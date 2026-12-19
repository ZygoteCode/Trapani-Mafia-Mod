package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The church of the Collegio dei Gesuiti (finished in 1705), on Corso Vittorio Emanuele, from its photographs: a front of
 * golden calcarenite with giant pilasters in pairs, three portals of grey stone between columns, the one in the middle
 * taller under a broken pediment with its shield, round windows over the others; a strong cornice that stands out; the
 * upper order narrower, between its volutes, with the white marble of the great window, its two draped figures and the
 * niches; a pediment broken in the middle round a shell of stone with a round eye.
 */
final class Collegio extends Church {
	private static final int CORNICE = 14, ATTIC = 16, TOP = 25, SIDE = 9; // thirty metres at the shell of its pediment (laser)

	private final Hall hall = new Hall(6.6, 12.5, 12, 19, 8, 29, 7, 0, 33, TUFO, 0.45);

	Collegio(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z1 = shape.maxZ / 10.0;
		frontBetween(x0, z1 - 6, x1 - 10, z1, 43);
		front.flatten(0, 3).flattenBoth(5, 2).flattenBoth(10, 2);
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 4, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, PIETRA);
			front(t, s, a, c);
		} else if (t == -1 || t == -2) {
			if (inside(x, z)) {
				c.own().set(0, LASTRE);
			}
			relief(t, s, a, c);
		} else if (inside(x, z) && (t == FAR || t > 1)) {
			hall(x, z, hall, c);
			if (t == 2 && a <= 7) {
				c.fill(CORNICE, TOP, TUFO);
			}
		}
	}

	private static boolean pilaster(double a) {
		return a == 4 || a == 6 || a == 12;
	}

	private void front(int t, double s, double a, Column c) {
		c.fill(1, CORNICE - 1, TUFO).set(1, PIETRA).set(CORNICE, LISCIA).set(CORNICE - 2, LISCIA).set(ATTIC - 1, TUFO).set(ATTIC, LISCIA);
		if (pilaster(a)) {
			c.fill(2, CORNICE - 3, PIETRA);
		}
		// the three portals; over the smaller ones the round windows
		portal(s, t, 1, 6, PIETRA, c);
		if (a > 7) {
			portal(s - Math.signum(s) * SIDE, t, 0, 3, PIETRA, c);
		}
		if (a == SIDE) {
			c.set(8, t == 0 ? VETRO : AIR).set(7, PIETRA).set(9, PIETRA);
		} else if (Math.abs(a - SIDE) == 1) {
			c.set(8, PIETRA);
		}
		if (a > 7) {
			c.set(ATTIC + 1, a == 8 ? LISCIA : a == 9 ? t == 0 ? stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false) : cap() : null);
			if (a == 8) {
				c.set(ATTIC + 2, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false)); // the volutes
			} else if (a == 11 && t == 0) {
				c.set(ATTIC + 1, urn(front.out));
			}
			return;
		}
		// the upper order: white marble in the middle, pilasters and empty niches at the sides
		c.fill(ATTIC + 1, TOP - 1, a <= 2 ? BIANCO : a == 5 || a == 3 ? TUFO : LISCIA).set(TOP, LISCIA);
		if (a <= 1) {
			c.fill(ATTIC + 1, ATTIC + 4, a == 0 ? t == 0 ? VETRO : AIR : BIANCO).set(ATTIC + 5, LISCIA);
		} else if (a == 5) {
			c.fill(ATTIC + 3, ATTIC + 4, t == 0 ? AIR : PIETRA).set(ATTIC + 5, LISCIA).set(ATTIC + 2, LISCIA);
		}
		// the broken pediment, that rises towards the middle, and the shell of stone with its eye
		if (a >= 3) {
			int rise = TOP + 1 + (int) ((7 - a) / 2);
			c.fill(TOP + 1, rise, TUFO).set(rise + 1, (int) a % 2 == 1 ? cap() : LISCIA);
		} else if (a <= 1) {
			c.fill(TOP + 1, TOP + 3, PIETRA).set(TOP + 1, a == 0 ? VETRO : PIETRA).set(TOP + 4, a == 0 ? LISCIA : cap());
		}
	}

	/** What stands out: the pilasters on their plinths, the columns of the portals and their pediments, the figures, the cornices. */
	private void relief(int t, double s, double a, Column c) {
		if (t == -2) {
			if (pilaster(a) || a == 5) {
				c.set(CORNICE, mould(front.in)); // the cornice stands out further over the pilasters
			}
			return;
		}
		double side = Math.abs(a - SIDE);
		if (pilaster(a)) {
			c.set(1, PIETRA).fill(2, CORNICE - 3, TUFO).set(CORNICE - 2, LISCIA).set(CORNICE - 1, LISCIA);
		} else if (a == 2) {
			c.set(1, PIETRA).fill(2, 6, COLONNA).set(7, LISCIA).set(8, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		} else if (a <= 1) {
			c.set(7, mould(front.in));
			if (a == 0) {
				c.set(8, PIETRA).set(9, BIANCO).set(10, cap()); // the shield in the broken pediment
			}
		} else if (side == 1) {
			c.set(1, PIETRA).fill(2, 3, COLONNA).set(4, LISCIA).set(5, cap());
		} else if (side == 0) {
			c.set(4, mould(front.in));
		}
		c.set(CORNICE, pilaster(a) || a == 5 ? LISCIA : mould(front.in));
		if (a <= 7) {
			if (a == 2) {
				c.set(ATTIC + 1, mould(front.in));
				statue(c, ATTIC + 2, front.out); // the two figures beside the great window
			}
			if (a == 4 || a == 6) {
				c.fill(ATTIC + 1, TOP - 1, LISCIA);
			}
			c.set(TOP, a == 4 || a == 5 || a == 6 ? LISCIA : mould(front.in));
		}
	}
}
