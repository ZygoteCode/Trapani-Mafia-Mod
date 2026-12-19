package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Museo del Sale of Nubia, in a baglio of the salt makers three centuries old: two low ranges side by side under round
 * tiles, the one towards the basins with its doors and its small high windows, the one behind open at its western end in a
 * great arch, where the carts came in; out of its roof the tower of the mill, its wheel to the west. Inside, the tools of
 * the trade.
 */
final class MuseoSale extends Monument {
	static final long OSM = 189952415L;
	private static final int EAVES = 4, FLOOR = 0, WAIST = 9, TOP = 14;
	/** Depth of the southern range, and how far into the northern one the open shed goes, in metres. */
	private static final double RANGE = 7, SHED = 9;

	private final Frame f;
	private final Front front;
	private final int mx, mz;

	MuseoSale(List<Building> buildings, int index) {
		super(buildings, index);
		f = frame(shape.minX / 10.0, shape.maxZ / 10.0 - 6, -1446.6, shape.maxZ / 10.0, 13.7);
		front = new Front(this, f);
		int[] m = f.column(21, 10.2);
		mx = m[0];
		mz = m[1];
	}

	@Override
	public String name() {
		return "museosale";
	}

	@Override
	public int[] entrance() {
		return front.column(10, 0);
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 8, 2);
	}

	@Override
	public int margin() {
		return 9; // the sails turn over the roofs
	}

	@Override
	protected void column(int x, int z, Column c) {
		int dx = x - mx, dz = z - mz, r2 = dx * dx + dz * dz;
		if (!inside(x, z)) {
			return;
		}
		double u = f.u(x, z), v = f.v(x, z), w = f.width();
		boolean wing = u > w; // the low room at the eastern end
		boolean south = !wing && v < RANGE, edge = edge(x, z);
		double from = south ? 0 : RANGE, deep = south ? RANGE : f.depth() - RANGE, in = Math.min(v - from, from + deep - v);
		int halves = wing ? 1 : 1 + (int) Math.floor(Math.max(0, in));
		boolean shed = !south && !wing && u < SHED;
		boolean wall = edge || !wing && Math.abs(v - RANGE) < 0.5 || !wing && !south && Math.abs(u - SHED) < 0.5 || Math.abs(u - w) < 0.5;
		c.own().set(0, shed ? CIOTTOLI : LASTRE);
		if (wall) {
			for (int y = 1; y < EAVES; y++) {
				c.set(y, stone(x, y, z));
			}
		} else {
			c.clear(1, EAVES - 1);
			beams(u, v, from, deep, wing, c);
		}
		tiled(c, EAVES, halves, Math.abs(f.ux()) < 0.7, COPPI_VECCHI, TUFO);
		openings(x, z, u, v, shed, edge, c);
		if (!wall && !shed) {
			things(x, z, u, v, wing, c);
		}
		if (r2 <= 11) {
			c.clear(1, TOP + 4);
			Mulino.tower(dx, dz, FLOOR, WAIST, TOP, "south", "west", Mulino.Look.STONE, c);
		}
	}

	/** Old tufa, patched with the plaster that is left. */
	private static String stone(int x, int y, int z) {
		int patch = hash(Math.floorDiv(x + z, 3), Math.floorDiv(y, 2), 37) % 9;
		return patch == 0 ? "trapani_mafia:calcarenite" : patch == 1 ? CREMA : TUFO;
	}

	/** The beams of the roof, every four metres, with a lantern under some of them. */
	private void beams(double u, double v, double from, double deep, boolean wing, Column c) {
		if (wing || Math.floorMod((int) Math.floor(u), 4) != 2) {
			return;
		}
		c.set(EAVES - 1, "minecraft:spruce_slab[type=top]");
		if (Math.abs(v - from - deep / 2) < 0.5 && Math.floorMod((int) Math.floor(u), 8) == 2) {
			c.set(EAVES - 1, "minecraft:spruce_planks").set(EAVES - 2, LANTERNA);
		}
	}

	private void openings(int x, int z, double u, double v, boolean shed, boolean edge, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z);
		if (t == 0) {
			// on the side of the basins: the doors, the one of the museum in two leaves, and the small windows between them
			if (front.snap(10) == s || front.snap(11) == s) {
				c.clear(1, 2).set(3, PIETRA);
				if (front.snap(10) == s) {
					c.set(1, door("spruce", front.out, true, false)).set(2, door("spruce", front.out, false, false));
				} else {
					c.set(1, door("spruce", front.out, true, true)).set(2, door("spruce", front.out, false, true));
				}
			} else if (front.snap(-7) == s || front.snap(1) == s) {
				c.set(1, door("spruce", front.out, true, false)).set(2, door("spruce", front.out, false, false)).set(3, PIETRA);
			} else if (front.snap(-12) == s || front.snap(-3) == s || front.snap(5) == s) {
				c.set(2, bars(front.alongZ()));
			}
		}
		// the arch of the shed to the west, and the way out of it to the north
		if (shed && edge) {
			double middle = RANGE + (f.depth() - RANGE) / 2;
			if (u < 1.5 && Math.abs(v - middle) <= 2) {
				c.clear(1, Math.abs(v - middle) <= 1.2 ? EAVES : EAVES - 1);
			} else if (v > f.depth() - 1.5 && Math.abs(u - 5) <= 1.5) {
				c.clear(1, EAVES - 1);
			}
		}
		if (shed && Math.abs(v - RANGE) < 0.5 && Math.abs(u - 5) < 0.6) {
			c.clear(1, 2); // from the shed into the rooms
		}
		if (!shed && Math.abs(v - RANGE) < 0.5 && (Math.abs(u - 13) < 0.6 || Math.abs(u - 27) < 0.6)) {
			c.clear(1, 2);
		}
		if (Math.abs(u - f.width()) < 0.5 && Math.abs(v - 10) < 0.6) {
			c.clear(1, 2);
		}
	}

	/** The tools of the salt makers along the walls, as in a museum. */
	private void things(int x, int z, double u, double v, boolean wing, Column c) {
		int h = hash(x, z, 41) % 12;
		boolean bySide = v > 1 && v < 2 || v > RANGE - 2 && v < RANGE - 1 || v > f.depth() - 2 && v < f.depth() - 1;
		if (!bySide || Math.floorMod((int) Math.floor(u), 3) != 0 || Math.abs(u - f.width() / 2 - 10.5) < 2.5) {
			return;
		}
		String facing = v < 2 || v > RANGE && v < RANGE + 2 ? front.in : front.out;
		c.set(1, h < 3 ? "trapani_mafia:pala_sale[facing=" + facing + "]" : h < 5 ? "trapani_mafia:carriola_sale[facing=" + facing + "]"
				: h < 8 ? "trapani_mafia:mucchio_sale[facing=" + facing + "]" : h < 10 ? "minecraft:barrel[facing=up]" : "minecraft:grindstone[face=floor,facing=" + facing + "]");
	}
}
