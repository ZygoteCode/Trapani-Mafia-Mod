package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The basilica and sanctuary of the Annunziata, from its photographs: the front of the fourteenth century in grey stone,
 * its gable over the great rose window with twelve little columns and the pointed portal with its carved mouldings; behind
 * it, taller, the plain nave of 1760, a single hall with columns along its walls; to the right, standing forward, the
 * baroque bell tower (1650) in golden stone: a base of grooved ashlar, three storeys with their cornices, the bells behind
 * their balustrades, urns at the corners and a spire. To the north the square Cappella dei Marinai with its dome of bare
 * stone, course over course.
 */
final class Annunziata extends Church {
	private static final int NAVE = 24, SHOULDER = 14, ROSE = 12; // the nave 25.5 metres, the tower 42 with its spire (laser)
	private static final int[] STOREYS = {12, 18, 25, 31};

	private final Hall hall;
	private final int[] tower, chapel;
	private final double chapelX0, chapelX1, chapelZ;

	Annunziata(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		double[] l = cornerNear(x0 + 3, z0 + 11), r = cornerNear(x0 + 3, z1 - 8), far = cornerNear(x1, z1 - 4);
		f = Frame.of(l[0], l[1], r[0], r[1], far[0] - r[0]);
		alongLeftWall(x0 + 47, z0 + 13, r); // the axis of the nave follows its northern wall, which is not square to the front
		// nineteen rows, the last one behind the tower, so that portal and rose have a middle
		front = new Front(this, Frame.of(l[0], l[1], r[0], r[1], 1), 0, 1).flatten(0, 99);
		hall = new Hall(0, 9.2, 12, NAVE, 6, f.depth() - 18, 6, 0, f.depth() - 13, PIETRA, 0.3);
		// the tower is nine by seven blocks, a little forward of the front
		tower = new int[] {(int) Math.floor(x0 + 4.7), (int) Math.floor(z1 - 3.9)};
		double[] a = cornerNear(x0 + 47, z0), b = cornerNear(x0 + 59, z0);
		chapelX0 = a[0];
		chapelX1 = b[0];
		chapelZ = l[1] + 1;
		chapel = new int[] {(int) Math.floor((a[0] + b[0]) / 2), (int) Math.floor((z0 + chapelZ) / 2)};
	}

