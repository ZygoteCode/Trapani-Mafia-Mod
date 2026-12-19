package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.List;

/**
 * The sand of the beaches of OpenStreetMap, out to the water (E-59…E-63): the strip of shore that the map leaves between the outline
 * of a beach and the sea is sand too, the last steps before the water are level with it, and the bottom goes down gently, as one
 * walks in at San Giuliano. Pure function of the outlines and of the land; made once for a city.
 */
public final class Beaches {
	/** How far from its outline a beach goes on towards the water, and how far from the water the sand is wet. */
	private static final double BEYOND = 7, WET = 2.3;
	/** The distance from the shore at which the water is as many blocks deep as the index, and one more. */
	private static final double[] DEEPER = {0, 5, 12, 22, 34, 46};
	private static final int MARGIN = 48;

	/** One beach: its outline, and for every cell of a rectangle round it what it is. */
	public static final class Beach {
		public final Area area;
		/** The number of the area in the data: what a beach is called by. */
		public final int number;
		final int x0, z0, w, h;
		/** 0 nothing of the beach, 1 dry sand, 2 wet sand, 10 and more water so many blocks deep. */
		private final byte[] cells;
		/** How far from the water a cell of sand is, in halves of a block, at most 127. */
		private final byte[] inland;

		private Beach(CityData data, int number) {
			this.number = number;
			area = data.areas().get(number);
			Polygon2 p = area.shape();
			x0 = Math.floorDiv(p.minX, 10) - MARGIN;
			z0 = Math.floorDiv(p.minZ, 10) - MARGIN;
			w = Math.floorDiv(p.maxX, 10) + MARGIN - x0 + 1;
			h = Math.floorDiv(p.maxZ, 10) + MARGIN - z0 + 1;
			cells = new byte[w * h];
			inland = new byte[w * h];
			boolean[] land = new boolean[w * h], in = new boolean[w * h], water = new boolean[w * h], sand = new boolean[w * h];
			for (int dz = 0; dz < h; dz++) {
				for (int dx = 0; dx < w; dx++) {
					int i = dz * w + dx;
					land[i] = CityTerrain.land(data, x0 + dx, z0 + dz);
					water[i] = !land[i];
					in[i] = land[i] && p.containsBlock(x0 + dx, z0 + dz);
				}
			}
			float[] toWater = distances(water, w, h), toBeach = distances(in, w, h);
			for (int i = 0; i < w * h; i++) {
				sand[i] = in[i] || land[i] && toBeach[i] <= BEYOND && toWater[i] <= BEYOND;
			}
			float[] toSand = distances(sand, w, h);
			for (int i = 0; i < w * h; i++) {
				if (sand[i]) {
					cells[i] = (byte) (toWater[i] <= WET ? 2 : 1);
					inland[i] = (byte) Math.min(127, Math.round(toWater[i] * 2));
				} else if (water[i] && toSand[i] < DEEPER[DEEPER.length - 1]) {
					int deep = 1;
					while (toSand[i] >= DEEPER[deep]) {
						deep++;
					}
					cells[i] = (byte) (10 + deep);
				}
			}
		}

		private int cell(int x, int z) {
			int dx = x - x0, dz = z - z0;
			return dx < 0 || dz < 0 || dx >= w || dz >= h ? 0 : cells[dz * w + dx];
		}

		/** How far a cell of its sand is from the water, in blocks (63 for far away); -1 where it has no sand. */
		public double inland(int x, int z) {
			int c = cell(x, z);
			return c == 1 || c == 2 ? inland[(z - z0) * w + x - x0] / 2.0 : -1;
		}
	}

	private record Known(CityData data, List<Beach> beaches) {
	}

	private static volatile Known known;

	private Beaches() {
	}

	/** The beaches of sand; those of rock have nothing of this. */
	public static List<Beach> of(CityData data) {
		Known k = known;
		if (k == null || k.data != data) {
			synchronized (Beaches.class) {
				k = known;
				if (k == null || k.data != data) {
					List<Beach> all = new ArrayList<>();
					for (int a = 0; a < data.areas().size(); a++) {
						Area area = data.areas().get(a);
						String name = data.string(area.name());
						if (area.kind() == AreaKind.BEACH && (name == null || !name.startsWith("Caletta")) && area.shape().areaSquareMetres() > 400) {
							all.add(new Beach(data, a));
						}
					}
					known = k = new Known(data, List.copyOf(all));
				}
			}
		}
		return k.beaches;
	}

	private static int cell(CityData data, int x, int z) {
		for (Beach b : of(data)) {
			int c = b.cell(x, z);
			if (c != 0) {
				return c;
			}
		}
		return 0;
	}

	/** Whether a column is sand of a beach, where no street and no house is. */
	public static boolean sand(CityData data, int x, int z) {
		int c = cell(data, x, z);
		return c == 1 || c == 2;
	}

	/** Whether the sand of a column is wet: it lies level with the water. */
	public static boolean wet(CityData data, int x, int z) {
		return cell(data, x, z) == 2;
	}

	/** How deep the water is at most before a beach, 0 where there is none near. */
	public static int depth(CityData data, int x, int z) {
		int c = cell(data, x, z);
		return c > 10 ? c - 10 : 0;
	}

	/** The distance of every cell from the nearest of some, in blocks, near enough: two passes over the grid. */
	static float[] distances(boolean[] from, int w, int h) {
		float[] d = new float[w * h];
		float straight = 1, across = 1.4142f;
		for (int i = 0; i < d.length; i++) {
			d[i] = from[i] ? 0 : 1e6f;
		}
		for (int z = 0; z < h; z++) {
			for (int x = 0; x < w; x++) {
				int i = z * w + x;
				float v = d[i];
				v = x > 0 ? Math.min(v, d[i - 1] + straight) : v;
				v = z > 0 ? Math.min(v, d[i - w] + straight) : v;
				v = x > 0 && z > 0 ? Math.min(v, d[i - w - 1] + across) : v;
				d[i] = x < w - 1 && z > 0 ? Math.min(v, d[i - w + 1] + across) : v;
			}
		}
		for (int z = h - 1; z >= 0; z--) {
			for (int x = w - 1; x >= 0; x--) {
				int i = z * w + x;
				float v = d[i];
				v = x < w - 1 ? Math.min(v, d[i + 1] + straight) : v;
				v = z < h - 1 ? Math.min(v, d[i + w] + straight) : v;
				v = x < w - 1 && z < h - 1 ? Math.min(v, d[i + w + 1] + across) : v;
				d[i] = x > 0 && z < h - 1 ? Math.min(v, d[i + w - 1] + across) : v;
			}
		}
		return d;
	}
}
