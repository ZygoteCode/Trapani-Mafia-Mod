package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo D'Alì, the town hall, on the square before the Poste, from its photographs (phase 33): the two lower rows of windows in smooth ashlar, small ones at the foot and over them those with a
 * round head; the great door between them as high as both, with the wicket one goes in by; the noble floor in pale plaster, brown shutters under blind arches, the balcony with its flags in the
 * middle, the name under the cornice; the court in the middle, open to the sky.
 * <p>
 * Its front crosses the grid at a slant, a step every two blocks: the windows and the piers go in pairs, each pair on a
 * plane of its own.
 */
final class PalazzoDAli extends Palazzo {
	static final long OSM = -14917017L;
	private static final int FIRST = 7, SECOND = 14, TOP = 21; // 22 metres with its parapet (laser)
	private static final String BUGNATO = "trapani_mafia:bugnato_liscio", INTONACO = "trapani_mafia:intonaco_paglierino";
	private static final Storeys STOREYS = new Storeys(new int[] {FIRST, SECOND, TOP}, INTONACO, BUGNATO, 6, PIETRA);
	/** How far from the middle the great door and the balcony go. */
	private static final int MIDDLE = 2;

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

	@Override
	protected String shutters() {
		return "marrone";
	}

	private void front(int t, double s, double a, Column c) {
		boolean middle = a <= MIDDLE;
		int k = (int) (a - 3) % 4; // pairs of blocks from the door outwards: pier, window, pier, window
		for (int y = 1; y < TOP; y++) {
			c.set(y, y < SECOND ? BUGNATO : INTONACO);
		}
		c.set(SECOND, PIETRA).set(TOP, PIETRA);
		if (t == 1) { // behind the face: the rooms look out, the way in goes on
			if (middle) {
				c.clear(1, a <= 1 ? 3 : 0).clear(SECOND + 1, a <= 1 ? SECOND + 3 : 0);
			} else if (k >= 2) {
				c.clear(2, 3).clear(FIRST + 1, FIRST + 4).clear(SECOND + 1, SECOND + 4);
			}
			return;
		}
		if (middle) {
			int right = (int) Math.round(MIDDLE - s);
			piece(c, 1, 9, 5, "portone_municipio", right);
			if (a <= 1) {
				piece(c, SECOND + 1, 5, 3, "finestra_municipio_grande", (int) Math.round(1 - s));
			}
			piece(c, SECOND + 6, 1, 5, "scritta_municipio", right);
		} else if (k >= 2) {
			int right = (k == 2) == s > 0 ? 1 : 0;
			piece(c, 2, 3, 2, "finestra_municipio_bassa", right);
			piece(c, FIRST, 6, 2, "finestra_municipio_arco", right);
			piece(c, SECOND + 1, 6, 2, "finestra_municipio", right);
		}
		c.set(TOP + 1, PIETRA);
	}

	/** A column of a piece of the front, {@code right} columns from its right end as one sees it from the square. */
	private void piece(Column c, int y, int rows, int wide, String id, int right) {
		for (int row = 0; row < rows; row++) {
			c.set(y + row, "trapani_mafia:" + id + "[facing=" + front.out + ",part=" + (wide * row + right) + "]");
		}
	}

	/** Before the front: the cornice, the balcony over the door on its corbels, with the flags, and two lanterns. */
	private void balcony(int t, double a, Column c) {
		if (t == -1) {
			c.set(TOP, mould(front.in));
			if (a == 4) {
				c.set(4, "trapani_mafia:lanterna_braccio[facing=" + front.out + "]");
			}
		}
		if (a > MIDDLE) {
			return;
		}
		if (t == -1 && a != 1) {
			c.set(SECOND - 1, stairs("minecraft:smooth_sandstone", front.in, true));
		}
		c.set(SECOND, LISCIA);
		if (t == -2) {
			c.set(SECOND + 1, balustrade(front.alongZ()));
		} else if (a == MIDDLE) {
			c.set(SECOND + 1, balustrade(!front.alongZ())).set(SECOND + 3, "trapani_mafia:bandiere_facciata[facing=" + front.out + "]");
		}
	}
}
