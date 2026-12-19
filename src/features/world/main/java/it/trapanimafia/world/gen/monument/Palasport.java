package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The sports hall of Piazzale Ilio, designed in 1986 by the engineer Antonio Rizzo and opened in 1991 (Wikipedia, PalaIlio): a drum of
 * bare concrete seventy-five metres wide, its upper band hanging out over the lower wall; twelve pylons round it with their white
 * masts and the cables that hold the roof, a shallow cone of green sheets with a lantern of glass in the middle; four doors under
 * long concrete canopies and, on two sides, the towers of the stairs. Inside, an ellipse of steps goes down to the floor of the
 * basketball court. The measures are those of the outline in OSM, the heights read on the photographs of Wikimedia Commons.
 */
final class Palasport extends Monument {
	static final long OSM = 105432015L;
	private static final String CEMENTO = "trapani_mafia:cemento_vista", VERDE = "trapani_mafia:lamiera_verde", ACCIAIO = "trapani_mafia:acciaio_bianco",
			CAVO = "minecraft:iron_chain[axis=y]", PAVIMENTO = "trapani_mafia:graniglia", PARQUET = "minecraft:birch_planks", BORDO = "minecraft:crimson_planks",
			LANTERNINO = "minecraft:black_stained_glass", LUCERNARIO = "minecraft:light_gray_stained_glass";
	/** The last course of the drum, the top of the masts, how many rows of steps there are. */
	private static final int DRUM = 13, MAST = 27, ROWS = 8;
	/** The half axes of the floor, and where the main door is: the way to it comes from Largo Ilio. */
	private static final double LONG = 20.5, SHORT = 13.5;
	private static final int DOOR_X = 1053, DOOR_Z = 361;

	private final double cx, cz, r, wall, doors;
	/** The masts and the cables: the lowest and the highest block of each column. */
	private final Map<Long, int[]> masts = new HashMap<>(), cables = new HashMap<>();

	Palasport(List<Building> buildings, int index) {
		super(buildings, index);
		double[] c = shape.centroid();
		cx = c[0] / 10;
		cz = c[1] / 10;
		r = Math.sqrt(shape.areaSquareMetres() / Math.PI);
		wall = r - 2.6;
		doors = angle(DOOR_X + 0.5 - cx, DOOR_Z + 0.5 - cz);
		for (int k = 0; k < 12; k++) {
			masts.put(at(k, r + 0.2), new int[] {DRUM + 2, MAST});
			// outwards a steep cable to the tip of the pylon, inwards one that goes down on the roof
			cables.put(at(k, r + 1.2), new int[] {DRUM + 7, MAST - 1});
			cables.put(at(k, r + 2.2), new int[] {DRUM + 2, DRUM + 6});
			for (int i = 1; i <= 10; i++) {
				cables.putIfAbsent(at(k, r + 0.2 - i * 1.15), new int[] {MAST - i, MAST - i});
			}
		}
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** The column {@code d} blocks from the middle on the axis of a pylon. */
	private long at(int pylon, double d) {
		double a = Math.toRadians(pylon * 30);
		return key((int) Math.floor(cx + Math.cos(a) * d), (int) Math.floor(cz + Math.sin(a) * d));
	}

	private static double angle(double dx, double dz) {
		double a = Math.toDegrees(Math.atan2(dz, dx));
		return a < 0 ? a + 360 : a;
	}

	@Override
	public String name() {
		return "palasport";
	}

	@Override
	public String title() {
		return "Palasport di Trapani";
	}

	@Override
	public int[] entrance() {
		return new int[] {DOOR_X, DOOR_Z};
	}

	@Override
	public int margin() {
		return 8;
	}

	private double far(int x, int z) {
		return Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
	}

	/** Whether a column is on the circle {@code w} blocks from the middle: the last one inside it. */
	private boolean ring(int x, int z, double w) {
		return far(x, z) <= w && (far(x + 1, z) > w || far(x - 1, z) > w || far(x, z + 1) > w || far(x, z - 1) > w);
	}

	/** How far aside one is from the nearest of some axes {@code step} degrees apart, the first at {@code first}; positive sunwise. */
	private static double aside(double d, double a, double first, double step) {
		double off = Math.floorMod((long) Math.round((a - first) * 1000), (long) (step * 1000)) / 1000.0;
		return d * Math.sin(Math.toRadians(off > step / 2 ? off - step : off));
	}

	/** The side of the blocks one looks at from the middle. */
	private static String outwards(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
	}

	@Override
	protected void column(int x, int z, Column c) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = Math.hypot(dx, dz), a = angle(dx, dz);
		if (d > r + 8) {
			return;
		}
		double pylon = aside(d, a, 0, 30), door = aside(d, a, doors, 90);
		if (inside(x, z)) {
			c.own();
			hall(x, z, dx, dz, d, pylon, door, c);
		} else {
			canopy(d, aside(d, a, 45, 90), door, c);
			stairs(dx, Math.abs(dz) - r, c);
		}
		pylons(x, z, dx, dz, d, pylon, c);
	}

