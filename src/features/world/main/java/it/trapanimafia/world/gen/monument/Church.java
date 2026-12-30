package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * What the churches of Trapani share behind their fronts: the nave between its aisles on rows of pillars, the barrel
 * vault, the transept, benches and a plain altar; the dome of majolica with its ribs of stone and its lantern; the head
 * of a bell tower; the portals. No holy images anywhere: statues are plain draped figures.
 * <p>
 * The body is measured in metres along the axis of the church ({@link Frame}), because a nave 40 metres long cannot
 * follow the grid; the fronts in rows of blocks ({@link Front}); domes and belfries, which are round or square whatever
 * the church does, stand straight on the grid so that they come out whole.
 */
abstract class Church extends Monument {
	protected Frame f;
	protected Front front;
	protected double mid;

	protected Church(List<Building> buildings, int index) {
		super(buildings, index);
	}

	/** The front between two corners of the outline, left and right as seen from the street, and the depth of the church. */
	protected final void frontBetween(double leftX, double leftZ, double rightX, double rightZ, double depth) {
		f = frame(leftX, leftZ, rightX, rightZ, depth);
		front = new Front(this, f);
		mid = f.width() / 2;
	}

	/**
	 * Turns the body along its left wall, from the left corner of the front to the corner of the outline nearest to a point:
	 * a church of the old town is seldom square to its front.
	 *
	 * @param right the right corner of the front: how far it lies from that wall is the width of the body
	 */
	protected final void alongLeftWall(double farX, double farZ, double[] right) {
		double[] far = cornerNear(farX, farZ);
		double run = Math.hypot(far[0] - f.x(), far[1] - f.z()), dx = (far[0] - f.x()) / run, dz = (far[1] - f.z()) / run;
		f = new Frame(f.x(), f.z(), -dz, dx, (f.x() - right[0]) * dz - (f.z() - right[1]) * dx, f.depth());
		mid = f.width() / 2;
	}

	@Override
	public int[] entrance() {
		return front.column(0, 0);
	}

	// ------------------------------------------------------------------ the body

	/**
	 * The body of a church behind its front, in metres from the front.
	 *
	 * @param nave     from the axis of the church to its pillars; 0 for a single hall as wide as the church
	 * @param half     from the axis to the outer walls
	 * @param aisleTop height of the terrace over the aisles
	 * @param naveTop  height of the cornice of the nave, where the roof starts
	 * @param from     the first pillar
	 * @param to       the last pillar
	 * @param bay      from a pillar to the next
	 * @param cross    where the transept starts, as high as the nave and as wide as the church; 0 for none
	 * @param choir    where the transept ends and the choir starts (without a transept, where the choir starts)
	 * @param wall     the stone of the outer walls
	 * @param slope    how steep the roof of tiles over the nave is, in metres up for a metre in; 0 for a terrace
	 */
	protected record Hall(double nave, double half, int aisleTop, int naveTop, double from, double to, double bay, double cross, double choir, String wall,
						  double slope) {
		boolean tiles() {
			return slope > 0;
		}
	}

	private static final double WALL = 0.75;
	/** Height where the arches between the pillars start. */
	private static final int SPRING = 5;

