package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.List;

/**
 * The old maritime station at the root of the Molo Sanità, from its photographs: two low buildings of two storeys one behind the other, travertine below and cream plaster above, cut into bays by white ribs
 * that go up to the flat roof, little square windows two by two, a railing round the terrace. One goes in from the road, into the hall with the ticket windows and the benches of who waits for the islands.
 */
final class StazioneMarittima extends Monument {
	static final long OSM = 105355377L, REAR = 105355370L;
	private static final String BELOW = "trapani_mafia:travertino", ABOVE = CREMA, RIB = "trapani_mafia:intonaco_bianco", PANE = "minecraft:gray_stained_glass";
	private static final int FIRST = 4, TOP = 8;
	/** How long a bay is, more or less: each side has a whole number of them. */
	private static final double BAY = 7;

	private final int rear;
	private final Polygon2 other;
	private final List<int[]> posts = new ArrayList<>(), guests = new ArrayList<>();

	StazioneMarittima(List<Building> buildings, int index) {
		super(buildings, index);
		int found = -1;
		for (int b = 0; b < buildings.size(); b++) {
			found = buildings.get(b).osmRef() == REAR ? b : found;
		}
		rear = found;
		other = found < 0 ? null : buildings.get(found).shape();
		for (int k = 0; k < 2; k++) {
			posts.add(new int[] {-531 + k * 4, 411, 0});
		}
		for (int k = 0; k < 4; k++) {
			guests.add(new int[] {-531 + k * 2, 403, k % 2 == 0 ? 2 : 0, 1});
		}
	}

	@Override
	public int[] also() {
		return rear < 0 ? new int[0] : new int[] {rear};
	}

	@Override
	public String title() {
		return "Stazione Marittima";
	}

	@Override
	public int margin() {
		return 60; // as far as the end of the other building
	}

	@Override
	public int[] entrance() {
		return new int[] {-526, 397};
	}

	@Override
	public Plaque plaque() {
		return new Plaque(-523, 2, 397, "north");
	}

	private boolean in(int x, int z) {
		return inside(x, z) || other != null && other.containsBlock(x, z);
	}

	@Override
	public boolean covers(int x, int z) {
		return in(x, z);
	}

	@Override
	public List<int[]> posts() {
		return posts;
	}

	@Override
	public List<int[]> guests() {
		return guests;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!in(x, z)) {
			return;
		}
		boolean wall = rim(x, z) && !(in(x, z - 1) && in(x, z + 1) && in(x - 1, z) && in(x + 1, z));
		c.own().set(0, wall ? BELOW : "trapani_mafia:marmo").set(TOP, wall ? RIB : "trapani_mafia:terrazza_guaina");
		if (rim(x, z)) {
			c.set(TOP + 1, "minecraft:iron_bars[north=" + rim(x, z - 1) + ",south=" + rim(x, z + 1) + ",west=" + rim(x - 1, z) + ",east=" + rim(x + 1, z) + "]");
		}
		if (wall) {
			wall(x, z, c);
			return;
		}
		c.clear(1, TOP - 1);
		boolean hall = inside(x, z) && z < 415;
		if (!hall) {
			c.set(FIRST, SOLAIO);
			int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, 8);
			if (mx == 0 && mz != 4 || mz == 0 && mx != 4) {
				c.fill(1, FIRST - 1, BIANCO).fill(FIRST + 1, TOP - 1, BIANCO);
			} else if (mx == 4 && mz == 4) {
				c.set(FIRST - 1, LANTERNA).set(TOP - 1, LANTERNA);
			}
			return;
		}
		// the hall: as high as the building, the ticket windows across it, benches before them
		if (z == 410 && x >= -533 && x <= -524) {
			int k = Math.floorMod(x + 533, 4);
			if (k < 2) {
				c.set(1, "trapani_mafia:sportello[facing=north,part=" + k + "]").set(2, "trapani_mafia:sportello[facing=north,part=" + (k + 2) + "]");
			} else {
				c.set(1, BELOW).set(2, PANE);
			}
		} else if (z == 403 && x >= -531 && x <= -525) {
			if (Math.floorMod(x, 2) == 1) {
				c.set(1, "trapani_mafia:sedia_moderna[facing=" + (Math.floorMod(x, 4) == 1 ? "south" : "north") + "]");
			}
		} else if (Math.floorMod(x, 4) == 1 && Math.floorMod(z, 5) == 1) {
			c.set(TOP - 1, "trapani_mafia:plafoniera_neon[facing=north,lit=true]");
		}
	}

	/** Whether the column is on the border of the two buildings, corners of its steps too: the railing that runs along it has no gaps. */
	private boolean rim(int x, int z) {
		if (!in(x, z)) {
			return false;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (!in(x + dx, z + dz)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Where the column is along the side of the outline it is nearest to, as a part of its bay: from 0, the middle of a rib, to 1, that of the next. */
	private double bay(int x, int z) {
		Polygon2 p = inside(x, z) ? shape : other;
		double px = x + 0.5, pz = z + 0.5, best = Double.MAX_VALUE, bay = 0;
		int n = p.ringX(0).length;
		for (int k = 0; k < n; k++) {
			double ax = p.ringX(0)[k] / 10.0, az = p.ringZ(0)[k] / 10.0, bx = p.ringX(0)[(k + 1) % n] / 10.0, bz = p.ringZ(0)[(k + 1) % n] / 10.0, length = Math.hypot(bx - ax, bz - az);
			if (length < 0.5) {
				continue;
			}
			double s = Math.clamp(((px - ax) * (bx - ax) + (pz - az) * (bz - az)) / length, 0, length);
			double d = Math.hypot(ax + (bx - ax) * s / length - px, az + (bz - az) * s / length - pz);
			if (d < best) {
				best = d;
				bay = s / length * Math.max(1, Math.round(length / BAY)) % 1;
			}
		}
		return bay;
	}

	/** Travertine below, cream plaster above, between the ribs; in each bay three little windows on both floors; on the side of the road the glass of the way in. */
	private void wall(int x, int z, Column c) {
		double bay = bay(x, z);
		c.fill(1, FIRST - 1, BELOW).fill(FIRST, TOP - 1, ABOVE);
		int[] door = entrance();
		if (!in(x, z - 1) && Math.abs(x - door[0]) <= 2 && Math.abs(z - door[1]) <= 2) {
			c.fill(1, 4, "minecraft:light_gray_stained_glass");
			if (x == door[0] && z == door[1]) {
				leaf(c, 1, "north", 0);
			}
		} else if (bay < 0.08 || bay > 0.92) {
			c.fill(1, TOP, RIB);
		} else if (Math.abs(bay - 0.22) < 0.08 || Math.abs(bay - 0.5) < 0.08 || Math.abs(bay - 0.78) < 0.08) {
			c.set(FIRST - 1, PANE).set(TOP - 2, PANE);
		}
	}
}
