package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.gen.SaltWorks;

/**
 * A heap of salt on the yards of the salt pans (E-64, E-65): five metres wide and two and a half high, its sides at
 * forty-five degrees, a ridge or a cone. Before the rains the salt makers cover it with old round tiles, starting from one
 * end: the other still shows white, with the wheelbarrow and the shovel before it. Of those that are not covered the generator lays
 * only the yard: the salt on it grows and goes with the year (live/SaltYear).
 */
public final class Cumulo extends Monument {
	private static final String SALE = "trapani_mafia:sale";

	private final SaltWorks.Heap heap;
	private final int number;
	/** How much of it there is, from nothing to 1, and how much is under the tiles. */
	private final double grown, tiled;

	Cumulo(SaltWorks.Heap heap, int number) {
		this(heap, number, heap.covered() ? 1 : 0, heap.covered() ? 1 : 0);
	}

	private Cumulo(SaltWorks.Heap heap, int number, double grown, double tiled) {
		super(ground(heap));
		this.heap = heap;
		this.number = number;
		this.grown = grown;
		this.tiled = tiled;
	}

	/** The salt on a yard as it is at a moment of the year, block by block over the paving at height {@code ground}. */
	public static java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> salt(SaltWorks.Heap heap, int ground, double grown, double tiled) {
		Cumulo c = new Cumulo(heap, 0, grown, tiled);
		java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> out = new java.util.LinkedHashMap<>();
		Column column = new Column();
		int along = heap.half(), dx = heap.alongX() ? along : 2, dz = heap.alongX() ? 2 : along;
		for (int x = heap.x() - dx; x <= heap.x() + dx; x++) {
			for (int z = heap.z() - dz; z <= heap.z() + dz; z++) {
				c.column(x, z, column.reset());
				for (int y = 1; y <= 4; y++) {
					if (column.solid(y)) {
						try {
							out.put(new net.minecraft.core.BlockPos(x, ground + y, z), net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(
									net.minecraft.core.registries.BuiltInRegistries.BLOCK, column.get(y), false).blockState());
						} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
							throw new IllegalStateException(column.get(y), e);
						}
					}
				}
			}
		}
		return out;
	}

	private static it.trapanimafia.world.city.Polygon2 ground(SaltWorks.Heap h) {
		int along = h.half() + 2, across = 3, dx = h.alongX() ? along : across, dz = h.alongX() ? across : along;
		int x0 = (h.x() - dx) * 10, x1 = (h.x() + dx + 1) * 10, z0 = (h.z() - dz) * 10, z1 = (h.z() + dz + 1) * 10;
		return new it.trapanimafia.world.city.Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	@Override
	public String name() {
		return "cumulo" + number;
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
	public int[] entrance() {
		return new int[] {heap.x() + (heap.alongX() ? 0 : 3), heap.z() + (heap.alongX() ? 3 : 0)};
	}

	/** Blocks along the ridge from the middle, growing towards the open end. */
	private int along(int x, int z) {
		int u = heap.alongX() ? x - heap.x() : z - heap.z();
		return heap.forward() ? u : -u;
	}

	private int across(int x, int z) {
		return heap.alongX() ? z - heap.z() : x - heap.x();
	}

	@Override
	public boolean covers(int x, int z) {
		return Math.abs(along(x, z)) <= heap.half() && Math.abs(across(x, z)) <= 2;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int u = along(x, z), v = across(x, z), half = heap.half();
		// the sides of the grid towards the ridge and towards the middle of it
		String in = heap.alongX() ? v > 0 ? "north" : "south" : v > 0 ? "west" : "east";
		String back = heap.alongX() ? heap.forward() ? "west" : "east" : heap.forward() ? "north" : "south";
		if (!covers(x, z)) {
			if (u == half + 2 && v == 1) {
				c.set(1, "trapani_mafia:carriola_sale[facing=" + back + "]");
			} else if (u == half + 1 && v == -1) {
				c.set(1, "trapani_mafia:pala_sale[facing=" + back + "]");
			} else if (heap.covered() && u == -half - 1 && Math.abs(v) <= 1) {
				c.set(1, "trapani_mafia:coppi_vecchi_lastra[axis=" + (heap.alongX() ? "x" : "z") + ",type=" + (v == 0 ? "double" : "bottom") + "]"); // the tiles left over
			}
			return;
		}
		c.own().set(0, "trapani_mafia:calcarenite");
		// a heap begins as a handful in the middle of its yard, and grows in length and in height
		int wide = grown >= 0.5 ? 2 : grown > 0 ? 1 : -1, length = (int) Math.round(1 + (half - 1) * Math.min(1, grown * 1.15));
		int side = wide - Math.abs(v), end = length - Math.abs(u), up = Math.min(side, end);
		if (up < 0) {
			return;
		}
		boolean tiles = tiled > 0 && half - u >= 2 && (u + half) < tiled * (2 * half + 1);
		String skin = tiles ? COPPI_VECCHI : SALE, towards = u > 0 ? back : opposite(back);
		c.fill(1, up, SALE);
		if (up >= 2) {
			c.set(2, SALE).set(3, tiles ? COPPI_VECCHI + "_lastra[axis=" + (heap.alongX() ? "z" : "x") + ",type=bottom]" : slab(SALE, false));
		} else {
			c.set(up + 1, side == end ? outer(skin, in, towards, false) : stairs(skin, side < end ? in : towards, false));
		}
	}
}
