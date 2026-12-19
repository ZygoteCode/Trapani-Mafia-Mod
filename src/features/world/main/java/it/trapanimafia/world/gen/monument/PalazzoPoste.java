package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Palazzo delle Poste (Francesco La Grassa, 1924-27), on Piazza Vittorio Veneto, from its photographs: a foot of grey
 * marble, rusticated piers between the windows of the ground floor, wider windows on the first, pointed ones in round
 * recesses on the second; two pavilions that stand forward, each under a curved gable between two aerials; the porch in the
 * middle on pairs of columns, with the terrace over it. Inside, the round hall of the public with its ring of marble
 * columns and counters under the skylight of coloured glass.
 */
final class PalazzoPoste extends Palazzo {
	static final long OSM = 105517673L;
	private static final int FIRST = 6, SECOND = 11, TOP = 16, PAVILION = 18, HALL = 9; // 17 metres, 21 at the gables (laser)
	private static final String MARMO = "minecraft:polished_diorite", VENATO = "minecraft:polished_granite";
	private static final Storeys STOREYS = new Storeys(new int[] {FIRST, SECOND, TOP}, CREMA, MARMO, 2, LISCIA);

	private final int[] hall;

	PalazzoPoste(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, x1 = shape.maxX / 10.0, z0 = shape.minZ / 10.0;
		Frame f = frame(x1 - 3, z0, x0, z0 + 6.6, 24);
		front = new Front(this, f);
		if (front.rows() % 2 == 0) {
			front = new Front(this, f, 0, -1);
		}
		front.flatten(0, 12).flattenBoth(PAVILION, 5).flattenBoth(28, 4);
		hall = front.column(0, 15);
	}

	@Override
	public int margin() {
		return 5;
	}

