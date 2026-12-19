package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The church of Santa Maria di Gesù, on Via San Pietro: a front of tufa between Gothic and Renaissance, its portal pointed
 * and drawn in step by step, a great niche with a shell over it, and on the right the portal of the Renaissance with its
 * carved panel; inside, three naves divided by three wide arches. In OSM it is one building with the old convent, which
 * keeps its houses: the plan takes only the eastern end, towards the street (which end is the church is a reading of the
 * outline, to be checked on the spot).
 */
final class SantaMariaDiGesu extends Church {
	static final long OSM = 105140144L;
	private static final int SIDE = 14, NAVE = 18, GABLE = 22; // seventeen metres over the aisles, 22 at the gable (laser)

	private final Hall hall;
	private final double west;

	SantaMariaDiGesu(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z1 = shape.maxZ / 10.0;
		double[] l = cornerNear(x0 + 32, z1 - 2);
		west = l[0];
		frontBetween(l[0], l[1], x1, z1, 23);
		front = new Front(this, f, 0, front.rows() % 2 == 0 ? -1 : 0).flatten(0, 4).flattenBoth(9, 4);
		hall = new Hall(4.6, mid, SIDE, NAVE, 4.5, 16.5, 6, 0, 18.5, TUFO, 0.45);
	}

	@Override
	public boolean whole() {
		return false;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) && x + 0.5 > west;
	}

	@Override
	public String title() {
		return "Chiesa di Santa Maria di Gesù";
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 5, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, PIETRA);
			front(t, s, a, c);
		} else if (t == -1) {
			relief(s, a, c);
		} else if (covers(x, z) && t != -2) {
			hall(x, z, hall, c);
			if (x + 0.5 < west + 1.2) {
				// the wall towards the convent
				int top = c.top();
				c.fill(1, Math.max(SIDE, top - 1), TUFO);
			}
			if (t == 2 && a <= 6) {
				c.fill(SIDE, NAVE, TUFO);
			}
		}
	}

	private void front(int t, double s, double a, Column c) {
		int top = a <= 6 ? GABLE - (int) (a / 2) : SIDE + 1;
		c.fill(1, top, TUFO).set(top + 1, a > 6 || a % 2 == 1 ? cap() : null).set(1, PIETRA);
		portal(s, t, 1, 5, LISCIA, c);
		if (s >= 6) {
			portal(s - 9, t, 0, 3, LISCIA, c); // the portal of the Renaissance, its panel and its little pediment
			if (Math.abs(s - 9) <= 1) {
				c.set(5, s == 9 ? BIANCO : LISCIA).set(6, LISCIA);
			}
		} else if (s == -9) {
			c.fill(5, 6, t == 0 ? VETRO : AIR);
		}
		// the great niche under its shell
		if (a == 0) {
			if (t == 0) {
				statue(c, 10, front.out);
				c.set(12, mould(front.in));
			}
			c.set(9, LISCIA).set(13, LISCIA);
		} else if (a == 1) {
			c.fill(9, 12, LISCIA);
		}
	}

	/** The mouldings of the pointed portal, one before the other. */
	private void relief(double s, double a, Column c) {
		if (a == 2) {
			c.fill(1, 5, LISCIA).set(6, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		} else if (a == 1) {
			c.set(6, stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true)).set(7, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		} else if (a == 0) {
			c.set(7, LISCIA).set(8, cap());
		} else if (s == 8 || s == 10) {
			c.set(1, LISCIA).fill(2, 4, COLONNA).set(5, LISCIA);
		} else if (s == 9) {
			c.set(6, cap());
		}
	}
}