	protected final void hall(int x, int z, Hall h, Column c) {
		double u = f.u(x, z) - mid, v = f.v(x, z), a = Math.abs(u);
		boolean outer = distance(x, z) < 1.3, transept = h.cross > 0 && v > h.cross && v < h.choir, choir = v >= h.choir;
		c.own().set(0, Math.floorMod(x + z, 2) == 0 ? "minecraft:polished_diorite" : "minecraft:polished_andesite");
		double near = h.from + h.bay * Math.max(0, Math.min(Math.rint((h.to - h.from) / h.bay), Math.rint((v - h.from) / h.bay)));
		double middle = Math.abs(h.bay / 2 - Math.abs(v - h.from - h.bay * Math.rint((v - h.from) / h.bay))); // from the middle of the bay
		int cornice = h.naveTop;
		boolean window = v > f.depth() - 2.5 ? a <= 1.2 : middle <= 0.6; // one in each bay, one in the middle of the end wall
		if (transept || h.nave <= 0) {
			c.fill(1, cornice - 1, outer ? h.wall : AIR).set(cornice, outer ? LISCIA : LASTRE);
			if (outer) {
				c.set(cornice + 1, cap());
				if (window) {
					c.fill(cornice - 6, cornice - 4, VETRO);
				}
				return;
			}
			vault(c, a, h.half - 1, cornice, transept ? BIANCO : Math.abs(v - near) < 0.6 ? LISCIA : BIANCO);
			if (transept && a > h.nave && Math.min(v - h.cross, h.choir - v) < 1.1) {
				c.fill(h.aisleTop - 1, cornice - 1, h.wall); // over the arch into the aisles, whose roof is lower
			}
			if (h.nave <= 0 && h.tiles()) {
				roof(c, cornice, h.half - 1 - a, h);
			}
			furnish(x, z, u, v, h, c);
			return;
		}
		if (a > h.nave + WALL) {
			// the aisles, their windows and the terrace over them
			c.fill(1, h.aisleTop - 1, outer ? h.wall : AIR).set(h.aisleTop, outer ? LISCIA : LASTRE);
			if (outer) {
				c.set(h.aisleTop + 1, cap());
				if (window) {
					c.fill(5, 6, VETRO);
				}
			} else {
				c.set(h.aisleTop - 1, BIANCO);
				if (at(x, z, (h.nave + h.half) / 2 * Math.signum(u), v, h.bay, h.from + h.bay / 2)) {
					c.set(h.aisleTop - 2, LANTERNA);
				}
			}
			return;
		}
		if (a >= h.nave - WALL) {
			// the arches on their pillars, the wall of the nave over them with its windows
			boolean pillars = !choir && v > h.from - h.bay / 2 && v < h.to + h.bay / 2;
			for (int y = 1; y < cornice; y++) {
				boolean open = pillars && (y <= SPRING || arch(middle, h.bay / 2 - 0.45, SPRING, y));
				c.set(y, open ? AIR : y >= h.aisleTop && a > h.nave + WALL - 1 ? h.wall : BIANCO); // white inside, stone on the face that shows over the aisles
			}
			int[] foot = f.column(mid + Math.signum(u) * h.nave, near);
			if (pillars && x == foot[0] && z == foot[1]) {
				c.set(1, LISCIA).fill(2, SPRING, COLONNA).set(SPRING + 1, LISCIA);
			}
			if (outer) {
				c.fill(1, cornice - 1, h.wall); // the end wall of the church
			} else if (middle <= 0.6 && cornice - h.aisleTop >= 5) {
				c.fill(h.aisleTop + 2, h.aisleTop + 3, VETRO);
			}
		} else {
			c.clear(1, cornice - 1);
			vault(c, a, h.nave - WALL, cornice, Math.abs(v - near) < 0.6 ? LISCIA : BIANCO);
			if (outer) {
				c.fill(1, cornice - 1, h.wall);
				if (a <= 1.2) {
					c.fill(8, Math.min(11, cornice - 3), VETRO);
				}
			} else {
				furnish(x, z, u, v, h, c);
			}
		}
		if (h.tiles()) {
			roof(c, cornice, h.nave + WALL - a, h);
		} else {
			c.set(cornice, LASTRE);
		}
	}

	/** A roof of tiles that rises from the cornice, {@code in} metres from its eaves, half a block at a time. */
	private void roof(Column c, int cornice, double in, Hall h) {
		tiled(c, cornice, 2 + (int) Math.round(Math.max(0, in) * h.slope * 2), !front.alongZ(), tiles(), h.wall);
	}

	/** The tiles of its roofs. */
	protected String tiles() {
		return COPPI;
	}

	/** A barrel vault {@code half} metres wide each side of the axis, its crown under the cornice. */
	private static void vault(Column c, double a, double half, int cornice, String stone) {
		double k = Math.min(1, a / (half + 0.5)), rise = Math.min(cornice * 0.35, half * 0.75);
		int under = cornice - 1 - (int) Math.round((1 - Math.sqrt(1 - k * k)) * rise);
		c.fill(under, cornice - 1, stone);
	}

	/** Whether the column is the one at {@code u} metres from the axis in the middle of its bay. */
	private boolean at(int x, int z, double u, double v, double bay, double first) {
		double middle = first + bay * Math.rint((v - first) / bay);
		int[] c = f.column(mid + u, middle);
		return x == c[0] && z == c[1];
	}

	/** Whether the column is in one of the rows of benches of the nave, every three metres. */
	private boolean bench(int x, int z, Hall h) {
		double v = f.v(x, z), a = Math.abs(f.u(x, z) - mid), wide = h.nave > 0 ? h.nave - WALL : h.half - 1;
		return v > h.from && v < (h.cross > 0 ? h.cross : h.choir) - 2.5 && a > 1.3 && a < wide - 1.4 && Math.floorMod((int) Math.floor(v), 3) == 0;
	}

	protected interface Row {
		boolean has(int x, int z);
	}