	@Override
	public String title() {
		return "Palazzo delle Poste"; // OSM has the name of the office
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 9, 4);
	}

	private static boolean pavilion(double a) {
		return Math.abs(a - PAVILION) <= 4;
	}

	/** Blocks from the middle of the nearest window: one every five in the middle, every three in the pavilions and the wings. */
	private static double bay(double a) {
		return a <= 12 ? Math.abs(a - 5 * Math.rint(a / 5)) : Math.abs(a - 3 * Math.rint(a / 3)) + (a == 13 ? 9 : 0);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		int forward = t == FAR ? FAR : pavilion(a) ? t + 1 : t; // the pavilions stand a block forward
		if (forward == 0 || forward == 1) {
			c.own().set(0, MARMO);
			front(forward, s, a, c);
		} else if (t != FAR && forward < 0) {
			if (inside(x, z)) {
				c.own().set(0, LASTRE);
			}
			porch(forward, s, a, c);
			if (forward == -1) {
				c.set(TOP, mould(front.in));
				if (a > 7) {
					c.set(FIRST, cap());
				}
			}
		} else if (inside(x, z)) {
			storeys(x, z, STOREYS, c);
			hall(x - hall[0], z - hall[1], c);
			if (t != FAR && forward < 9 && a <= 1) {
				c.clear(1, 4).set(0, MARMO); // from the porch to the hall
			}
		}
	}

	private void front(int t, double s, double a, Column c) {
		double d = bay(a);
		boolean glass = d == 0 || a <= 12 && d == 1;
		for (int y = 1; y < TOP; y++) {
			c.set(y, y <= 2 ? MARMO : y < FIRST && d >= 1 && y % 2 == 0 ? LISCIA : CREMA);
		}
		c.set(FIRST, LISCIA).set(SECOND, LISCIA).set(TOP, LISCIA);
		if (glass) {
			String pane = t == 0 ? VETRO : AIR;
			c.fill(3, 4, pane).fill(FIRST + 2, FIRST + 3, pane).fill(SECOND + 1, SECOND + (d == 0 ? 3 : 2), pane);
			if (d == 1) {
				c.set(SECOND + 3, stairs("minecraft:smooth_sandstone", s - 5 * Math.rint(s / 5) > 0 ? front.right : front.left, true));
			}
		} else {
			c.set(SECOND + 3, BIANCO);
		}
		c.set(TOP - 1, d == 0 ? BIANCO : CREMA); // the white masks under the cornice
		// the door under the porch
		portal(s, t, c);
		// the curved gables of the pavilions between their aerials; a balustrade elsewhere
		double p = Math.abs(a - PAVILION);
		if (p <= 4) {
			int high = p <= 1 ? 4 : p <= 2 ? 3 : 2;
			c.fill(TOP + 1, TOP + high, p <= 1 && t == 0 ? BIANCO : CREMA).set(TOP + high + 1, p == 4 ? LISCIA : cap());
			if (p == 4 && t == 0) {
				c.set(TOP + 4, "minecraft:iron_bars").fill(TOP + 5, TOP + 6, "minecraft:iron_chain[axis=y]").set(TOP + 7, "minecraft:lightning_rod[facing=up]");
			}
		} else if (t == 0) {
			c.set(TOP + 1, d == 0 ? CREMA : balustrade(front.alongZ())).set(TOP + 2, d == 0 ? cap() : null);
		}
	}

	private void portal(double s, int t, Column c) {
		double a = Math.abs(s);
		if (a <= 1) {
			if (t == 0) {
				leaf(c, 1, front.out, s).fill(3, 4, VETRO);
			} else {
				c.clear(1, 4);
			}
			c.set(5, LISCIA);
		} else if (a == 2) {
			c.fill(1, 5, LISCIA);
		}
	}

	/** The porch on pairs of columns and corner piers, with the terrace and its balustrade. */
	private void porch(int t, double s, double a, Column c) {
		if (a > 7 || t < -5) {
			return;
		}
		c.own().set(0, MARMO);
		if (t == -5) {
			return; // the step before it
		}
		boolean edge = t == -4, pier = a >= 6 && (edge || a == 7);
		if (edge && (a == 2 || a == 3) || t == -4 && a >= 6) {
			c.set(1, MARMO).fill(2, FIRST - 2, a >= 6 ? CREMA : COLONNA).set(FIRST - 1, LISCIA);
		} else if (pier && t == -3) {
			c.fill(1, FIRST - 1, CREMA);
		} else {
			c.set(FIRST - 1, edge ? mould(front.in) : BIANCO);
			if (t == -2 && (a == 0 || a == 5)) {
				c.set(FIRST - 2, LANTERNA);
			}
		}
		c.set(FIRST, LISCIA);
		if (edge || a == 7) {
			c.set(FIRST + 1, a == 7 && edge || a == 2 && edge ? CREMA : balustrade(edge == front.alongZ()));
		}
	}

	/** The round hall: a ring of marble columns, the counters beyond it, the skylight of coloured glass over it. */
	private void hall(int dx, int dz, Column c) {
		double r = Math.hypot(dx, dz);
		if (r > HALL + 0.5) {
			return;
		}
		boolean way = dz < 0 && Math.abs(dx) <= 1;
		c.set(0, r < 2.2 ? VENATO : Math.floorMod(dx, 3) == 0 && Math.floorMod(dz, 3) == 0 ? VENATO : MARMO);
		c.clear(1, SECOND - 1);
		double angle = Math.atan2(dz, dx), step = Math.PI / 6, off = Math.abs(angle - step * Math.rint(angle / step)) * r;
		if (r > HALL - 0.5) {
			c.fill(1, SECOND - 1, BIANCO).set(FIRST, LISCIA);
			if (way) {
				c.clear(1, 4);
			}
		} else if (r > HALL - 1.5 && !way) {
			c.set(1, MARMO).set(2, "minecraft:polished_diorite_slab[type=bottom]"); // the counters along the wall
		} else if (Math.abs(r - 5.6) < 0.5 && off < 0.5 && !way) {
			c.set(1, MARMO).fill(2, FIRST + 1, VENATO).set(FIRST + 2, LISCIA);
		}
		if (r <= 6.2) {
			// the skylight, rings of white, blue and yellow panes; over it a well of light up to the roof
			String pane = r < 1.6 ? "yellow" : Math.floorMod((int) Math.floor(r) + (int) Math.round(angle / (Math.PI / 8)), 3) == 0 ? "light_blue" : r > 5 ? "cyan" : "white";
			c.set(SECOND, "minecraft:" + pane + "_stained_glass").clear(SECOND + 1, TOP - 1).set(TOP, VETRO);
			if (dx == 0 && dz == 0) {
				c.fill(FIRST + 1, SECOND - 1, "minecraft:iron_chain[axis=y]").set(FIRST, LANTERNA);
			}
		} else {
			c.set(SECOND, LISCIA);
		}
	}
}
