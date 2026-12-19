package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Lazzaretto (1831-38), on what was the islet of Sant'Antonio: a low building of bare tufa bent in a great half circle
 * round its court, with the rooms of the quarantine one beside the other, each open onto the court; on the convex side the
 * straight block of the entrance with its Doric columns, the passage through and a little turret over it. Flat terraces
 * on top.
 */
final class Lazzaretto extends Palazzo {
	private static final int TOP = 6;
	/** A room every so many metres along the middle of the half circle. */
	private static final double ROOM = 6;

	private final Frame f;
	private final double mid, cx, cz, radius;

	Lazzaretto(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z0 = shape.minZ / 10.0;
		f = frame(x0 + 12, z0 + 5, x0, z0 + 26.5, 14);
		mid = f.width() / 2;
		front = new Front(this, f);
		if (front.rows() % 2 == 0) {
			front = new Front(this, f, 0, -1);
		}
		front.flatten(0, 3);
		// the middle of the half circle, from its westernmost and northernmost points
		cx = x0 + 41;
		cz = z0 + 36.8;
		radius = 31.6;
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 3, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s), u = f.u(x, z) - mid, v = f.v(x, z);
		boolean passage = Math.abs(u) <= 1.6 && v > -2 && v < 22;
		if (t == 0 && a <= 3) {
			c.own().set(0, LASTRE).fill(1, TOP - 1, TUFO).set(TOP, PIETRA).set(TOP + 1, TUFO);
			if (a <= 1) {
				c.clear(1, 3).set(4, a == 0 ? AIR : stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true)).set(5, LISCIA);
			} else if (a == 2) {
				c.set(1, LISCIA).fill(2, 4, COLONNA).set(5, LISCIA); // the Doric columns of the gate
			}
			turret(t, a, c);
			return;
		}
		if (t != FAR && t < 0 && a <= 3 && inside(x, z)) {
			c.own().set(0, LASTRE);
			return;
		}
		if (!inside(x, z)) {
			return;
		}
		boolean wall = distance(x, z) < 1.3, edge = edge(x, z);
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, r = Math.hypot(dx, dz), along = Math.atan2(dz, dx) * radius;
		boolean round = r > 25 && r < 39 && dx < 12;
		double room = round ? along - ROOM * Math.floor(along / ROOM) : Math.floorMod(x + z, 8);
		c.own().set(0, wall ? PIETRA : "minecraft:polished_andesite").fill(1, TOP - 1, wall ? TUFO : AIR).set(TOP, wall ? PIETRA : LASTRE);
		if (edge) {
			c.set(TOP + 1, TUFO);
		}
		if (!wall) {
			if (room < (round ? 1 : 1.5) && v > 2.5) {
				c.fill(1, TOP - 1, BIANCO);
			} else if (Math.abs(room - ROOM / 2 - 0.5) < 0.5 && Math.floorMod(x * 3 + z, 4) == 0) {
				c.set(TOP - 1, LANTERNA);
			}
		} else if (Math.abs(room - ROOM / 2 - 0.5) <= 0.55) {
			boolean court = round && r < radius;
			if (court) {
				c.clear(1, 2).set(3, LISCIA); // each room opens onto the court
			} else {
				c.set(3, edge ? bars(!inside(x - 1, z) || !inside(x + 1, z)) : AIR);
			}
		}
		if (passage) {
			c.clear(1, 4).set(0, LASTRE);
			if (Math.abs(u) < 0.6 && Math.floorMod(Math.round(v), 5L) == 2) {
				c.set(4, LANTERNA).set(5, TUFO);
			}
		}
		turret(t, a, c);
	}

	/** The little turret over the entrance. */
	private void turret(int t, double a, Column c) {
		if (t >= 0 && t <= 3 && a <= 2) {
			c.fill(TOP + 1, TOP + 4, t == 0 || t == 3 || a == 2 ? TUFO : AIR).set(TOP + 5, cap());
		}
	}
}