	/** A bench of a row turned to {@code facing}: two columns wide where the row goes on along the grid, one where it breaks off. */
	protected static String pew(String facing, int x, int z, Row row) {
		int[] d = Frame.step(facing);
		int rx = -d[1], rz = d[0]; // to the right of who sits there
		boolean even = Math.floorMod(x * rx + z * rz, 2) == 0;
		if (even ? row.has(x + rx, z + rz) : row.has(x - rx, z - rz)) {
			return "trapani_mafia:banco_chiesa[facing=" + facing + ",part=" + (even ? 0 : 1) + "]";
		}
		return "trapani_mafia:banco_chiesa_corto[facing=" + facing + "]";
	}

	/** The benches of the nave, the lamps on their chains, the altar of the choir: bare, flowers on both sides of it. */
	private void furnish(int x, int z, double u, double v, Hall h, Column c) {
		double a = Math.abs(u), wide = h.nave > 0 ? h.nave - WALL : h.half - 1;
		boolean choir = v >= h.choir;
		if (choir) {
			c.set(1, slab("minecraft:smooth_quartz", false));
			double altar = h.choir + Math.min(6, (f.depth() - h.choir) * 0.6);
			int[] middle = f.column(mid, altar);
			int along = front.alongZ() ? z - middle[1] : x - middle[0], across = front.alongZ() ? x - middle[0] : z - middle[1];
			if (across == 0 && Math.abs(along) <= 1) {
				c.set(1, "minecraft:smooth_quartz").set(2, AIR); // bare
			} else if (across == 0 && Math.abs(along) == 3 && a < wide - 0.6) {
				c.set(1, "minecraft:smooth_quartz").set(2, "trapani_mafia:fiori_chiesa[facing=" + front.out + "]");
			}
		} else if (bench(x, z, h)) {
			c.set(1, pew(opposite(front.out), x, z, (bx, bz) -> bench(bx, bz, h)));
		}
		if (v > h.from && at(x, z, 0, v, 2 * h.bay, h.from + h.bay / 2)) {
			int hang = h.naveTop - 2;
			while (hang > 7 && c.solid(hang)) {
				hang--;
			}
			c.fill(8, hang, "minecraft:iron_chain[axis=y]").set(7, LANTERNA);
		}
	}

	/** A low room beside the church: its walls where the outline or {@code inner} says, a terrace over it. */
	protected final void annex(int x, int z, int top, boolean inner, String wall, Column c) {
		boolean outer = distance(x, z) < 1.3, side = outer || inner;
		c.own().set(0, "minecraft:polished_andesite").fill(1, top - 1, side ? wall : AIR).set(top, side ? LISCIA : LASTRE);
		if (outer) {
			c.set(top + 1, cap());
			if (Math.floorMod(x + z, 6) == 0) {
				c.set(3, VETRO);
			}
		} else if (!inner && Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
			c.set(top - 1, LANTERNA);
		}
	}

	// ------------------------------------------------------------------ the dome

	/**
	 * A dome on the grid over the middle of a column.
	 *
	 * @param radius  of the dome, in blocks
	 * @param base    the height of its first course
	 * @param rise    how many blocks it rises
	 * @param shell   what covers it
	 * @param ribs    of stone, eight
	 * @param lantern how tall the lantern is, 0 for none
	 */
	protected record Dome(double radius, int base, double rise, String shell, boolean ribs, int lantern) {
		private int height(double r) {
			double k = r / (radius + 0.5);
			return k >= 1 ? -1 : (int) Math.round(rise * Math.sqrt(1 - k * k));
		}

		/** The top of the lantern with its little onion. */
		int crown() {
			return base + (int) Math.round(rise) + (lantern > 0 ? lantern + 4 : 0);
		}
	}

