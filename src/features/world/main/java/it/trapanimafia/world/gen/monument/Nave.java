package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.geo.TrapaniGrid;

/**
 * A ship at her berth (TF-21), drawn in her own metres: {@code u} from the stern to the bow, {@code v} from the keel, less
 * than 0 to port and more to starboard; the heights from the surface of the water, which is the block at 0. Ships lie along
 * the blocks, the only way their lines come out clean. Nobody's ship: the names are ours.
 */
abstract class Nave extends Monument {
	protected static final String BLU = "trapani_mafia:acciaio_blu", ACCIAIO = "trapani_mafia:acciaio_bianco", RUGGINE = "trapani_mafia:lamiera_rossa",
			OSCURATO = "minecraft:gray_stained_glass", PONTE = "minecraft:spruce_planks";

	/** The sides of the grid ahead and astern, to starboard and to port. */
	protected final String ahead, astern, starboard, port;
	private final int x0, z0, length, reach, raise;
	private final String title;

	/**
	 * @param x      the column of the middle of her stern
	 * @param bow    the side of the grid her bow looks at
	 * @param reach  how far from the keel she and what hangs out of her go
	 * @param raise  how high over the water she stands, 0 afloat
	 * @param title  her name
	 */
	protected Nave(int x, int z, String bow, int length, int reach, int raise, String title) {
		super(box(x, z, Frame.step(bow), length, reach));
		this.x0 = x;
		this.z0 = z;
		this.ahead = bow;
		this.astern = opposite(bow);
		this.starboard = switch (bow) {
			case "north" -> "east";
			case "east" -> "south";
			case "south" -> "west";
			default -> "north";
		};
		this.port = opposite(starboard);
		this.length = length;
		this.reach = reach;
		this.raise = raise;
		this.title = title;
	}

	private static Polygon2 box(int x, int z, int[] d, int length, int reach) {
		int ax = x - reach * Math.abs(d[1]), bx = x + reach * Math.abs(d[1]), az = z - reach * Math.abs(d[0]), bz = z + reach * Math.abs(d[0]);
		int ex = d[0] * (length - 1), ez = d[1] * (length - 1);
		int x0 = Math.min(ax, ax + ex) * 10, x1 = (Math.max(bx, bx + ex) + 1) * 10, z0 = Math.min(az, az + ez) * 10, z1 = (Math.max(bz, bz + ez) + 1) * 10;
		return new Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	/** What she has in the column at (u, v). */
	protected abstract void draw(int u, int v, Column c);

	@Override
	protected final void column(int x, int z, Column c) {
		int[] d = Frame.step(ahead), r = Frame.step(starboard);
		int u = (x - x0) * d[0] + (z - z0) * d[1], v = (x - x0) * r[0] + (z - z0) * r[1];
		if (u >= 0 && u < length && Math.abs(v) <= reach) {
			draw(u, v, c);
		}
	}

	/** The column at (u, v). */
	protected final int[] at(int u, int v) {
		int[] d = Frame.step(ahead), r = Frame.step(starboard);
		return new int[] {x0 + u * d[0] + v * r[0], z0 + u * d[1] + v * r[1]};
	}

	/** The side of the grid outboard of {@code v}. */
	protected final String outboard(int v) {
		return v > 0 ? starboard : port;
	}

	/** Bars along the side of a ship. */
	protected final String rail() {
		return bars(Frame.step(ahead)[1] != 0);
	}

	/** Bars across her stern. */
	protected final String sternRail() {
		return bars(Frame.step(ahead)[1] == 0);
	}

	@Override
	public final boolean afloat() {
		return true;
	}

	@Override
	protected final int base() {
		return TrapaniGrid.SEA_SURFACE_Y + raise;
	}

	@Override
	public final boolean covers(int x, int z) {
		return false;
	}

	@Override
	public final int margin() {
		return 0;
	}

	@Override
	public final String title() {
		return title;
	}

	@Override
	public final int[] entrance() {
		return at(-1, 0);
	}

	/** Where her name is painted: {u, v, height}, on the side that v says. */
	protected abstract int[] name(boolean painted);

	@Override
	public final Plaque plaque() {
		int[] n = name(true), p = at(n[0], n[1]);
		return new Plaque(p[0], n[2], p[1], outboard(n[1]));
	}
}
