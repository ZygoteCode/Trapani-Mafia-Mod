package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Vele, the five white tents on the quay of Via Ammiraglio Staiti, from the photographs of the street: square sheets stretched from
 * their corners to a mast in the middle, where they rise to a point. One walks under them.
 */
final class Vele extends Monument {
	static final long OSM = 682310070L;
	private static final int TENTS = 5;
	private static final double HALF = 6.4, LOW = 3, HIGH = 8.6;

	Vele(List<Building> buildings, int index) {
		super(buildings, index);
	}

	@Override
	public String title() {
		return "Tensostruttura Vele";
	}

	@Override
	public int[] entrance() {
		return new int[] {94, 475};
	}

	/** Where the mast of a tent stands: they follow the quay, which turns a little. */
	private static double[] mast(int k) {
		return new double[] {100.6 + k * 12.8, 476 - k * 1.65};
	}

	/** How high the sheet is over a point, in half blocks over the paving; -1 where there is none. */
	private static int sheet(double x, double z) {
		for (int k = 0; k < TENTS; k++) {
			double[] m = mast(k);
			double d = Math.max(Math.abs(x - m[0]), Math.abs(z - m[1])), e = Math.hypot(x - m[0], z - m[1]);
			if (d <= HALF) {
				double near = 1 - Math.min(1, (0.55 * d + 0.45 * e) / HALF);
				return (int) Math.round(2 * (LOW + (HIGH - LOW) * Math.pow(Math.max(0, near), 1.7)));
			}
		}
		return -1;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || sheet(x + 0.5, z + 0.5) >= 0;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int h = sheet(x + 0.5, z + 0.5);
		if (h < 0) {
			return;
		}
		c.set(0, "trapani_mafia:lastre_banchina");
		int low = h;
		for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			int other = sheet(x + 0.5 + n[0], z + 0.5 + n[1]);
			low = other < 0 ? low : Math.min(low, other);
		}
		// a sheet half a block thick, with nothing open between a step and the next
		int top = (h + 1) / 2;
		c.set(top, h % 2 == 0 ? low < h - 1 ? "minecraft:smooth_quartz" : "minecraft:smooth_quartz_slab[type=top]" : "minecraft:smooth_quartz_slab[type=bottom]");
		c.fill(low / 2 + 1, top - 1, "minecraft:smooth_quartz");
		for (int k = 0; k < TENTS; k++) {
			double[] m = mast(k);
			int mx = (int) Math.floor(m[0]), mz = (int) Math.floor(m[1]);
			if (x == mx && z == mz) {
				c.fill(1, top - 1, "minecraft:iron_bars").set(top + 1, "minecraft:lightning_rod[facing=up]");
			} else if (Math.abs(Math.abs(x - mx) - 6) < 0.5 && Math.abs(Math.abs(z - mz) - 6) < 0.5) {
				c.fill(1, top - 1, "minecraft:iron_bars"); // the corners are held down by posts
			}
		}
	}
}
