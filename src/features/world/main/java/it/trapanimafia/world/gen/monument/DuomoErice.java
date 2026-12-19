package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Real Duomo of Erice, the mother church Frederick III of Aragon wanted in 1314, of the bare stone of the mountain: a
 * wide front with a gable over its middle, merlons and pinnacles on every ledge, the rose window with its ten petals
 * between two small round ones; before it the porch of 1426, the "Gibbena", open on three sides under pointed arches.
 * Inside, three naves on pointed arches.
 */
final class DuomoErice extends Church {
	static final long OSM = 153424773L;
	/** The porch, a roof of its own in OSM. */
	private static final long GIBBENA = 551338227L;
	private static final int BODY = 7, WINGS = 10, HIGH = 14, GABLE = 4, ROSE = 11, PORCH = 9, DEEP = 7;

	private final int porchIndex;
	private final Hall hall;

	DuomoErice(List<Building> buildings, int index) {
		super(buildings, index);
		int found = -1;
		for (int b = 0; b < buildings.size() && found < 0; b++) {
			found = buildings.get(b).osmRef() == GIBBENA ? b : -1;
		}
		porchIndex = found;
		f = frame(6259.2, -1953.5, 6260.9, -1931.6, 56);
		front = new Front(this, f, 0, 0);
		if (front.rows() % 2 == 0) {
			front = new Front(this, f, 1, 0);
		}
		front.flatten(0, BODY);
		mid = f.width() / 2;
		hall = new Hall(4, f.width() / 2, WINGS, HIGH, 5, 41, 6, 0, 44, ERICE, 0.5);
	}

	@Override
	public int[] entrance() {
		return front.column(0, -DEEP);
	}

	@Override
	public int[] also() {
		return porchIndex < 0 ? new int[0] : new int[] {porchIndex};
	}

	@Override
	public int margin() {
		return 8;
	}

	@Override
	protected String tiles() {
		return COPPI_VECCHI;
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 5, 2);
	}

	private boolean porch(int x, int z) {
		int t = front.t(x, z);
		return t != FAR && t < 0 && t >= -DEEP && Math.abs(front.s(x, z)) <= 3;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || porch(x, z);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (porch(x, z)) {
			gibbena(t, s, a, c);
		} else if (t == 0 || t == 1) {
			c.own().set(0, CONCI);
			front(x, z, t, s, a, c);
		} else if (t != FAR && t < 0 && inside(x, z)) {
			c.own().set(0, RIQUADRI);
		} else if (inside(x, z)) {
			hall(x, z, hall, c);
			if (t == 2) {
				c.fill(WINGS, a <= BODY ? HIGH : WINGS, ERICE);
			} else if (edge(x, z)) {
				if (Math.abs(f.u(x, z) - mid) > 5) {
					merlons(x, z, c.top(), c); // along the flanks too
				} else {
					c.set(c.top(), CONCI); // the coping of the gable over the apse
				}
			}
		}
	}

	private static void merlons(int x, int z, int top, Column c) {
		if (Math.floorMod(x + z, 2) == 0) {
			c.set(top, CONCI).set(top + 1, CONCI);
		} else {
			c.set(top, CONCI);
		}
	}

	private void front(int x, int z, int t, double s, double a, Column c) {
		boolean body = a <= BODY, gable = a <= GABLE;
		int top = gable ? HIGH + 4 - (int) Math.floor(a / 2.5) : body ? HIGH : WINGS + (a > BODY + 2 ? 0 : 1);
		for (int y = 1; y <= top; y++) {
			c.set(y, hash(x, z, y) % 3 == 0 || body && a == BODY || a > BODY + 3 ? CONCI : ERICE);
		}
		c.set(HIGH, body ? CONCI : c.get(HIGH)).set(1, CONCI);
		boolean pinnacle = a == GABLE || a == BODY || s == front.snap(99) || s == front.snap(-99);
		if (t == 0) {
			if (pinnacle) {
				c.fill(top + 1, top + 2, CONCI).set(top + 3, "trapani_mafia:pietra_erice_muretto[north=none,south=none,west=none,east=none,up=true]");
			} else if (a == 0) {
				c.set(top + 1, CONCI).set(top + 2, "minecraft:iron_bars").set(top + 3, bars(front.alongZ())).set(top + 4, "minecraft:iron_bars"); // the iron cross
			} else {
				merlon(c, top, a % 2 == 1, CONCI);
			}
		}
		// the portal under the porch, its arches one inside the other
		portal(s, t, 1, 5, PIETRA, c);
		if (a == 3 && t == 0) {
			c.fill(1, 6, CONCI);
		}
		// the rose between the two round windows
		if (a <= 2) {
			for (int y = ROSE - 2; y <= ROSE + 2; y++) {
				int dy = Math.abs(y - ROSE);
				if (Math.max(a, dy) == 2) {
					c.set(y, a == 2 && dy == 2 ? ERICE : PIETRA);
				} else {
					c.set(y, t == 0 ? "trapani_mafia:rosone[facing=" + front.out + ",part=" + ((y - ROSE + 1) * 3 + 1 - (int) s) + "]" : VETRO);
				}
			}
		}
		if (a == 5) {
			c.set(ROSE, VETRO).set(ROSE - 1, PIETRA).set(ROSE + 1, PIETRA);
		} else if (a == 4 || a == 6) {
			c.set(ROSE, PIETRA);
		}
		if (a == BODY + 2 && s > 0) {
			c.set(3, bars(front.alongZ())).set(4, CONCI); // the small square window to the right
		}
	}

	private static void merlon(Column c, int top, boolean merlon, String stone) {
		c.set(top + 1, merlon ? stone : slab(stone, false));
		if (merlon) {
			c.set(top + 2, slab(stone, false));
		}
	}

	/** The porch: pillars at the corners, a pointed arch to the piazza and one to each side, a vault, merlons and two pinnacles. */
	private void gibbena(int t, double s, double a, Column c) {
		int d = -t; // 1 against the church, DEEP on the piazza
		boolean side = a == 3, face = d == DEEP, corner = side && (face || d == 1);
		c.own().set(0, LASTRE).fill(PORCH, PORCH, CONCI);
		double b = face ? a : Math.abs(d - (DEEP + 1) / 2.0); // from the middle of the arch
		if (corner) {
			c.fill(1, PORCH - 1, CONCI);
		} else if (side || face) {
			for (int y = 1; y < PORCH; y++) {
				boolean open = b <= 1 && y <= 6 || b <= 2 && y <= 5 || b == 0 && y == 7;
				c.set(y, open ? AIR : CONCI);
			}
		} else {
			// the ribs of the vault cross over the middle
			c.clear(1, PORCH - 2).set(PORCH - 1, CONCI);
			if (a == 2 || d == 2 || d == DEEP - 1) {
				c.set(PORCH - 2, CONCI);
			}
			if (a == 0 && d == 4) {
				c.set(PORCH - 2, LANTERNA);
			}
		}
		if (side || face) {
			boolean merlon = Math.floorMod((int) a + d, 2) == 0;
			if (corner && face) {
				c.fill(PORCH + 1, PORCH + 2, CONCI).set(PORCH + 3, "trapani_mafia:pietra_erice_muretto[north=none,south=none,west=none,east=none,up=true]");
			} else {
				merlon(c, PORCH, merlon, CONCI);
			}
		}
	}
}
