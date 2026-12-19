package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The churches of the fourteenth century with a gabled front (a capanna) round a great rose window, plain walls and a
 * single nave: Sant'Agostino, all that is left of the church of the Templars and then of the Augustinians after the bombs
 * of 1943, with its rose of twelve little columns and crossed arches; San Domenico, whose rose keeps only its carved ring,
 * with the bell tower of the early fifteenth century to the north of the apse.
 */
final class Capanna extends Church {
	/**
	 * What tells one from the other.
	 *
	 * @param flat     blocks on each side of the middle of the front kept on one plane
	 * @param shoulder the height of the front at its corners
	 * @param slope    of the gable
	 * @param rose     the height of the middle of the rose window
	 * @param tracery  the piece of carved stone in the rose; otherwise a blind disc of plaster
	 * @param niche    a figure in the gable of the portal
	 * @param worn     one block in so many of a darker stone, as the years left it
	 */
	private record Kind(int flat, int shoulder, double slope, int rose, boolean tracery, boolean niche, int worn) {
	}

	private final Kind kind;
	private final Hall hall;
	private final int[] tower;

	private Capanna(List<Building> buildings, int index, Kind kind) {
		super(buildings, index);
		this.kind = kind;
		double x0 = shape.minX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		if (kind.tracery) {
			frontBetween(x0 + 7, z0, x0, z1 - 16, 32); // Sant'Agostino, on the piazzetta of the fountain of Saturno
			alongLeftWall(x0 + 35, z0 + 16, cornerNear(x0, z1 - 16));
			tower = null;
		} else {
			frontBetween(x0, z0 + 16, x0 + 5, z1, 46); // San Domenico
			tower = new int[] {(int) Math.floor(x0 + 21.5), (int) Math.floor(z0 + 4.5)};
		}
		front.flatten(0, kind.flat);
		hall = new Hall(0, mid, 9, kind.shoulder - 1, 6, f.depth() - 12, 5, 0, f.depth() - 10, PIETRA, kind.slope);
	}

	static Capanna santAgostino(List<Building> buildings, int index) {
		return new Capanna(buildings, index, new Kind(4, 15, 0.5, 13, true, true, 7));
	}

	static Capanna sanDomenico(List<Building> buildings, int index) {
		return new Capanna(buildings, index, new Kind(3, 14, 0.6, 12, false, false, 5));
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
			front(x, z, t, s, a, c);
		} else if (t == -1) {
			if (inside(x, z)) {
				c.own().set(0, LASTRE);
			}
			relief(s, a, c);
		} else if (t != FAR && t < 0 && inside(x, z)) {
			c.own().set(0, LASTRE);
		} else if (inside(x, z)) {
			double u = Math.abs(f.u(x, z) - mid);
			if (tower != null && u > hall.half() + 0.4 && f.v(x, z) > 8) {
				annex(x, z, 7, u < hall.half() + 1.4, PIETRA, c);
			} else {
				hall(x, z, hall, c);
				if (t == 2) {
					c.fill(8, hall.naveTop(), PIETRA);
				}
			}
		}
		if (tower != null) {
			bellTower(x - tower[0], z - tower[1], c);
		}
	}

	private void front(int x, int z, int t, double s, double a, Column c) {
		double half = (front.rows() - 1) / 2.0;
		int top = kind.shoulder + (int) Math.round((half - a) * kind.slope);
		for (int y = 1; y <= top; y++) {
			c.set(y, hash(x, z, y) % kind.worn == 0 ? TUFO : PIETRA);
		}
		c.set(top + 1, cap());
		portal(s, t, 1, 5, LISCIA, c);
		// the rose: the carved piece or the blind disc, and round it two rings of stone, the outer one without its corners
		for (int y = kind.rose - 3; y <= kind.rose + 3; y++) {
			double dy = Math.abs(y - kind.rose), m = Math.max(a, dy), n = Math.min(a, dy);
			if (m <= 1) {
				c.set(y, !kind.tracery ? BIANCO : t == 0 ? "trapani_mafia:rosone[facing=" + front.out + ",part=" + ((y - kind.rose + 1) * 3 + 1 - (int) s) + "]" : AIR);
			} else if (m == 2 || m == 3 && n <= 1 && kind.tracery) {
				c.set(y, m == 2 ? LISCIA : t == 0 ? "minecraft:cut_sandstone" : PIETRA);
			}
		}
	}

	/** The gable over the portal on its slender pillars, with a figure in it. */
	private void relief(double s, double a, Column c) {
		if (a == 2) {
			c.set(1, LISCIA).fill(2, 5, COLONNA).set(6, LISCIA);
		}
		if (a <= 3) {
			c.set(a == 3 ? 6 : 8 - (int) a, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
			if (a == 0) {
				c.set(8, cap());
			}
		}
		if (a == 1 || a == 0 && !kind.niche) {
			c.set(6, LISCIA);
		} else if (a == 0) {
			c.set(6, AIR);
		}
	}

	/** The bell tower of San Domenico, plain and square. */
	private void bellTower(int dx, int dz, Column c) {
		int a = Math.max(Math.abs(dx), Math.abs(dz));
		if (a > 3) {
			return;
		}
		if (a <= 2) {
			c.own().set(0, PIETRA).fill(1, 10, a == 2 ? PIETRA : AIR).set(6, a == 2 ? LISCIA : SOLAIO);
			if (a == 2 && (dx == 0 || dz == 0)) {
				c.set(9, VETRO);
			}
		}
		if (belfry(dx, dz, 2, 11, 16, PIETRA, front.out, c) && a <= 2) {
			onion(dx, dz, 17, new double[] {2.3, 1.5, 1}, TUFO, false, c); // twenty metres in all (laser)
		}
	}
}