	// ------------------------------------------------------------------ the drum, the roof, the inside

	private void hall(int x, int z, double dx, double dz, double d, double pylon, double door, Column c) {
		c.set(0, d > wall ? "trapani_mafia:marciapiede" : PAVIMENTO);
		// the roof: half a block every four
		int halves = (int) Math.floor(Math.max(0, r - 1 - Math.max(d, 9)) * 0.27);
		int y = DRUM + halves / 2;
		if (d < 9.5) {
			if (ring(x, z, 9.5)) {
				c.fill(y, y + 3, LANTERNINO).set(y + 4, slab(VERDE, false));
			} else {
				c.set(y + 3, d > 8 ? CEMENTO : LUCERNARIO);
			}
		} else {
			c.set(y, VERDE);
			if (halves % 2 != 0) {
				c.set(y + 1, slab(VERDE, false));
			}
			if (Math.abs(pylon) < 0.6 && d < wall && d > 10) {
				c.set(y - 1, stairs(VERDE, outwards(dx, dz), true)); // the beams that carry the roof
			}
			if (Math.abs(d - 21) < 0.6 && Math.floorMod((int) Math.round(angle(dx, dz)), 10) < 5) {
				c.set(y - 1, "minecraft:sea_lantern");
			}
		}
		if (edge(x, z)) {
			// the two bands that hang out, the dark joint between them, the coping
			c.fill(8, DRUM, CEMENTO).set(10, "trapani_mafia:cemento_facciata").set(DRUM + 1, "trapani_mafia:copertina");
			return;
		}
		if (d > wall) {
			c.set(8, CEMENTO); // the gallery behind them
			return;
		}
		if (ring(x, z, wall)) {
			lower(dx, dz, door, c);
			return;
		}
		steps(dx, dz, d, pylon, door, c);
	}

	/** The wall at the street: concrete, the doors, and between the towers the white panels with their gratings. */
	private static void lower(double dx, double dz, double door, Column c) {
		c.fill(1, 7, CEMENTO);
		if (Math.abs(door) <= 1.6) {
			c.clear(1, 3);
		} else if (Math.abs(dx) < 6.5) {
			c.fill(1, 3, Math.abs(Math.abs(dx) - 3.5) < 1.1 ? "minecraft:iron_bars[east=true,west=true]" : ACCIAIO);
		}
	}

