package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Cathedral of San Lorenzo (Giovanni Biagio Amico, 1740), on Corso Vittorio Emanuele, from its photographs: the
 * porch of three great arches in brown calcarenite with its iron gates, and the terrace with the balustrade over it;
 * behind, the curved front in pale stone between two towers, of which only the right one carries the bells under an onion
 * of majolica; the nave and the two aisles, divided by six Tuscan columns on each side; over the crossing the great dome
 * of green majolica with its stone ribs and lantern, and a little dome at each corner of its square drum.
 */
final class Cattedrale extends Church {
	private static final int PORCH = 11, TOWER = 16, DRUM = 23, BAY = 8;
	/** Steps into the building where the front of the church stands, behind the porch. */
	private static final int DEEP = 5;
	private static final double ARCH = 2.4, CROSSING = 44.5;
	private static final Dome DOME = new Dome(6, DRUM + 1, 7, MAIOLICA, true, 3);

	private final Hall hall = new Hall(6.3, 13, 10, 16, 12, 37, 5, CROSSING - 7, CROSSING + 7, TUFO, 0.45);
	private final int[] crossing, bells;
	private final int[][] corners = new int[4][];

	Cattedrale(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z1 = shape.maxZ / 10.0;
		frontBetween(x0, z1 - 6, x1 - 15, z1, 62);
		// twenty-seven rows: five of each arch, three of each pier; every arch on a plane of its own
		front = new Front(this, f, 0, 1).flatten(0, 2).flattenBoth(BAY, 2);
		crossing = f.column(mid, CROSSING);
		bells = front.column(10, DEEP + 3);
		for (int k = 0; k < 4; k++) {
			corners[k] = f.column(mid + (k % 2 == 0 ? -5.4 : 5.4), CROSSING + (k < 2 ? -5.4 : 5.4));
		}
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 4, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == -1) {
			relief(a, c);
		} else if (t >= 0 && t < DEEP) {
			porch(x, z, t, s, a, c);
		} else if (t == DEEP || t == DEEP + 1) {
			wall(t, s, a, c);
		} else if (inside(x, z) && t != -2) {
			hall(x, z, hall, c);
			dome(x, z, c);
		}
		if (t >= DEEP - 1 && t <= DEEP + 6) {
			upper(x, z, t, s, a, c);
		}
		belfry(x - bells[0], z - bells[1], 2, TOWER, TOWER + 6, PIETRA, front.out, c);
		onion(x - bells[0], z - bells[1], TOWER + 7, new double[] {2.3, 2.9, 2.3, 1.5, 1}, MAIOLICA, true, c);
	}

	/** Blocks from the middle of the nearest of the three arches. */
	private static double bay(double s) {
		return Math.abs(s - BAY * Math.max(-1, Math.min(1, Math.rint(s / BAY))));
	}

	private void porch(int x, int z, int t, double s, double a, Column c) {
		double d = bay(s);
		boolean side = a >= 12, wall = t <= 1 || side;
		c.own().set(0, LASTRE);
		for (int y = 1; y < PORCH; y++) {
			c.set(y, side && t > 1 || t <= 1 && !arch(d, ARCH, 6, y) ? TUFO : AIR);
		}
		if (!wall) {
			c.set(PORCH - 1, BIANCO);
			if (t == 3 && d == 0) {
				c.set(PORCH - 2, LANTERNA);
			}
		}
		if (t == 0 && d == 2) {
			c.fill(1, 2, bars(front.alongZ())); // the iron gates of the arches, their leaves open
		}
		c.set(PORCH, t == 0 || side ? LISCIA : LASTRE);
		if (t == 0 && d == 4) {
			c.set(PORCH + 1, TUFO).set(PORCH + 2, urn(front.out));
		} else if (t == 0) {
			c.set(PORCH + 1, balustrade(front.alongZ()));
		} else if (a == 13) {
			c.set(PORCH + 1, balustrade(!front.alongZ()));
		}
	}

	/** The pilasters of the porch on their plinths, the keystones of the arches, the cornice. */
	private void relief(double a, Column c) {
		double d = bay(a);
		if (d == 4) {
			c.set(1, LISCIA).fill(2, PORCH - 2, TUFO).set(PORCH - 1, LISCIA);
		} else if (d == 0) {
			c.set(PORCH - 1, mould(front.in));
		}
		c.set(PORCH, mould(front.in));
	}

	/** The wall of the church inside the porch, with its three doors. */
	private void wall(int t, double s, double a, Column c) {
		c.own().set(0, LASTRE).fill(1, PORCH, PIETRA);
		boolean great = a < BAY / 2.0;
		portal(great ? s : s - Math.signum(s) * BAY, t - DEEP, great ? 1 : 0, great ? 4 : 3, LISCIA, c);
	}

	/** Above the porch: the curved front of pale stone between its two towers. */
	private void upper(int x, int z, int t, double s, double a, Column c) {
		boolean bulge = a <= 3;
		if (t == DEEP - 1 && !bulge || t > DEEP + 1 && a < 7) {
			return;
		}
		boolean tower = a >= 7, wall = t <= DEEP + 1 || a == 13 || a == 7 || t == DEEP + 6;
		int top = a <= 2 ? 19 : a <= 4 ? 18 : a <= 5 ? 17 : a <= 6 ? 15 : TOWER;
		if (tower && !wall) {
			c.clear(PORCH + 1, TOWER - 1).set(PORCH, SOLAIO).set(TOWER, LASTRE);
			return;
		}
		for (int y = PORCH + (t == DEEP - 1 ? 0 : 1); y <= top; y++) {
			c.set(y, y == top || y == PORCH + 1 ? LISCIA : PIETRA);
		}
		if (t == (bulge ? DEEP - 1 : DEEP)) {
			// the pilasters of the curve and of the towers, the great window, the small ones
			if (a == 3 || a == 5 || a == 7 || a == 13) {
				c.fill(PORCH + 2, top - 1, LISCIA);
			} else if (a <= 1) {
				c.fill(PORCH + 2, PORCH + 4, VETRO).set(PORCH + 5, a == 0 ? VETRO : stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true))
						.set(PORCH + 6, LISCIA);
			} else if (a == 10) {
				c.fill(PORCH + 2, PORCH + 3, VETRO);
			}
			if (tower && s < 0) {
				c.set(TOWER + 1, cap()); // the left tower was never finished
			}
		} else if (a <= 1 && t <= DEEP + 1) {
			c.clear(PORCH + 2, PORCH + 4);
		}
	}

	/** The square drum over the crossing, the little domes of its corners, the great dome. */
	private void dome(int x, int z, Column c) {
		double u = f.u(x, z) - mid, v = f.v(x, z) - CROSSING, a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
		int dx = x - crossing[0], dz = z - crossing[1];
		if (a > 7) {
			return;
		}
		boolean open = Math.hypot(dx, dz) < DOME.radius() - 0.5;
		for (int y = hall.naveTop() - 3; y <= DRUM; y++) {
			c.set(y, open ? AIR : y == DRUM ? LISCIA : PIETRA);
		}
		c.set(hall.naveTop() + 2, open ? AIR : PIETRA);
		if (a > 5.9 && b <= 1.2) {
			c.fill(DRUM - 3, DRUM - 2, VETRO);
		}
		dome(dx, dz, DOME, c);
		for (int[] k : corners) {
			int ax = Math.abs(x - k[0]), az = Math.abs(z - k[1]);
			if (ax + az <= 1 || ax == 1 && az == 1) {
				boolean plus = ax + az <= 1;
				c.fill(DRUM, DRUM + 3, plus && ax + az == 1 ? VETRO : PIETRA).set(DRUM + 4, LISCIA);
				if (plus) {
					c.set(DRUM + 5, MAIOLICA);
				}
				if (ax + az == 0) {
					c.set(DRUM + 6, MAIOLICA).set(DRUM + 7, "minecraft:sandstone_wall");
				}
			}
		}
	}
}
