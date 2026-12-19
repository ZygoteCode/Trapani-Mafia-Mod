package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;

/** A stack of containers on the quay of the terminal (TF-21): boxes of six metres by two and a half, one to three high, each with its colour. */
final class Container extends Monument {
	private static final String[] PAINT = {"minecraft:orange_terracotta", "minecraft:blue_concrete", "minecraft:red_terracotta", "minecraft:light_gray_concrete",
			"minecraft:green_terracotta", "minecraft:cyan_terracotta", "trapani_mafia:lamiera_rossa"};

	private final int x0, z0, high, number;

	/** @param x the western end of the boxes, {@code z} their northern side; they lie along the x axis */
	Container(int x, int z, int high, int number) {
		super(new Polygon2(new int[][] {{x * 10, (x + 6) * 10, (x + 6) * 10, x * 10}}, new int[][] {{z * 10, z * 10, (z + 2) * 10, (z + 2) * 10}}));
		this.x0 = x;
		this.z0 = z;
		this.high = high;
		this.number = number;
	}

	@Override
	public String name() {
		return "container" + number;
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	@Override
	public int[] entrance() {
		return new int[] {x0 + 3, z0 + 2};
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!inside(x, z)) {
			return;
		}
		for (int k = 0; k < high; k++) {
			String paint = PAINT[hash(x0, z0, k) % PAINT.length];
			c.fill(3 * k + 1, 3 * k + 3, paint);
			if (x == x0 + 5) {
				c.fill(3 * k + 1, 3 * k + 2, "minecraft:gray_concrete"); // its doors
			}
		}
	}
}
