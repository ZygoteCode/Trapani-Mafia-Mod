package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The church of San Francesco d'Assisi, at the western end of the street of the same name: a porch of two arches with
 * their iron gates, a plain plastered front between two little domes (the bells of the clock in one, those of the church in
 * the other), a single nave with its chapels, the transept, and over the crossing the great dome of green majolica on its
 * eight-sided drum, one of those that make the skyline of Trapani.
 */
final class SanFrancesco extends Church {
	private static final int PORCH = 9, TOP = 19, DRUM = 24, DEEP = 4; // the nave nineteen metres, the dome under 39 (laser)
	private static final double CROSSING = 34.5;
	private static final Dome DOME = new Dome(6, DRUM + 1, 7, MAIOLICA, true, 2);

	private final Hall hall = new Hall(5.8, 10.2, 9, 18, 9, 24, 7.5, CROSSING - 6.5, CROSSING + 6.5, CREMA, 0.45);
	private final int[] crossing;
	private final int[][] turrets;

	SanFrancesco(List<Building> buildings, int index) {
		super(buildings, index);
		double x1 = shape.maxX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		frontBetween(x1, z1 - 6, x1, z0 + 7.5, 64);
		front = new Front(this, f, front.rows() % 2 == 0 ? 1 : 0, 0).flatten(0, 99);
		crossing = f.column(mid, CROSSING);
		turrets = new int[][] {front.column(-8, DEEP + 2), front.column(8, DEEP + 2)};
	}

	@Override
	public int[] entrance() {
		return front.column(4, 0); // through one of the two arches
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 0, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == -1) {
			c.set(PORCH, mould(front.in));
		} else if (t >= 0 && t < DEEP) {
			porch(t, s, a, c);
		} else if (t == DEEP || t == DEEP + 1) {
			wall(t - DEEP, s, a, c);
		} else if (inside(x, z) && t != -2) {
			double u = Math.abs(f.u(x, z) - mid);
			if (u > hall.half() + 0.6 && Math.abs(f.v(x, z) - CROSSING) > 6.5) {
				annex(x, z, 8, u < hall.half() + 1.6, CREMA, c);
			} else {
				hall(x, z, hall, c);
			}
			dome(x - crossing[0], z - crossing[1], c);
		}
		for (int[] k : turrets) {
			turret(x - k[0], z - k[1], c);
		}
	}

	/** The porch of two arches, a pillar in the middle. */
	private void porch(int t, double s, double a, Column c) {
		boolean side = a >= 9, front = t == 0;
		c.own().set(0, LASTRE);
		double d = a - 4;
		for (int y = 1; y < PORCH; y++) {
			c.set(y, side && t > 0 || front && !arch(d, 2.4, 4, y) ? CREMA : AIR);
		}
		if (front) {
			if (Math.abs(d) == 2) {
				c.fill(1, 2, bars(this.front.alongZ())); // the gates, their leaves open
			} else if (a <= 1 || a == 7) {
				c.set(1, LISCIA).set(5, LISCIA);
			}
		} else if (!side) {
			c.set(PORCH - 1, BIANCO);
			if (t == 2 && d == 0) {
				c.set(PORCH - 2, LANTERNA);
			}
		}
		c.set(PORCH, front || side ? LISCIA : LASTRE);
		if (front) {
			c.set(PORCH + 1, a == 0 || a == 10 ? PIETRA : balustrade(this.front.alongZ()));
			if (a == 0 || a == 10) {
				c.set(PORCH + 2, urn(this.front.out));
			}
		}
	}

	/** The front of the church over the porch, with the portal of Amico inside it. */
	private void wall(int t, double s, double a, Column c) {
		c.own().set(0, LASTRE).fill(1, TOP - 1, CREMA).set(TOP, LISCIA).set(PORCH + 1, LISCIA);
		portal(s, t, 1, 4, LISCIA, c);
		if (a == 3 || a == 6 || a == 10) {
			c.fill(PORCH + 2, TOP - 1, LISCIA);
		} else if (a <= 1) {
			c.fill(PORCH + 3, PORCH + 5, t == 0 ? VETRO : AIR);
		}
		if (a <= 5) {
			c.set(TOP + 1, a <= 3 ? PIETRA : cap());
			if (a <= 3) {
				c.set(TOP + 2, a <= 1 ? PIETRA : cap()).set(TOP + 3, a <= 1 ? cap() : null);
			}
		}
	}

	/** One of the two little domes beside the front, with its bell. */
	private void turret(int dx, int dz, Column c) {
		int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz));
		if (a > 1) {
			return;
		}
		c.fill(PORCH + 1, TOP, a == 1 ? PIETRA : AIR).set(TOP + 1, LISCIA).fill(TOP + 2, TOP + 4, a == 1 && b == 1 ? PIETRA : AIR).set(TOP + 5, LISCIA);
		if (a == 0) {
			c.set(TOP + 4, "minecraft:bell[attachment=ceiling,facing=" + front.out + "]").fill(TOP + 6, TOP + 7, MAIOLICA).set(TOP + 8, "minecraft:sandstone_wall");
		} else if (b == 0) {
			c.set(TOP + 6, MAIOLICA);
		}
	}

	/** The drum, an octagon fifteen blocks wide with a window on each side, and the dome with its tall lantern. */
	private void dome(int dx, int dz, Column c) {
		int ax = Math.abs(dx), az = Math.abs(dz);
		double o = Math.max(Math.max(ax, az), (ax + az) * 0.7);
		if (o > 7) {
			return;
		}
		boolean wall = o > 6, open = Math.hypot(dx, dz) < DOME.radius() - 0.4;
		for (int y = hall.naveTop() - 3; y <= DRUM; y++) {
			c.set(y, open ? AIR : y == DRUM || y == hall.naveTop() + 1 ? LISCIA : TUFO);
		}
		if (wall) {
			boolean corner = Math.abs(Math.max(ax, az) - (ax + az) * 0.7) < 0.75;
			if (ax <= 1 || az <= 1) {
				c.fill(DRUM - 5, DRUM - 3, ax == 0 || az == 0 ? VETRO : LISCIA).set(DRUM - 2, LISCIA);
			} else if (ax == az) {
				c.fill(DRUM - 5, DRUM - 3, VETRO).set(DRUM - 2, LISCIA);
			} else if (corner) {
				c.fill(hall.naveTop() + 2, DRUM - 1, LISCIA);
			}
		}
		dome(dx, dz, DOME, c);
	}
}
