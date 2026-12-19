package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The church of the Anime Sante del Purgatorio (Giovanni Biagio Amico, 1712), on Via San Francesco d'Assisi, from its
 * photographs: a golden front of two orders. Below, the portal between free columns under a curved head, niches with
 * statues, the blind doors with their round windows, strong pilasters; on the cornice the balustrade with its line of
 * statues; the upper order, half as wide, with the great blind window, the clock in the curve of the cornice and the
 * bells in the openings on top. Over the crossing the dome of green majolica with its ribs and lantern.
 * <p>
 * Inside, along the nave, stand the covered platforms where the groups of the Misteri are kept: plain purple drapes.
 */
final class Purgatorio extends Church {
	private static final int CORNICE = 11, UPPER = 19, CROSSING = 19;
	private static final Dome DOME = new Dome(4, 18, 5, MAIOLICA, true, 2);

	private final Hall hall = new Hall(4.6, 9.5, 10, 15, 6, 12, 4, CROSSING - 5, CROSSING + 5, TUFO, 0.45);
	private final int[] crossing;

	Purgatorio(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z0 = shape.minZ / 10.0;
		frontBetween(x1, z0 + 2.5, x0 + 5, z0, 30);
		front.flatten(0, 99);
		crossing = f.column(mid, CROSSING);
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 2, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		// the bays beside the portal lie a block deeper, as in the curve of the real front
		int d = t == FAR ? FAR : a >= 4 && a <= 6 ? t - 1 : t;
		if (d == 0 || d == 1) {
			c.own().set(0, PIETRA);
			front(d, s, a, c);
		} else if (t != FAR && d < 0) {
			if (inside(x, z) || t == 0) {
				c.own().set(0, LASTRE);
			}
			if (d == -1) {
				relief(a, c);
			}
		} else if (inside(x, z)) {
			hall(x, z, hall, c);
			misteri(x, z, c);
			dome(x, z, c);
			if (d == 2 && a <= 4) {
				c.fill(CORNICE, UPPER, PIETRA); // the upper order is a wall three blocks thick
			}
		}
		round(front, x, z, 0, UPPER, 1, "trapani_mafia:quadrante_ore", LISCIA, c);
	}

	private void front(int t, double s, double a, Column c) {
		c.fill(1, CORNICE - 1, TUFO).set(1, PIETRA).set(CORNICE, LISCIA).set(CORNICE - 2, LISCIA);
		// the lower order: the portal, the niches, the blind doors with their round windows, the niches of the corners
		if (!portal(s, t, 1, 5, PIETRA, c) && t == 0) {
			if (a == 3 || a == 8) {
				c.set(2, LISCIA).set(5, LISCIA).set(6, PIETRA);
				statue(c, 3, front.out);
			} else if (a == 5) {
				c.fill(1, 3, BIANCO).set(4, LISCIA).set(6, VETRO).set(5, LISCIA).set(7, LISCIA);
			} else if (a == 4 || a == 6) {
				c.set(6, LISCIA);
			}
		} else if (t == 1 && a == 5) {
			c.set(6, VETRO);
		}
		if (a > 4) {
			if (t == 0) {
				// the balustrade with its statues
				boolean post = a == 6 || a == 9;
				c.set(CORNICE + 1, post ? PIETRA : balustrade(front.alongZ()));
				if (post) {
					statue(c, CORNICE + 2, front.out);
				}
			}
			return;
		}
		// the upper order, with the great blind window and the openings of the bells on top
		c.fill(CORNICE + 1, UPPER + 2, a == 4 || a == 2 ? LISCIA : TUFO).set(UPPER - 2, LISCIA);
		if (a <= 1) {
			c.fill(CORNICE + 2, CORNICE + 4, a == 0 ? BIANCO : LISCIA).set(CORNICE + 5, LISCIA);
			c.fill(UPPER + 2, UPPER + 4, a == 0 ? AIR : PIETRA).set(UPPER + 5, a == 0 ? LISCIA : cap());
			if (a == 0 && t == 0) {
				bell(c, UPPER + 3);
				c.set(UPPER + 4, PIETRA);
			}
		} else if (a == 3) {
			c.clear(UPPER, UPPER + 1);
			if (t == 0) {
				bell(c, UPPER);
				c.set(UPPER + 1, "minecraft:iron_block");
			}
			c.set(UPPER + 2, cap());
		} else {
			c.set(UPPER + 2, a == 4 ? LISCIA : PIETRA).set(UPPER + 3, a == 4 ? urn(front.out) : cap());
		}
	}

	private void bell(Column c, int y) {
		c.set(y, "minecraft:bell[attachment=ceiling,facing=" + front.out + "]");
	}

	/** The columns of the portal under their curved head, the pilasters, the statues on the corbels of the upper order, the cornices. */
	private void relief(double a, Column c) {
		if (a == 2) {
			c.set(1, LISCIA).fill(2, 5, COLONNA).set(6, LISCIA);
		} else if (a <= 1) {
			c.set(6, mould(front.in)).set(7, a == 0 ? "minecraft:smooth_sandstone" : cap());
		} else if (a == 7 || a == 9) {
			c.set(1, PIETRA).fill(2, CORNICE - 2, LISCIA).set(CORNICE - 1, LISCIA);
		}
		c.set(CORNICE, mould(front.in));
		if (a == 3) {
			c.set(CORNICE + 2, mould(front.in));
			statue(c, CORNICE + 3, front.out);
		}
		if (a <= 4) {
			c.set(UPPER - 2, mould(front.in));
		}
		if (a <= 2) {
			c.set(CORNICE + 1, balustrade(front.alongZ())); // the little balcony over the portal
		}
	}

	/** The platforms of the groups of the Misteri along the aisles, under their purple drapes. */
	private void misteri(int x, int z, Column c) {
		double a = Math.abs(f.u(x, z) - mid), v = f.v(x, z);
		if (a > 6.2 && a < 8.2 && v > 4 && v < hall.choir() + 6 && Math.floorMod((int) Math.floor(v), 4) < 2 && distance(x, z) > 1.3) {
			c.set(1, "minecraft:purple_wool").set(2, "minecraft:yellow_carpet");
		}
	}

	private void dome(int x, int z, Column c) {
		double a = Math.max(Math.abs(f.u(x, z) - mid), Math.abs(f.v(x, z) - CROSSING));
		int dx = x - crossing[0], dz = z - crossing[1];
		double r = Math.hypot(dx, dz);
		if (a <= 5.2) {
			boolean open = r < DOME.radius() - 0.4;
			for (int y = hall.naveTop() - 3; y < DOME.base(); y++) {
				c.set(y, open ? AIR : r <= DOME.radius() + 0.5 ? dx == 0 || dz == 0 ? VETRO : PIETRA : y <= hall.naveTop() ? LISCIA : null);
			}
			dome(dx, dz, DOME, c);
		}
	}
}
