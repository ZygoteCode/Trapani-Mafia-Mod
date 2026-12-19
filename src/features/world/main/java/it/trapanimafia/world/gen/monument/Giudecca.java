package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The tower of the Palazzo della Giudecca, or Ciambra (early sixteenth century), in the old Jewish quarter: the only part
 * of the palace OSM draws on its own. A plain foot with the pointed portal, over it the wall of diamond-pointed ashlar that
 * makes it known, with the richly framed window in the middle, a cornice on corbels. Twelve metres to the top, as the laser
 * measured it.
 */
final class Giudecca extends Palazzo {
	private static final int FIRST = 4, SECOND = 10, TOP = 11;
	private static final String BUGNATO = "trapani_mafia:bugnato_diamante";
	private static final Storeys STOREYS = new Storeys(new int[] {FIRST, TOP}, TUFO, PIETRA, 1, LISCIA);

	Giudecca(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z1 = shape.maxZ / 10.0;
		front = new Front(this, frame(x0, z1, x1, z1 - 1, 8.5));
		if (front.rows() % 2 == 0) {
			front = new Front(this, frame(x0, z1, x1, z1 - 1, 8.5), 0, -1);
		}
		front.flatten(0, 99);
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 3, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s), half = (front.rows() - 1) / 2.0;
		if (t == 0) {
			c.own().set(0, PIETRA).fill(1, FIRST - 1, TUFO).set(1, PIETRA).set(FIRST, LISCIA).fill(FIRST + 1, SECOND - 1, BUGNATO).set(SECOND, LISCIA)
					.set(TOP, LISCIA).set(TOP + 1, TUFO);
			if (a == half) {
				c.fill(FIRST + 1, SECOND - 1, PIETRA); // the quoins
			}
			// the portal, its head pointed
			if (a == 0) {
				leaf(c, 1, front.out, s).set(3, LEGNO).set(4, LISCIA);
			} else if (a == 1) {
				c.fill(1, 3, LISCIA).set(4, LISCIA);
			}
			// the window of the first floor between its little columns, under a carved head
			if (a == 0) {
				c.fill(FIRST + 2, FIRST + 4, VETRO).set(FIRST + 5, LISCIA);
			} else if (a == 1) {
				c.set(FIRST + 1, LISCIA).fill(FIRST + 2, FIRST + 4, COLONNA).set(FIRST + 5, LISCIA);
			}
		} else if (t == -1) {
			if (a <= 1) {
				c.set(a == 0 ? 5 : 4, a == 0 ? cap() : stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
				c.set(FIRST + 1, cap()).set(FIRST + 6, a == 0 ? LISCIA : cap());
			}
			c.set(SECOND, (int) a % 2 == 0 ? mould(front.in) : slab("minecraft:smooth_sandstone", true)).set(TOP, mould(front.in));
		} else if (inside(x, z) && t != FAR && t > 0) {
			storeys(x, z, STOREYS, c);
			if (t == 1 && a <= 1) {
				c.clear(1, a == 0 ? 3 : 2).clear(FIRST + 1, FIRST + 4);
			}
		} else if (inside(x, z) && t == FAR) {
			storeys(x, z, STOREYS, c);
		}
	}
}