	@Override
	public int margin() {
		return 4;
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 4, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int tx = x - tower[0], tz = z - tower[1];
		if (Math.abs(tx) <= 6 && Math.abs(tz) <= 5 && bellTower(tx, tz, c)) {
			return;
		}
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, PIETRA);
			front(t, s, a, c);
		} else if (t == -1) {
			relief(s, a, c);
		} else if (inside(x, z) && t != -2) {
			if (z < chapelZ && x >= chapelX0 - 1 && x <= chapelX1 + 1) {
				chapel(x, z, c);
				if (z == (int) Math.floor(chapelZ)) {
					// the wall of the nave, with the arch of the chapel through it
					for (int y = 1; y < NAVE; y++) {
						c.set(y, arch(x - chapel[0], 2, 5, y) ? AIR : PIETRA);
					}
					c.set(NAVE, LISCIA).set(NAVE + 1, cap());
				}
			} else {
				hall(x, z, hall, c);
				columns(x, z, c);
				if (t == 2) {
					c.fill(8, NAVE - 1, PIETRA).set(NAVE, LISCIA).set(NAVE + 1, cap()); // the nave is taller than its old front
				}
			}
		}
	}

	private void front(int t, double s, double a, Column c) {
		int top = a <= 5 ? 19 - (int) (a / 2) : SHOULDER;
		c.fill(1, top, PIETRA).set(top + 1, a <= 5 ? (int) a % 2 == 1 ? cap() : null : cap());
		// the portal with its pointed head and the mouldings round it, a little door at each side
		if (a <= 3) {
			if (a <= 1) {
				if (t == 0) {
					leaf(c, 1, front.out, s).fill(3, 5, LEGNO).set(6, a == 0 ? LEGNO : stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true));
				} else {
					c.clear(1, 6);
				}
				c.set(7, LISCIA);
			} else {
				c.fill(1, a == 2 ? 7 : 5, LISCIA);
			}
		}
		if (a > 4) {
			portal(s - Math.signum(s) * 7, t, 0, 3, LISCIA, c);
		}
		// the rose window: the piece of carved stone in the wall, a ring of smooth stone round it
		double dy;
		for (int y = ROSE - 2; y <= ROSE + 2; y++) {
			dy = Math.abs(y - ROSE);
			if (Math.max(a, dy) == 2 && Math.min(a, dy) < 2) {
				c.set(y, LISCIA);
			} else if (a <= 1 && dy <= 1) {
				c.set(y, t == 0 ? "trapani_mafia:rosone[facing=" + front.out + ",part=" + ((y - ROSE + 1) * 3 + 1 - (int) s) + "]" : AIR);
			}
		}
		if (t == 0 && a == 0) {
			c.set(top + 1, PIETRA).set(top + 2, cap()); // the little shrine on the gable
		}
	}

	private void relief(double s, double a, Column c) {
		if (a == 4) {
			c.fill(1, 7, PIETRA).set(8, LISCIA);
		} else if (a < 4) {
			c.set(8, LISCIA).set(7, a >= 2 ? stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true) : null);
			if (a == 3) {
				c.fill(1, 6, LISCIA);
			}
		}
	}

	/** The columns along the walls of the single nave. */
	private void columns(int x, int z, Column c) {
		double u = f.u(x, z) - mid, v = f.v(x, z);
		double near = hall.from() + 6 * Math.rint((v - hall.from()) / 6);
		int[] foot = f.column(mid + Math.signum(u) * 7.2, near);
		if (x == foot[0] && z == foot[1] && near >= hall.from() && near <= hall.to() && distance(x, z) >= 1.3) {
			c.set(1, LISCIA).fill(2, 12, COLONNA).set(13, LISCIA);
		}
	}

	/** The baroque tower on the grid: nine blocks by seven. */
	private boolean bellTower(int dx, int dz, Column c) {
		int ax = Math.abs(dx), az = Math.abs(dz), inset = Math.max(ax - 4, az - 3); // 0 the wall, 1 what stands out, -1 and less inside
		if (inset > 1) {
			return false;
		}
		int belfry = STOREYS[2], top = STOREYS[3];
		if (inset == 1) {
			if (ax == 5 && az == 4) {
				return false;
			}
			String wall = ax == 5 ? dx > 0 ? "west" : "east" : dz > 0 ? "north" : "south";
			for (int y : STOREYS) {
				c.set(y, mould(wall));
			}
			return true;
		}
		c.own().set(0, PIETRA);
		boolean wall = inset == 0, corner = ax == 4 && az == 3, face = dx == 0 || dz == 0;
		for (int y = 1; y <= top; y++) {
			c.set(y, !wall ? AIR : y < STOREYS[0] && y % 2 == 0 ? PIETRA : TUFO);
		}
		for (int y : STOREYS) {
			c.set(y, wall ? LISCIA : y == top ? "minecraft:smooth_stone" : SOLAIO);
		}
		if (wall) {
			// the pilasters of the third storey and its niches; the arches of the bells over their balustrades
			if (ax == 4 && az >= 2 || az == 3 && ax >= 3) {
				c.fill(STOREYS[1] + 1, STOREYS[2] - 1, LISCIA).fill(belfry + 1, top - 1, LISCIA);
			} else if (face) {
				c.fill(STOREYS[1] + 3, STOREYS[1] + 4, PIETRA).set(STOREYS[1] + 5, LISCIA);
			}
			boolean side = ax == 4 && az <= 1, front = az == 3 && ax <= 1;
			if (side || front) {
				int b = side ? az : ax;
				c.set(belfry + 1, balustrade(side)).clear(belfry + 2, top - 2);
				c.set(top - 2, b == 1 ? stairs("minecraft:smooth_sandstone", side ? dz > 0 ? "south" : "north" : dx > 0 ? "east" : "west", true) : AIR).set(top - 1, LISCIA);
			}
			c.set(top + 1, corner ? LISCIA : balustrade(ax == 4));
			if (corner) {
				c.set(top + 2, urn(dx < 0 ? "west" : "east"));
			}
		} else {
			if (dz == 0 && ax <= 2) {
				c.set(top - 1, "minecraft:iron_block");
				if (ax != 1) {
					c.set(top - 2, "minecraft:bell[attachment=ceiling,facing=west]");
				}
			}
			if (dx == 3 && dz == -2) {
				c.fill(1, belfry, "minecraft:ladder[facing=south]");
			}
			// the spire, course over course
			int high = Math.min((4 - ax) * 11 / 4, (3 - az) * 11 / 3);
			c.fill(top + 1, top + Math.max(1, high), PIETRA);
			if (dx == 0 && dz == 0) {
				c.set(top + 12, "minecraft:sandstone_wall").set(top + 13, "minecraft:lightning_rod[facing=up]");
			}
		}
		return true;
	}

	/** The Cappella dei Marinai: a cube of bare stone and its dome in rings. */
	private void chapel(int x, int z, Column c) {
		int dx = x - chapel[0], dz = z - chapel[1];
		boolean wall = distance(x, z) < 1.3;
		c.own().set(0, "minecraft:polished_diorite").fill(1, 10, wall ? TUFO : AIR).set(11, wall ? LISCIA : TUFO);
		if (wall) {
			c.set(12, cap());
			if (dx == 0 || dz == 0) {
				c.fill(5, 7, VETRO);
			}
		}
		double r = Math.hypot(dx, dz);
		if (r <= 4.5) {
			c.clear(1, 11);
			dome(dx, dz, new Dome(4, 12, 4, TUFO, false, 1), c);
		}
		if (dx == 0 && dz == 0) {
			c.set(10, LANTERNA).set(11, "minecraft:iron_chain[axis=y]").fill(12, 15, "minecraft:iron_chain[axis=y]");
		}
	}
}
