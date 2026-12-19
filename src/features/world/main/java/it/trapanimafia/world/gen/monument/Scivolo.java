package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.geo.TrapaniGrid;

/**
 * A slipway of the boatyards (TF-21), where OSM has it: a concrete ramp five metres wide cut in the quay, from its paving
 * down under the water, between two low walls, with the greased beams the boats are hauled up on.
 */
final class Scivolo extends Monument {
	private static final int HALF = 2;
	private static final String STONE = "minecraft:smooth_stone", WALL = "minecraft:stone_bricks";

	private final int x0, z0, length, number;
	/** The way down to the sea. */
	private final String down;
	/** Steps from the top to the first column of water, and the paving of the quay over the sea, in blocks. */
	private final int shore, paving;

	/** A ramp from the column (x, z) on the quay, {@code length} blocks long. */
	Scivolo(CityData data, int x, int z, String down, int length, int number) {
		super(box(x, z, Frame.step(down), length));
		this.x0 = x;
		this.z0 = z;
		this.down = down;
		this.length = length;
		this.number = number;
		int[] d = Frame.step(down);
		int k = 0;
		while (k < length && data.landMask().isLand(x + k * d[0], z + k * d[1])) {
			k++;
		}
		this.shore = k;
		this.paving = TerrainModel.groundBlock(x + 0.5, z + 0.5) - TrapaniGrid.SEA_SURFACE_Y;
	}

	private static Polygon2 box(int x, int z, int[] d, int length) {
		int ex = x + d[0] * (length - 1), ez = z + d[1] * (length - 1), wx = Math.abs(d[1]) * (HALF + 1), wz = Math.abs(d[0]) * (HALF + 1);
		int ax = (Math.min(x, ex) - wx) * 10, bx = (Math.max(x, ex) + wx + 1) * 10, az = (Math.min(z, ez) - wz) * 10, bz = (Math.max(z, ez) + wz + 1) * 10;
		return new Polygon2(new int[][] {{ax, bx, bx, ax}}, new int[][] {{az, az, bz, bz}});
	}

	@Override
	public String name() {
		return "scivolo" + number;
	}

	@Override
	public boolean minor() {
		return number > 1;
	}

	@Override
	public boolean afloat() {
		return true;
	}

	@Override
	protected int base() {
		return TrapaniGrid.SEA_SURFACE_Y;
	}

	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public int[] entrance() {
		int[] d = Frame.step(down);
		return new int[] {x0 - d[0], z0 - d[1]};
	}

	@Override
	protected void column(int x, int z, Column c) {
		int[] d = Frame.step(down);
		int u = (x - x0) * d[0] + (z - z0) * d[1], v = (x - x0) * d[1] - (z - z0) * d[0], a = Math.abs(v);
		if (u < 0 || u >= length || a > HALF + 1) {
			return;
		}
		// its surface in half blocks over the bottom of the block at the level of the sea: the paving at the top, the water at the shore
		int high = 2 * (paving + 1);
		int surface = u < shore ? high - (int) Math.round((high - 2.0) * (u + 1) / shore) : 2 - (u - shore + 1);
		if (a == HALF + 1) {
			if (u < shore) {
				c.own().fill(-2, paving, WALL); // the walls of the cut
			}
			return;
		}
		String top = a == 1 ? "minecraft:polished_deepslate" : STONE;
		if (surface >= 2) {
			c.own().fill(-2, surface / 2 - 1, STONE).set(surface / 2 - 1, top);
			if (surface % 2 != 0) {
				c.set(surface / 2, slab(a == 1 ? "minecraft:polished_deepslate" : STONE, false));
			}
		} else {
			// under the water
			c.fill(-6, Math.floorDiv(surface, 2) - 1, STONE);
			if (surface % 2 != 0) {
				c.set(Math.floorDiv(surface, 2), "minecraft:smooth_stone_slab[type=bottom,waterlogged=true]");
			}
		}
	}
}
