package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The church of San Pietro, rebuilt by Giovanni Biagio Amico and finished in 1775, the only one of Trapani with five
 * naves: its front looks west, with three doors and the portal between columns under a broken pediment, the tall plain bell
 * tower with its battlements on the left; seven columns on each side of the nave and as many pillars beyond the first
 * aisles; little domes of yellow and green scales along the outer ones; over the crossing the dome of plaster with its ribs
 * of tufa.
 */
final class SanPietro extends Church {
	static final long OSM = 182262306L;
	private static final int AISLE = 12, NAVE = 18; // eighteen metres, thirty at the top of the dome (laser)
	private static final double CROSSING = 43.5, OUTER = 10;
	private static final Dome DOME = new Dome(5, 20, 5, OCRA, true, 1);

	private final Hall hall = new Hall(5, 14.7, AISLE, NAVE, 7, 37, 5, CROSSING - 5.5, CROSSING + 5.5, OCRA, 0.45);
	private final int[] crossing, tower;

	SanPietro(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		frontBetween(x0, z0 + 16.5, x0 + 10, z1, 60);
		front = new Front(this, f, front.rows() % 2 == 0 ? 1 : 0, 0).flatten(0, 4).flattenBoth(9, 2);
		crossing = f.column(mid, CROSSING);
		tower = front.column(-10, 3);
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
		} else if (t == -1) {
			if (inside(x, z)) {
				c.own().set(0, LASTRE);
			}
			relief(s, a, c);
		} else if (t != FAR && t < 0 && inside(x, z)) {
			c.own().set(0, LASTRE);
		} else if (inside(x, z)) {
			hall(x, z, hall, c);
			outerAisles(x, z, c);
			dome(x, z, c);
			if (t == 2 && a <= 6) {
				c.fill(AISLE, NAVE + 1, OCRA);
			}
		}
		bellTower(x - tower[0], z - tower[1], c);
	}

	private void front(int t, double s, double a, Column c) {
		int top = a <= 6 ? NAVE + 4 - (int) (a / 2) : AISLE + 1;
		c.fill(1, top, OCRA).set(1, PIETRA).set(AISLE, LISCIA).set(top, LISCIA).set(top + 1, a > 6 || a % 2 == 1 ? cap() : null);
		portal(s, t, 1, 5, LISCIA, c);
		if (a > 6) {
			portal(s - Math.signum(s) * 9, t, 0, 3, LISCIA, c);
			if (a == 9) {
				c.set(7, t == 0 ? VETRO : AIR);
			}
		} else if (a <= 1) {
			c.fill(AISLE + 2, AISLE + 4, t == 0 ? VETRO : AIR).set(AISLE + 5, LISCIA);
		}
		if (a == 4 || a == 6 || a == 12) {
			c.fill(2, AISLE - 1, TUFO);
			if (a <= 6) {
				c.fill(AISLE + 1, top - 1, TUFO);
			}
		}
	}

	private void relief(double s, double a, Column c) {
		if (a == 2) {
			c.set(1, LISCIA).fill(2, 5, COLONNA).set(6, LISCIA).set(7, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		} else if (a <= 1) {
			c.set(6, mould(front.in));
			if (a == 0) {
				statue(c, 7, front.out); // the figure in the niche between the halves of the pediment
			}
		}
		if (a <= 6) {
			c.set(AISLE, mould(front.in));
		}
	}

	/** The pillars between the first aisles and the outer ones, and the little domes over these. */
	private void outerAisles(int x, int z, Column c) {
		double u = f.u(x, z) - mid, v = f.v(x, z), a = Math.abs(u);
		if (v < hall.from() - 1 || v > hall.to() + 1 || a < 7) {
			return;
		}
		double near = hall.from() + hall.bay() * Math.rint((v - hall.from()) / hall.bay()), between = near + (v > near ? 2.5 : -2.5);
		int[] foot = f.column(mid + Math.signum(u) * OUTER, near), top = f.column(mid + Math.signum(u) * 12.3, between);
		if (distance(x, z) < 1.5) {
			return;
		}
		if (x == foot[0] && z == foot[1]) {
			c.fill(1, AISLE - 2, PIETRA);
		} else if (Math.abs(a - OUTER) < 0.75) {
			c.fill(AISLE - 4, AISLE - 2, BIANCO);
		}
		int dx = Math.abs(x - top[0]), dz = Math.abs(z - top[1]);
		if (dx + dz <= 1) {
			c.set(AISLE + 1, LISCIA).set(AISLE + 2, MAIOLICA);
			if (dx + dz == 0) {
				c.set(AISLE + 3, MAIOLICA).set(AISLE + 4, "minecraft:sandstone_wall");
			}
		}
	}

	private void dome(int x, int z, Column c) {
		double a = Math.max(Math.abs(f.u(x, z) - mid), Math.abs(f.v(x, z) - CROSSING));
		int dx = x - crossing[0], dz = z - crossing[1];
		double r = Math.hypot(dx, dz);
		if (a > 6.2) {
			return;
		}
		boolean open = r < DOME.radius() - 0.4;
		for (int y = NAVE - 3; y < DOME.base(); y++) {
			c.set(y, open ? AIR : r <= DOME.radius() + 0.5 ? (dx == 0 || dz == 0) && y > NAVE ? VETRO : OCRA : y <= NAVE ? LISCIA : null);
		}
		dome(dx, dz, DOME, c);
	}

	/** The bell tower: seven blocks wide, bare, with the battlements that show over the roofs. */
	private void bellTower(int dx, int dz, Column c) {
		int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz)), top = 25;
		if (a > 3) {
			return;
		}
		boolean wall = a == 3;
		c.own().fill(8, top, wall ? OCRA : AIR).set(AISLE + 1, wall ? OCRA : SOLAIO).set(18, wall ? LISCIA : SOLAIO).set(top, wall ? LISCIA : LASTRE);
		if (wall) {
			c.set(top + 1, (Math.abs(dx) + Math.abs(dz)) % 2 == 0 ? TUFO : null);
			if (b <= 1) {
				c.clear(20, 22).set(23, b == 0 ? LISCIA : TUFO).set(20, balustrade(Math.abs(dx) == 3));
			}
		} else if (a == 0) {
			c.set(23, "minecraft:iron_block").set(22, "minecraft:bell[attachment=ceiling,facing=" + front.out + "]").set(24, "minecraft:iron_block");
		}
	}
}
