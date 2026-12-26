package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo D'Alì, the town hall, on the square before the Poste: the ground floor in smooth rustication with the great portal
 * under its balcony, over it two storeys of windows in round recesses between Ionic pilasters, a strong cornice with its
 * balustrade; the court in the middle, open to the sky.
 * <p>
 * Its front crosses the grid at a slant, a step every two blocks: the windows and the piers go in pairs, each pair on a
 * plane of its own.
 */
final class PalazzoDAli extends Palazzo {
	static final long OSM = -14917017L;
	private static final int FIRST = 7, SECOND = 14, TOP = 21; // 22 metres with its balustrade (laser)
	private static final Storeys STOREYS = new Storeys(new int[] {FIRST, SECOND, TOP}, CREMA, PIETRA, 5, LISCIA);

	/** The hall to the left of the way in, where the town receives (phase 29 [AR-22]): two windows, a number to take, benches along the wall. */
	private final Mobilia sportelli = new Mobilia();
	private static final int SALA_X0 = 37, SALA_X1 = 44, BANCO_Z = -88;

	PalazzoDAli(List<Building> buildings, int index) {
		super(buildings, index);
		sportelli.window(39, BANCO_Z, "south").window(43, BANCO_Z, "south").put("cartello_comune", 41, 3, BANCO_Z + 1, "south", 2, 1).put("eliminacode", SALA_X1, -84, "west").bench("panca_attesa", 39, -82, "north", 2).bench("panca_attesa", 42, -82, "north", 2)
				.put("bandiere_ufficio", SALA_X0, 1, BANCO_Z - 1, "south", 1, 2).put("schedario", SALA_X1, BANCO_Z - 1, "west").put("pianta_salotto", SALA_X0, -82, "north").block(40, FIRST - 1, -86, NEON).block(43, FIRST - 1, -84, NEON)
				.block(41, FIRST - 1, BANCO_Z - 1, NEON);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z1 = shape.maxZ / 10.0;
		Frame f = frame(x0 + 17, z1, x1, z1 - 20, 38);
		front = new Front(this, f);
		if (front.rows() % 2 == 0) {
			front = new Front(this, f, 0, -1);
		}
		front.flatten(0, 2);
		for (int a = 3; a + 1 <= (front.rows() - 1) / 2; a += 2) {
			front.flattenPairs(a, a + 1);
		}
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 3, 3);
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || court(x, z);
	}

	/** Inside the outer outline but not in the building. */
	private boolean court(int x, int z) {
		double[] m = {(shape.minX + shape.maxX) / 20.0, (shape.minZ + shape.maxZ) / 20.0};
		return !inside(x, z) && Math.hypot(x + 0.5 - m[0], z + 0.5 - m[1]) < 14;
	}

	/** Whether a place is in the hall where the town receives. */
	static boolean sala(int x, int z) {
		return x >= SALA_X0 && x <= SALA_X1 && z >= BANCO_Z - 1 && z <= -82;
	}

	@Override
	public List<int[]> posts() {
		return sportelli.posts();
	}

	@Override
	public List<int[]> guests() {
		return sportelli.guests();
	}

	@Override
	protected void column(int x, int z, Column c) {
		disegna(x, z, c);
		sportelli.column(x, z, c);
	}

	private void disegna(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, PIETRA);
			front(t, s, a, c);
		} else if (t == -1 || t == -2) {
			if (inside(x, z)) {
				c.own().set(0, LASTRE);
			}
			balcony(t, a, c);
		} else if (inside(x, z) && (t == FAR || t > 1)) {
			storeys(x, z, STOREYS, c);
			if (t != FAR && a <= 1 && t < 22) {
				c.clear(1, 4).set(0, LASTRE); // the way from the portal to the court
			}
		} else if (court(x, z) && (t == FAR || t > 1)) {
			c.own().set(0, CIOTTOLI);
		}
	}

	private void front(int t, double s, double a, Column c) {
		// pairs of blocks from the portal outwards: pier, window, pier, window
		boolean window = a >= 3 && (int) (a - 3) % 4 >= 2, inner = (int) (a - 3) % 2 == 0;
		for (int y = 1; y < TOP; y++) {
			c.set(y, y < FIRST ? y % 2 == 0 ? LISCIA : PIETRA : CREMA);
		}
		c.set(FIRST, LISCIA).set(SECOND, LISCIA).set(TOP, LISCIA);
		String pane = t == 0 ? VETRO : AIR;
		if (window) {
			c.fill(2, 4, pane).fill(FIRST + 1, FIRST + 4, pane).fill(SECOND + 2, SECOND + 4, pane);
			// the round heads of the recesses
			String head = stairs("minecraft:smooth_sandstone", inner == s > 0 ? front.left : front.right, true);
			c.set(FIRST + 4, head).set(FIRST + 5, LISCIA);
		} else if (a >= 3) {
			c.fill(FIRST + 1, SECOND - 1, inner ? LISCIA : CREMA).fill(SECOND + 1, TOP - 1, inner ? LISCIA : CREMA); // the pilasters
		} else {
			portal(s, t, a, c);
			c.fill(FIRST + 1, FIRST + 4, a <= 1 ? pane : LISCIA).fill(SECOND + 2, SECOND + 4, a <= 1 ? pane : LISCIA);
		}
		if (t == 0) {
			c.set(TOP + 1, window ? balustrade(front.alongZ()) : PIETRA);
			if (a <= 2) {
				c.set(TOP + 1, PIETRA).set(TOP + 2, a <= 1 ? PIETRA : cap()).set(TOP + 3, a <= 1 ? cap() : null); // the shield over the middle
			}
		}
	}

	private void portal(double s, int t, double a, Column c) {
		if (a <= 1) {
			if (t == 0) {
				leaf(c, 1, front.out, s).fill(3, 4, a == 0 ? LEGNO : null).set(3, LEGNO)
						.set(4, a == 0 ? LEGNO : stairs("minecraft:smooth_sandstone", s > 0 ? front.right : front.left, true));
			} else {
				c.clear(1, 4);
			}
			c.set(5, LISCIA);
		} else {
			c.fill(1, 5, LISCIA);
		}
	}

	/** The balcony over the portal on its two columns, and the cornice. */
	private void balcony(int t, double a, Column c) {
		if (t == -1) {
			c.set(TOP, mould(front.in));
		}
		if (a > 2) {
			return;
		}
		if (t == -1 && a == 2) {
			c.set(1, LISCIA).fill(2, FIRST - 2, COLONNA).set(FIRST - 1, LISCIA);
		}
		c.set(FIRST, LISCIA);
		if (t == -2) {
			c.set(FIRST + 1, balustrade(front.alongZ()));
		} else if (a == 2) {
			c.set(FIRST + 1, balustrade(!front.alongZ()));
		}
	}
}
