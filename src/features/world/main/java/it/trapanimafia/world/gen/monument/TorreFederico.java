package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The bell tower of the Duomo of Erice, a watchtower before the church was there: 28 metres on a base of eight, plain at
 * the foot, a loophole over the first ledge, then two storeys with a window of two lights under a wide arch carved in
 * zigzags, swallow-tailed merlons and the little arch of the bell on a corner. The steps go round the pillar in the middle
 * up to the terrace, as the hundred and ten real ones do.
 */
final class TorreFederico extends Monument {
	static final long OSM = 134772654L;
	private static final int HALF = 4, FIRST = 7, SECOND = 13, THIRD = 21, TOP = 28;

	private final int cx, cz;

	TorreFederico(List<Building> buildings, int index) {
		super(buildings, index);
		double[] m = shape.centroid();
		cx = (int) Math.floor(m[0] / 10);
		cz = (int) Math.floor(m[1] / 10);
	}

	@Override
	public int[] entrance() {
		return new int[] {cx + HALF, cz};
	}

	@Override
	public boolean covers(int x, int z) {
		return Math.abs(x - cx) <= HALF && Math.abs(z - cz) <= HALF;
	}

	@Override
	public Plaque plaque() {
		return new Plaque(cx + HALF + 1, 2, cz + 2, "east");
	}

	@Override
	protected void column(int x, int z, Column c) {
		int dx = x - cx, dz = z - cz, ax = Math.abs(dx), az = Math.abs(dz), in = HALF - Math.max(ax, az);
		if (in < 0) {
			return;
		}
		c.own().set(0, CONCI);
		if (in < 2) {
			wall(dx, dz, ax > az ? az : ax, in, ax > az, c);
		} else {
			c.clear(1, TOP - 1).set(TOP, LASTRE);
			if (in > 2) {
				c.fill(1, TOP - 1, ERICE); // the pillar in the middle
			} else {
				steps(dx, dz, c);
			}
		}
	}

	private void wall(int dx, int dz, int b, int in, boolean alongZ, Column c) {
		boolean corner = b == HALF;
		for (int y = 1; y <= TOP; y++) {
			c.set(y, corner || hash(dx, dz, y) % 4 == 0 || y == 1 ? CONCI : ERICE);
		}
		for (int ledge : new int[] {FIRST, SECOND, THIRD, TOP}) {
			c.set(ledge, CONCI);
		}
		if (dx >= HALF - 1 && dz == 0) {
			c.set(1, in == 0 ? door("dark_oak", "east", true, false) : AIR).set(2, in == 0 ? door("dark_oak", "east", false, false) : AIR).set(3, PIETRA);
		}
		if (b == 0) {
			c.fill(FIRST + 1, FIRST + 3, in == 0 ? bars(alongZ) : AIR); // the loophole
		}
		for (int floor : new int[] {SECOND, THIRD}) {
			// two lights with their little column, and round them the arch with its zigzags
			if (b <= 1) {
				c.fill(floor + 1, floor + 2, b == 0 ? in == 0 ? COLONNA : AIR : in == 0 ? VETRO : AIR).set(floor + 3, CONCI);
			}
			if (in == 0 && (b == 2 && floor + 3 <= TOP)) {
				c.fill(floor + 2, floor + 3, PIETRA);
			}
			if (in == 0 && b <= 1) {
				c.set(floor + 4, PIETRA).set(floor + 3, b == 0 ? PIETRA : ERICE);
			}
		}
		if (in == 0) {
			boolean merlon = (dx + dz & 1) == 0;
			c.set(TOP + 1, merlon ? CONCI : slab(CONCI, false));
			if (merlon) {
				c.set(TOP + 2, b == 0 || corner ? CONCI : slab(CONCI, false));
			}
		}
		// the little arch of the bell over the south-eastern corner
		if (dx >= HALF - 2 && dz == HALF) {
			if (dx == HALF - 1) {
				c.set(TOP + 1, CONCI).set(TOP + 2, AIR).set(TOP + 3, "minecraft:bell[attachment=ceiling,facing=south]").set(TOP + 4, CONCI).set(TOP + 5, slab(CONCI, false));
			} else {
				c.fill(TOP + 1, TOP + 4, CONCI).set(TOP + 5, CONCI);
			}
		}
	}

	/** The steps round the pillar, sunwise from the door: three to a side and a landing at each corner, twelve blocks a turn. */
	private void steps(int dx, int dz, Column c) {
		spiral(dx, dz, 0, TOP, 3, CONCI, c);
	}
}