	/** The floor with its court, and the steps round it, with their seats, their aisles and the passages under them. */
	private void steps(double dx, double dz, double d, double pylon, double door, Column c) {
		double cos = dx / Math.max(d, 0.01), sin = dz / Math.max(d, 0.01), floor = 1 / Math.sqrt(cos * cos / (LONG * LONG) + sin * sin / (SHORT * SHORT));
		if (d < floor) {
			double u = Math.abs(dx), v = Math.abs(dz);
			boolean lane = u > 8.2 && u <= 14 && v <= 2.5, middle = Math.hypot(dx, dz) < 1.9;
			if (u <= 16.5 && v <= 9.6) {
				c.set(0, u <= 14 && v <= 7.6 && !lane && !middle ? PARQUET : BORDO);
			}
			if (Math.floor(dz + 0.5) == 0 && u > 14 && u <= 15) {
				// the stand of the basket, its arm over the court
				for (int part = 0; part < 4; part++) {
					c.set(1 + part, "trapani_mafia:canestro[facing=" + (dx > 0 ? "west" : "east") + ",part=" + part + "]");
				}
			}
			return;
		}
		int row = row(d, floor), top = 1 + row;
		c.fill(1, top, CEMENTO);
		String out = outwards(dx, dz);
		if (Math.abs(pylon) < 1) {
			if (row(d - 1, floor) < row) {
				c.set(top, stairs(CEMENTO, out, false));
			}
		} else if (row(d + 1, floor) > row || row == ROWS - 1 && d + 1 > wall - 1) {
			boolean side = Math.abs(dz) > Math.abs(dx);
			c.set(top + 1, "trapani_mafia:seggiolino_" + (side && Math.abs(dx) < 10 ? "giallo" : side ? "verde" : "bianco") + "[facing=" + opposite(out) + "]");
		}
		if (Math.abs(door) <= 1.6) {
			// the passage to the floor: open between the first steps, under the others
			if (top >= 4) {
				c.clear(1, 3);
			} else {
				c.clear(1, top + 1);
			}
		}
	}

	private int row(double d, double floor) {
		return d < floor ? -1 : (int) Math.min(ROWS - 1, (d - floor) / (wall - 0.4 - floor) * ROWS);
	}

	// ------------------------------------------------------------------ outside

	/** A long canopy of concrete over a door, its edge as high as a man, on two walls. */
	private void canopy(double d, double across, double door, Column c) {
		if (d > r + 5 || Math.abs(across) > 8) {
			return;
		}
		boolean side = Math.abs(across) > 7, front = d > r + 4;
		c.set(0, "trapani_mafia:marciapiede").set(5, CEMENTO);
		if (side || front) {
			c.fill(5, 7, CEMENTO);
		}
		if (side) {
			c.fill(1, 4, CEMENTO);
		}
	}

	/** The two towers of the stairs on the north side and on the south one: a pillar, and the landings that come out of it. */
	private static void stairs(double dx, double out, Column c) {
		double u = Math.abs(Math.abs(dx) - 9.5);
		if (u > 2.6 || out < -2 || out > 4.6) {
			return;
		}
		boolean core = u < 1.1 && out < 2.5, rim = u > 1.6 || out > 3.6;
		c.set(0, "trapani_mafia:marciapiede");
		for (int y = 4; y <= 12; y += 4) {
			c.set(y, CEMENTO);
			if (rim) {
				c.set(y + 1, CEMENTO);
			}
		}
		if (core) {
			c.fill(1, DRUM + 1, CEMENTO);
		}
	}

	/** The twelve pylons, their heads that open like a hand, the white masts, the cables. */
	private void pylons(int x, int z, double dx, double dz, double d, double pylon, Column c) {
		double s = Math.abs(pylon);
		if (s < 1.2 && d > wall + 0.6 && d < r + 0.8) {
			c.fill(1, DRUM - 1, CEMENTO);
		}
		if (s < 1.7 && d > r - 1.4 && d < r + 2.8) {
			c.fill(DRUM, DRUM + 1, CEMENTO);
			if (d > r + 0.8 && s < 1.2) {
				c.set(DRUM - 1, stairs(CEMENTO, opposite(outwards(dx, dz)), true));
			}
		}
		int[] mast = masts.get(key(x, z)), cable = cables.get(key(x, z));
		if (mast != null) {
			c.fill(mast[0], mast[1], ACCIAIO);
		} else if (cable != null) {
			c.fill(cable[0], cable[1], CAVO);
		}
	}
}
