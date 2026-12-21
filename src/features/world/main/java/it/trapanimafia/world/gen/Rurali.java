package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;

import java.util.concurrent.ConcurrentHashMap;

/**
 * What the plans of the greenhouses and of the waters of the country are measured on (phase 20 [PV-2]): the way a greenhouse lies, with its tunnels side by side, and the
 * level of a lake, of a tank or of a pool, the same from shore to shore whatever the ground does. Worked out once for a dataset.
 */
final class Rurali {
	/** How wide a tunnel of a greenhouse is, in blocks. */
	private static final double TUNNEL = 8;

	private static final Derivato<Rurali> KEPT = new Derivato<>((data, index) -> new Rurali(data));

	private final CityData data;
	private final ConcurrentHashMap<Integer, double[]> lies = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<Integer, Integer> levels = new ConcurrentHashMap<>();

	static Rurali of(CityData data) {
		return KEPT.of(data);
	}

	private Rurali(CityData data) {
		this.data = data;
	}

	/** The unit vector across the tunnels of a building and where the first of them begins: {x, z, from}, by its longest side. */
	private double[] lie(int building) {
		return lies.computeIfAbsent(building, k -> {
			Polygon2 p = data.buildings().get(k).shape();
			int[] xs = p.ringX(0), zs = p.ringZ(0);
			double best = 0, ux = 0, uz = 1;
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				double dx = xs[i] - xs[j], dz = zs[i] - zs[j], length = Math.hypot(dx, dz);
				if (length > best) {
					best = length;
					ux = -dz / length;
					uz = dx / length;
				}
			}
			double from = Double.MAX_VALUE;
			for (int i = 0; i < xs.length; i++) {
				from = Math.min(from, (xs[i] * ux + zs[i] * uz) / 10);
			}
			return new double[] {ux, uz, from};
		});
	}

	/** How far across a tunnel a column of a greenhouse is, from 0 to 1. */
	double across(int building, int x, int z) {
		double[] l = lie(building);
		double u = (x + 0.5) * l[0] + (z + 0.5) * l[1] - l[2];
		return (u - Math.floor(u / TUNNEL) * TUNNEL) / TUNNEL;
	}

	/** Which row of plants of a greenhouse a column is in: one in two has them. */
	int row(int building, int x, int z) {
		double[] l = lie(building);
		return (int) Math.floor((x + 0.5) * l[0] + (z + 0.5) * l[1] - l[2]);
	}

	/** The ground block the shore of a piece of water is level with: the lowest of what is round it and in it for a lake, the middle for a pool and a tank. */
	int level(int area) {
		return levels.computeIfAbsent(area, k -> {
			Polygon2 p = data.areas().get(k).shape();
			if (p.areaSquareMetres() < 1500) {
				double[] c = p.centroid();
				return CityTerrain.terrainAt(c[0] / 10, c[1] / 10);
			}
			int low = Integer.MAX_VALUE;
			for (int i = 0; i <= 14; i++) {
				for (int j = 0; j <= 14; j++) {
					double x = p.minX + (p.maxX - p.minX) * i / 14.0, z = p.minZ + (p.maxZ - p.minZ) * j / 14.0;
					if (p.contains(x, z)) {
						low = Math.min(low, CityTerrain.terrainAt(x / 10, z / 10));
					}
				}
			}
			int[] xs = p.ringX(0), zs = p.ringZ(0);
			for (int i = 0; i < xs.length; i++) {
				low = Math.min(low, CityTerrain.terrainAt(xs[i] / 10.0, zs[i] / 10.0));
			}
			return low;
		});
	}
}
