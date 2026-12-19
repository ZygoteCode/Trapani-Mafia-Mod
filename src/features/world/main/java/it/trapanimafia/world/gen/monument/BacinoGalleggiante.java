package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.List;

/**
 * The floating dock of the shipyards (TF-21, OSM dock=floating), a hundred and ten metres by twenty-nine: the pontoon just out
 * of the water with the blocks the keels rest on, the two long walls full of tanks that sink it and raise it, a rail and a
 * lamp every sixteen metres along their top, ladders up to it. Two ships are up for their paint (Porto). And the small one
 * further in, forty metres by fifteen, for the fishing boats.
 */
final class BacinoGalleggiante extends Monument {
	static final long OSM = 682369768L;
	/** Thickness and height of the walls, in metres. */
	private final double wallThick;
	private final int top;

	private final Frame f;
	private final double long_;
	private final int[] door;
	private final boolean small;

	BacinoGalleggiante(List<Building> buildings, int index) {
		super(buildings, index);
		// the long southern side, from the open western end
		double[] west = cornerNear(449.5, 860.7), east = cornerNear(559.8, 869.8);
		f = Frame.of(west[0], west[1], east[0], east[1], 29.3);
		long_ = f.width();
		wallThick = 4;
		top = 11;
		small = false;
		// at the tip towards the yard, where the gangway is
		double[] tip = cornerNear(568.7, 855.5);
		door = new int[] {(int) Math.floor(tip[0]) - 2, (int) Math.floor(tip[1])};
	}

	/** The small dock, on the ring OSM has as a pier. */
	BacinoGalleggiante(Polyline2 ring) {
		super(new Polygon2(new int[][] {open(ring.xs())}, new int[][] {open(ring.zs())}));
		double[] west = cornerNear(520.5, 932.2), east = cornerNear(559.6, 939);
		f = Frame.of(west[0], west[1], east[0], east[1], 14.6);
		long_ = f.width() + 1;
		wallThick = 2;
		top = 6;
		small = true;
		int[] d = f.column(f.width() - 1.5, 7.3);
		door = d;
	}

	/** A ring without its last point, the same as the first. */
	private static int[] open(int[] ring) {
		return java.util.Arrays.copyOf(ring, ring.length - 1);
	}

	@Override
	public String name() {
		return small ? "bacinopiccolo" : "bacinogalleggiante";
	}

	@Override
	public String title() {
		return "Bacino galleggiante";
	}

	@Override
	public boolean minor() {
		return small;
	}

	@Override
	public boolean afloat() {
		return true;
	}

	@Override
	protected int base() {
		return TrapaniGrid.SEA_SURFACE_Y + 1; // its floor, just out of the water
	}

	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	@Override
	public int[] entrance() {
		return door;
	}

	@Override
	public int margin() {
		return 8;
	}

	@Override
	public Plaque plaque() {
		return null;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int[] e = entrance();
		if (!inside(x, z)) {
			if (Math.abs(z - e[1]) <= 1 && x > e[0] && x <= e[0] + 9) {
				c.set(0, z == e[1] ? SOLAIO : slab("minecraft:spruce", true)); // the gangway to the quay
			}
			return;
		}
		double u = f.u(x, z), v = f.v(x, z);
		boolean edge = edge(x, z);
		c.own().fill(-3, -1, edge ? "trapani_mafia:lamiera_rossa" : "minecraft:gray_concrete").set(0, edge ? "trapani_mafia:acciaio_blu" : "minecraft:light_gray_concrete");
		boolean wall = u < long_ - 1 && (v < wallThick || v > f.depth() - wallThick);
		if (wall) {
			double in = v < wallThick ? wallThick - v : v - f.depth() + wallThick; // from its inner face
			boolean shell = edge || in < 1 || u > long_ - 2;
			c.fill(1, top - 1, shell ? "trapani_mafia:acciaio_blu" : "minecraft:gray_concrete").set(top, "trapani_mafia:acciaio_bianco");
			if (shell) {
				c.set(1, "trapani_mafia:lamiera_rossa").set(2, "trapani_mafia:lamiera_rossa");
				if (edge || in < 1) {
					c.set(top + 1, bars(Math.abs(f.ux()) < 0.7));
				}
			}
			int along = (int) Math.floor(u);
			if (!shell && in < 3 && in >= 2 && along % 16 == 8) {
				c.set(top + 1, "minecraft:polished_blackstone_wall").set(top + 2, "minecraft:lantern[hanging=false]");
			}
			return;
		}
		double middle = v - f.depth() / 2;
		int along = (int) Math.floor(u);
		if (u < long_ - 4 && along % 4 < 2 && Math.abs(middle) < 0.6) {
			c.set(1, "minecraft:stripped_spruce_log[axis=" + (Math.abs(f.ux()) < 0.7 ? "x" : "z") + "]"); // the keel blocks
		} else if (u < long_ - 4 && along % 8 == 1 && Math.abs(Math.abs(middle) - 3) < 0.6) {
			c.set(1, "minecraft:stripped_spruce_log[axis=y]");
		}
		double inner = Math.min(v - wallThick, f.depth() - wallThick - v);
		if (inner < 1 && inner >= 0 && along == 12) {
			// the ladder up the inner face
			c.fill(1, top, "minecraft:ladder[facing=" + (middle < 0 ? f.inward() : f.outward()) + "]");
		}
	}
}