	/** The column of a dome {@code dx}, {@code dz} blocks from its middle, empty inside; false outside it. */
	protected static boolean dome(int dx, int dz, Dome d, Column c) {
		double r = Math.hypot(dx, dz);
		int h = d.height(r);
		if (h < 0) {
			return false;
		}
		// as thick as it must be for the steps of the neighbours outwards to close
		int from = h;
		for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			int n = d.height(Math.hypot(dx + s[0], dz + s[1]));
			from = Math.min(from, n < 0 ? 0 : n + 1);
		}
		int ax = Math.abs(dx), az = Math.abs(dz);
		boolean rib = d.ribs && (ax == 0 || az == 0 || ax == az);
		c.clear(d.base, d.base + h - 1).fill(d.base + Math.max(0, from), d.base + h, rib ? LISCIA : d.shell);
		if (d.lantern > 0 && ax <= 1 && az <= 1) {
			int y = d.base + h + 1;
			boolean pillar = ax == 1 && az == 1, middle = ax == 0 && az == 0;
			c.set(y, LISCIA);
			for (int k = 1; k <= d.lantern; k++) {
				c.set(y + k, pillar ? PIETRA : middle ? AIR : VETRO);
			}
			c.set(y + d.lantern + 1, LISCIA);
			if (!pillar) {
				c.set(y + d.lantern + 2, d.shell);
			}
			if (middle) {
				c.set(y + d.lantern + 3, "minecraft:sandstone_wall").set(y + d.lantern + 4, "minecraft:lightning_rod[facing=up]");
			}
		}
		return true;
	}

	/** A round cap on the grid, course by course from {@code base}, each as wide as {@code radii} says: the onions of the bell towers. */
	protected static void onion(int dx, int dz, int base, double[] radii, String shell, boolean ribs, Column c) {
		double r = Math.hypot(dx, dz);
		for (int k = 0; k < radii.length; k++) {
			if (r <= radii[k]) {
				c.set(base + k, ribs && (dx == 0 || dz == 0) && r > radii[k] - 1 ? LISCIA : shell);
			}
		}
		if (dx == 0 && dz == 0) {
			c.set(base + radii.length, "minecraft:sandstone_wall").set(base + radii.length + 1, "minecraft:lightning_rod[facing=up]");
		}
	}

	// ------------------------------------------------------------------ the bells

	/**
	 * The head of a bell tower on the grid, {@code 2 * half + 1} blocks wide: an arch three blocks wide open on each side
	 * over a balustrade, the bell in the middle, a cornice that stands out.
	 *
	 * @param y0 its floor
	 * @param y1 its cornice
	 * @return whether the column is part of it
	 */
	protected static boolean belfry(int dx, int dz, int half, int y0, int y1, String stone, String out, Column c) {
		int ax = Math.abs(dx), az = Math.abs(dz), a = Math.max(ax, az), b = Math.min(ax, az);
		if (a > half + 1 || a == half + 1 && b > half) {
			return false;
		}
		String centre = ax > az ? dx > 0 ? "west" : "east" : dz > 0 ? "north" : "south";
		if (a == half + 1) {
			c.set(y0, mould(centre)).set(y1, mould(centre));
			return true;
		}
		c.set(y0, LISCIA).set(y1, LISCIA);
		boolean side = ax > az;
		for (int y = y0 + 1; y < y1; y++) {
			String s = AIR;
			if (a == half && b > 1) {
				s = stone;
			} else if (a == half && y == y0 + 1) {
				s = balustrade(side);
			} else if (a == half && y == y1 - 1 && b == 1) {
				// the round head of the arch: the step leans on its pier
				s = stairs("minecraft:smooth_sandstone", side ? dz > 0 ? "south" : "north" : dx > 0 ? "east" : "west", true);
			}
			c.set(y, s);
		}
		if (a == 0) {
			c.set(y1 - 1, "minecraft:iron_block").set(y1 - 2, "minecraft:bell[attachment=ceiling,facing=" + out + "]");
		} else if (b == 0 && a < half) {
			c.set(y1 - 1, side == (out.equals("east") || out.equals("west")) ? AIR : "minecraft:iron_block"); // the beam it hangs from
		}
		return true;
	}

	// ------------------------------------------------------------------ the fronts

	/**
	 * A portal in the wall of a front two blocks thick: the leaves of dark wood, a panel over them, the head of the arch,
	 * a frame of stone.
	 *
	 * @param d    blocks from its middle, to the right as seen from the street
	 * @param t    steps into the building
	 * @param half the opening reaches this far each side of the middle
	 * @param high the height of the opening; from 4 up the head is round
	 * @return whether the column is the portal or its frame
	 */
	protected final boolean portal(double d, int t, double half, int high, String frame, Column c) {
		double a = Math.abs(d);
		if (t != 0 && t != 1 || a > half + 1.01) {
			return false;
		}
		if (a > half) {
			c.fill(1, high + 1, frame);
			return true;
		}
		boolean shoulder = high >= 4 && half >= 1 && a > half - 1;
		if (t == 0) {
			leaf(c, 1, front.out, d).fill(3, high, LEGNO);
			if (shoulder) {
				c.set(high, stairs(frame.equals(CONCI) ? CONCI : "minecraft:smooth_sandstone", d > 0 ? front.right : front.left, true));
			}
		} else {
			c.clear(1, high);
		}
		c.set(high + 1, frame);
		return true;
	}
}
