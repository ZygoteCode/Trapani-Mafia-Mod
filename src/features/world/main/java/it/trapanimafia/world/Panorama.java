package it.trapanimafia.world;

import it.trapanimafia.world.HorizonModel.Cover;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.Arrays;

/**
 * Everything one sees from a point beyond the chunks of the game (TF-17): Monte Erice over the roofs, Monte Cofano, the Egadi
 * on the sea, and from the walls of Erice the whole plain down to the salt pans. The directions are followed outwards ring
 * after ring on the real heights, the curve of the earth included; what a nearer ridge hides is left out, so that every
 * point of the picture is covered once, and the far things can pale into the sky behind them.
 * <p>
 * Pure: the client draws the mesh (FarBackdrop), the tests draw it too.
 */
public final class Panorama {
	/** How far it goes, in metres. */
	public static final double FARTHEST = 45000;
	private static final int DIRECTIONS = 720, RINGS = 112;
	/** Twice the radius of the earth, a seventh longer for the bending of the light. */
	private static final double CURVE = 2 * 6371000 * 7 / 6.0;
	/** The distance at which a thing keeps a third of its colour on a clear day, in metres. */
	private static final double CLEAR = 38000;
	/** Within this the ground is the fine one of the city, where there is. */
	private static final double FINE = 11000;
	/** Between two rings the ground is looked at every so many metres, so that a ridge between them is not lost. */
	private static final double STRIDE = 240;
	/** The surface of the sea in the world of the game. */
	private static final double SEA = TrapaniGrid.SEA_SURFACE_Y + 0.9;

	/**
	 * Quads, four corners each, the far ones first: x, y, z from the eye they were made for, in metres, and the colours
	 * (ARGB), the alpha being what the air lets through. The lights of the houses come apart: they are drawn by night.
	 */
	public record Mesh(double x, double y, double z, float[] corners, int[] colours, float[] lights, int[] lightColours) {
		public int vertices() {
			return colours.length;
		}
	}

	/** The village of Erice, and how far round it and from what height the cloud of its mornings hangs (Nebbia). */
	public static final int ERICE_X = 6540, ERICE_Y = TrapaniGrid.SEA_SURFACE_Y + 752, ERICE_Z = -2118;
	private static final double CAP = 2900, CAP_FOOT = 540, CAP_FULL = 660;
	private static final int CLOUD = 0xE6EAEE;

	/** How far each house is drawn by itself, in metres; how small it may look (height over distance); within what distance one tells its windows, and its floors. */
	private static final double HOUSES = 9000, SMALLEST = 0.0009, WINDOWS = 420, FLOORS = 1300;
	/** How far one sees a street, for who looks at it from above, and how thin; how far a tree, and the edge of a terrace. */
	private static final double STREETS = 5000, THINNEST = 0.0007, TREES = 1500, PARAPETS = 1800;
	/** The bit of a tree among the houses. */
	private static final int TREE = 1 << 23;
	private static final int DARK = 0x3D4347, LIT = 0xFFD28C;

	private final double x, y, z, cloud, housesFrom;
	private final double[] ring = new double[RINGS];
	/**
	 * The rise of each point seen from the eye (height over distance), the highest so far along its direction, the height of the
	 * ground there, how far it is and its colour: of each stretch between two rings the point that rises most.
	 */
	private final double[][] rise = new double[DIRECTIONS][RINGS], horizon = new double[DIRECTIONS][RINGS], height = new double[DIRECTIONS][RINGS], far = new double[DIRECTIONS][RINGS];
	private final boolean[][] water = new boolean[DIRECTIONS][RINGS];
	private final int[][] colour = new int[DIRECTIONS][RINGS];
	private float[] corners = new float[4 * 3 * 4096];
	private int[] colours = new int[4 * 4096];
	private int n;

	private Panorama(double x, double y, double z, double nearest, double cloud, double housesFrom) {
		this.housesFrom = housesFrom;
		this.x = x;
		this.y = y;
		this.z = z;
		this.cloud = cloud;
		double step = Math.pow(FARTHEST / nearest, 1.0 / (RINGS - 1));
		for (int j = 0; j < RINGS; j++) {
			ring[j] = nearest * Math.pow(step, j);
		}
	}

	/**
	 * What is seen from (x, y, z) beyond {@code nearest} blocks; null without the data of the horizon.
	 *
	 * @param cloud how thick the cloud on Monte Erice is, 0 to 1: its cap as one sees it from the city
	 */
	public static Mesh from(double x, double y, double z, double nearest, double cloud) {
		return from(x, y, z, nearest, cloud, Double.MAX_VALUE);
	}

	/** @param housesFrom from how many blocks on the houses are drawn too, where the pieces of world of the game end; without it there is the land alone */
	public static Mesh from(double x, double y, double z, double nearest, double cloud, double housesFrom) {
		HorizonModel horizon = HorizonModel.get();
		return horizon == null ? null : new Panorama(x, y, z, nearest, cloud, housesFrom).draw(horizon);
	}

	private static double azimuth(int i) {
		return 2 * Math.PI * i / DIRECTIONS;
	}

	/** The height of the ground over the sea, in metres: 0 on the water. */
	private static double ground(HorizonModel land, TerrainModel near, double gx, double gz, double distance) {
		if (near != null && distance < FINE) {
			double h = near.heightAt(gx, gz);
			if (!Double.isNaN(h)) {
				return Math.max(0, h);
			}
		}
		return land.heightAt(gx, gz);
	}

	private Mesh draw(HorizonModel land) {
		TerrainModel near = TerrainModel.get();
		for (int i = 0; i < DIRECTIONS; i++) {
			double sin = Math.sin(azimuth(i)), cos = Math.cos(azimuth(i)), top = -Double.MAX_VALUE;
			for (int j = 0; j < RINGS; j++) {
				double width = j == 0 ? 0 : ring[j] - ring[j - 1], best = -Double.MAX_VALUE;
				int looks = Math.max(1, (int) Math.ceil(width / STRIDE));
				for (int k = 0; k < looks; k++) {
					double r = ring[j] - width * k / looks, h = ground(land, near, x + sin * r, z - cos * r, r), up = (SEA + h - r * r / CURVE - y) / r;
					if (up > best) {
						best = up;
						height[i][j] = h;
						far[i][j] = r;
					}
				}
				rise[i][j] = best;
				top = Math.max(top, best);
				horizon[i][j] = top;
			}
		}
		for (int i = 0; i < DIRECTIONS; i++) {
			for (int j = 0; j < RINGS; j++) {
				colour[i][j] = paint(land, i, j);
			}
		}
		java.util.List<CityRepository.Loaded> towns = housesFrom > HOUSES ? java.util.List.of() : CityRepository.vicini(x, z, HOUSES);
		long[] houses = houses(towns);
		long[] ways = streets(towns);
		int next = houses.length - 1, way = ways.length - 1;
		for (int j = RINGS - 1; j > 0; j--) {
			for (int i = 0; i < DIRECTIONS; i++) {
				quad(i, (i + 1) % DIRECTIONS, j);
			}
			// the streets of this strip, then the houses that stand on it: what is nearer comes after, and hides them
			for (; way >= 0 && far(ways[way]) > ring[j - 1]; way--) {
				street(Lontane.of(towns.get((int) (ways[way] >>> 24 & 0xFF))), (int) (ways[way] & 0xFFFFFF), far(ways[way]), j);
			}
			for (; next >= 0 && far(houses[next]) > ring[j - 1]; next--) {
				Lontane l = Lontane.of(towns.get((int) (houses[next] >>> 24 & 0xFF)));
				int k = (int) (houses[next] & 0xFFFFFF);
				if ((k & TREE) != 0) {
					tree(l, k ^ TREE, far(houses[next]), j);
				} else {
					house(l, k, far(houses[next]), j);
				}
			}
		}
		float[] c = Arrays.copyOf(corners, n * 3);
		int[] p = Arrays.copyOf(colours, n);
		n = 0;
		lights(land, near);
		for (long h : houses) {
			if (far(h) > HOUSES / 2) {
				break;
			}
			if ((h & TREE) == 0) {
				lit(Lontane.of(towns.get((int) (h >>> 24 & 0xFF))), (int) (h & 0xFFFFFF), far(h));
			}
		}
		return new Mesh(x, y, z, c, p, Arrays.copyOf(corners, n * 3), Arrays.copyOf(colours, n));
	}

	/** The strip of a ring between two directions: from what the nearer rings leave free up to its own height. */
	private void quad(int i, int k, int j) {
		double a0 = horizon[i][j - 1], a1 = horizon[i][j], b0 = horizon[k][j - 1], b1 = horizon[k][j];
		if (a1 - a0 + b1 - b0 < 2e-6) {
			return;
		}
		// behind a ridge the colour of the ground hidden at its foot does not show; and the sea ends at the shore, no strip is half
		// water and half land
		boolean hiddenA = rise[i][j - 1] < a0 - 1e-9, hiddenB = rise[k][j - 1] < b0 - 1e-9;
		boolean ownA = hiddenA || water[i][j - 1] != water[i][j], ownB = hiddenB || water[k][j - 1] != water[k][j];
		// the strip behind a near ridge goes on a little under it, so that no gap opens when the eye moves before the next picture
		double r = ring[j], under = r < 4000 ? Math.min(0.003, 9 / r) : 0;
		corner(i, r, hiddenA ? a0 - under : a0, ownA ? colour[i][j] : colour[i][j - 1]);
		corner(k, r, hiddenB ? b0 - under : b0, ownB ? colour[k][j] : colour[k][j - 1]);
		corner(k, r, b1, colour[k][j]);
		corner(i, r, a1, colour[i][j]);
	}

	private void corner(int i, double r, double up, int argb) {
		vertex(Math.sin(azimuth(i)) * r, up * r, -Math.cos(azimuth(i)) * r, argb);
	}

	private void vertex(double vx, double vy, double vz, int argb) {
		if (n == colours.length) {
			colours = Arrays.copyOf(colours, n * 2);
			corners = Arrays.copyOf(corners, n * 6);
		}
		corners[3 * n] = (float) vx;
		corners[3 * n + 1] = (float) vy;
		corners[3 * n + 2] = (float) vz;
		colours[n++] = argb;
	}

	/** What covers the ground there, in the light of the afternoon, paled by the air in between. */
	private int paint(HorizonModel land, int i, int j) {
		double sin = Math.sin(azimuth(i)), cos = Math.cos(azimuth(i)), r = far[i][j], gx = x + sin * r, gz = z - cos * r;
		Cover cover = land.cover(gx, gz);
		double light = 1, air = Math.exp(-r / CLEAR);
		if (height[i][j] <= 0 && !cover.water() && cover != Cover.SALT_WHITE) {
			cover = Cover.SEA;
		}
		water[i][j] = cover.water() || cover == Cover.SALT_WHITE;
		if (cover == Cover.SEA) {
			air *= 0.82; // the sea takes more of the sky, and more the farther it is
		} else if (!cover.water()) {
			int a = Math.max(0, j - 1), b = Math.min(RINGS - 1, j + 1), left = (i + DIRECTIONS - 1) % DIRECTIONS, right = (i + 1) % DIRECTIONS;
			double out = (height[i][b] - height[i][a]) / (ring[b] - ring[a]), across = (height[right][j] - height[left][j]) / (2 * r * 2 * Math.PI / DIRECTIONS);
			double slopeX = out * sin + across * cos, slopeZ = -out * cos + across * sin;
			// the sun to the south-west, half way up
			light = Math.clamp((0.72 + slopeX * 0.5 - slopeZ * 0.5) / Math.sqrt(1 + slopeX * slopeX + slopeZ * slopeZ) * 1.25, 0.45, 1.2);
			double steep = Math.hypot(slopeX, slopeZ);
			if (r < FINE && steep > 0.5 && cover != Cover.BUILT) {
				cover = Cover.ROCK;
			}
			light *= 0.94 + 0.12 * (CityHash.at((int) (gx / 90), (int) (gz / 90), 0x1770) % 100) / 100.0;
		}
		int rgb = cover.colour, argb = (int) (255 * air) << 24 | channel(rgb >> 16, light) << 16 | channel(rgb >> 8, light) << 8 | channel(rgb, light);
		double cap = cloud <= 0 || height[i][j] < CAP_FOOT || Math.hypot(gx - ERICE_X, gz - ERICE_Z) > CAP ? 0 : cloud * Math.min(1, (height[i][j] - CAP_FOOT) / (CAP_FULL - CAP_FOOT));
		return cap <= 0 ? argb : argb & 0xFF000000 | mixed(argb >> 16, CLOUD >> 16, cap) << 16 | mixed(argb >> 8, CLOUD >> 8, cap) << 8 | mixed(argb, CLOUD, cap);
	}

	private static int mixed(int a, int b, double part) {
		return (int) ((a & 0xFF) * (1 - part) + (b & 0xFF) * part);
	}

	private static int channel(int value, double light) {
		return Math.clamp((int) ((value & 0xFF) * light), 0, 255);
	}

	/** The houses one may see, the nearest first: how far each is, in eighths of a block, which piece of the map it is on, its number there. */
	private long[] houses(java.util.List<CityRepository.Loaded> towns) {
		long[] out = new long[4096];
		int count = 0;
		CityRepository.Loaded city = towns.isEmpty() ? null : towns.getFirst();
		for (int t = 0; t < towns.size() && t < 256; t++) {
			Lontane l = Lontane.of(towns.get(t));
			for (int k = 0; k < l.n; k++) {
				double dx = l.x[k] - x, dz = l.z[k] - z, r = Math.sqrt(dx * dx + dz * dz);
				if (r < housesFrom || r > HOUSES || l.top[k] - l.foot[k] < r * SMALLEST || t > 0 && city.data().city() && city.data().inRegion((int) l.x[k], (int) l.z[k])) {
					continue;
				}
				if (count == out.length) {
					out = Arrays.copyOf(out, count * 2);
				}
				out[count++] = (long) (r * 8) << 32 | (long) t << 24 | k;
			}
			for (int k = 0; k < l.trees; k++) {
				double dx = l.tx[k] - x, dz = l.tz[k] - z, r = Math.sqrt(dx * dx + dz * dz);
				if (r < housesFrom || r > TREES || t > 0 && city.data().city() && city.data().inRegion((int) l.tx[k], (int) l.tz[k])) {
					continue;
				}
				if (count == out.length) {
					out = Arrays.copyOf(out, count * 2);
				}
				out[count++] = (long) (r * 8) << 32 | (long) t << 24 | TREE | k;
			}
		}
		out = Arrays.copyOf(out, count);
		Arrays.sort(out);
		return out;
	}

	/** The pieces of street one may see, the nearest first, in the same way: from the ground a street is a line, and it is left out. */
	private long[] streets(java.util.List<CityRepository.Loaded> towns) {
		long[] out = new long[1024];
		int count = 0;
		CityRepository.Loaded city = towns.isEmpty() ? null : towns.getFirst();
		for (int t = 0; t < towns.size() && t < 256; t++) {
			Lontane l = Lontane.of(towns.get(t));
			for (int k = 0; k < l.streets; k++) {
				double mx = (l.sx0[k] + l.sx1[k]) / 2, mz = (l.sz0[k] + l.sz1[k]) / 2, dx = mx - x, dz = mz - z, r = Math.sqrt(dx * dx + dz * dz);
				if (r < housesFrom || r > STREETS || (y - l.sy0[k]) * l.half[k] * 2 < r * r * THINNEST * 0.5 || t > 0 && city.data().city() && city.data().inRegion((int) mx, (int) mz)) {
					continue;
				}
				if (count == out.length) {
					out = Arrays.copyOf(out, count * 2);
				}
				out[count++] = (long) (r * 8) << 32 | (long) t << 24 | k;
			}
		}
		out = Arrays.copyOf(out, count);
		Arrays.sort(out);
		return out;
	}

	/** A piece of street, flat on the ground. */
	private void street(Lontane l, int k, double r, int j) {
		double drop = r * r / CURVE + y, ax = l.sx0[k] - x, az = l.sz0[k] - z, bx = l.sx1[k] - x, bz = l.sz1[k] - z, y0 = l.sy0[k] - drop, y1 = l.sy1[k] - drop;
		if (Math.max(y0, y1) / r < horizon[towards((ax + bx) / 2, (az + bz) / 2)][j - 1] - 0.004) {
			return;
		}
		double dx = bx - ax, dz = bz - az, len = Math.max(0.01, Math.hypot(dx, dz)), sx = -dz / len * l.half[k], sz = dx / len * l.half[k];
		int argb = (int) (235 * Math.exp(-r / CLEAR) * Math.clamp((r - housesFrom) / 24, 0, 1)) << 24 | l.paved[k];
		vertex(ax + sx, y0, az + sz, argb);
		vertex(bx + sx, y1, bz + sz, argb);
		vertex(bx - sx, y1, bz - sz, argb);
		vertex(ax - sx, y0, az - sz, argb);
	}

	/** A tree: its crown, darker below, and the light on top of it. */
	private void tree(Lontane l, int k, double r, int j) {
		double dx = l.tx[k] - x, dz = l.tz[k] - z, drop = r * r / CURVE + y, high = l.ty[k] + l.tall[k] - drop, low = l.ty[k] + l.tall[k] * 0.32 - drop, w = l.crown[k];
		if (high / r < horizon[towards(dx, dz)][j - 1]) {
			return;
		}
		int alpha = (int) (255 * Math.exp(-r / CLEAR) * Math.clamp((r - housesFrom) / 24, 0, 1));
		// the side towards the eye, as wide as the crown whichever way one looks at it
		double sx = -dz / r * w, sz = dx / r * w, fx = -dx / r * w, fz = -dz / r * w;
		wall(dx + fx * 0.6, dz + fz * 0.6, sx, sz, low, high - w * 0.25, alpha << 24 | lit(l.leaves[k], 0.86));
		if (high < 0) {
			int top = alpha << 24 | lit(l.leaves[k], 1.12);
			vertex(dx + sx + fx * 0.6, high - w * 0.25, dz + sz + fz * 0.6, top);
			vertex(dx - sx + fx * 0.6, high - w * 0.25, dz - sz + fz * 0.6, top);
			vertex(dx - sx * 0.8 - fx, high, dz - sz * 0.8 - fz, top);
			vertex(dx + sx * 0.8 - fx, high, dz + sz * 0.8 - fz, top);
		}
	}

	private static double far(long house) {
		return (house >>> 32) / 8.0;
	}

	private int towards(double dx, double dz) {
		return Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (2 * Math.PI) * DIRECTIONS), DIRECTIONS);
	}

	/** A house: the walls that look this way, and the roof for who is higher than it. */
	private void house(Lontane l, int k, double r, int j) {
		double dx = l.x[k] - x, dz = l.z[k] - z, drop = r * r / CURVE + y, low = l.foot[k] - drop, high = l.top[k] - drop;
		if (high / r < horizon[towards(dx, dz)][j - 1]) {
			return; // behind a hill
		}
		// it comes out of the air a little at a time where the world of the game ends
		int alpha = (int) (255 * Math.exp(-r / CLEAR) * Math.clamp((r - housesFrom) / 24, 0, 1));
		double ax = l.ax[k], az = l.az[k], bx = l.bx[k], bz = l.bz[k];
		for (int side = 0; side < 4; side++) {
			double sx = side == 0 ? ax : side == 1 ? bx : side == 2 ? -ax : -bx, sz = side == 0 ? az : side == 1 ? bz : side == 2 ? -az : -bz; // from the middle of the house to that of the wall
			double mx = dx + sx, mz = dz + sz, deep = Math.hypot(sx, sz);
			if (mx * sx + mz * sz >= 0 || deep < 0.01) {
				continue; // it looks the other way
			}
			double wx = side % 2 == 0 ? bx : ax, wz = side % 2 == 0 ? bz : az, light = 0.76 + 0.26 * (sz - sx) / deep / Math.sqrt(2); // the sun to the south-west
			wall(mx, mz, wx, wz, low, high, alpha << 24 | lit(l.wall[k], light));
			openings(l, k, r, mx, mz, wx, wz, low + 2, high, alpha, light);
		}
		if (high < 0) {
			boolean edge = !l.tiled[k] && r < PARAPETS;
			if (edge) { // the parapet round the terrace
				roof(dx, high, dz, ax, az, bx, bz, alpha << 24 | lit(l.wall[k], 1.02));
			}
			double a = Math.hypot(ax, az), b = Math.hypot(bx, bz), ka = edge ? Math.max(0, 1 - 0.7 / a) : 1, kb = edge ? Math.max(0, 1 - 0.7 / b) : 1;
			roof(dx, high, dz, ax * ka, az * ka, bx * kb, bz * kb, alpha << 24 | lit(l.roof[k], 0.98));
		}
	}

	private void roof(double dx, double high, double dz, double ax, double az, double bx, double bz, int argb) {
		vertex(dx + ax + bx, high, dz + az + bz, argb);
		vertex(dx + ax - bx, high, dz + az - bz, argb);
		vertex(dx - ax - bx, high, dz - az - bz, argb);
		vertex(dx - ax + bx, high, dz - az + bz, argb);
	}

	private void wall(double mx, double mz, double wx, double wz, double low, double high, int argb) {
		vertex(mx - wx, low, mz - wz, argb);
		vertex(mx + wx, low, mz + wz, argb);
		vertex(mx + wx, high, mz + wz, argb);
		vertex(mx - wx, high, mz - wz, argb);
	}

	/** Its windows, one by one near by, a shadow for each floor farther off. */
	private void openings(Lontane l, int k, double r, double mx, double mz, double wx, double wz, double ground, double high, int alpha, double light) {
		double half = Math.hypot(wx, wz), storey = (high - ground) / l.floors[k];
		if (r > FLOORS || half < 1.4 || storey < 2) {
			return;
		}
		int dark = lit(DARK, light + 0.15);
		int many = r > WINDOWS ? 1 : Math.clamp((int) (half * 2 / 3.6), 1, 12);
		for (int f = 0; f < l.floors[k]; f++) {
			double foot = ground + f * storey + storey * 0.3, head = foot + storey * (r > WINDOWS ? 0.36 : 0.46);
			for (int w = 0; w < many; w++) {
				double t = (2 * w + 1.0) / many - 1, part = r > WINDOWS ? 0.86 : 0.6 / half; // so wide, of the half of the wall
				int a = r > WINDOWS ? alpha * 3 / 10 : alpha * 8 / 10;
				wall(mx + wx * t, mz + wz * t, wx * part, wz * part, foot, head, a << 24 | dark);
			}
		}
	}

	/** By night a window or two with somebody at home, on the wall that looks this way. */
	private void lit(Lontane l, int k, double r) {
		int h = CityHash.at(k, l.n, 0x17C3);
		double dx = l.x[k] - x, dz = l.z[k] - z, drop = r * r / CURVE + y, high = l.top[k] - drop;
		int j = Arrays.binarySearch(ring, r);
		j = Math.clamp((j < 0 ? -j - 1 : j) - 1, 0, RINGS - 1);
		if (h % 5 == 0 || high / r < horizon[towards(dx, dz)][j]) {
			return;
		}
		boolean first = Math.abs(dx * l.ax[k] + dz * l.az[k]) / Math.hypot(l.ax[k], l.az[k]) > Math.abs(dx * l.bx[k] + dz * l.bz[k]) / Math.hypot(l.bx[k], l.bz[k]);
		double sx = first ? l.ax[k] : l.bx[k], sz = first ? l.az[k] : l.bz[k], wx = first ? l.bx[k] : l.ax[k], wz = first ? l.bz[k] : l.az[k], way = dx * sx + dz * sz > 0 ? -1 : 1, half = Math.hypot(wx, wz);
		double storey = (l.top[k] - l.foot[k] - 2) / l.floors[k], size = Math.max(0.55, r * 0.0005);
		for (int w = 0; w < 1 + h / 5 % 2; w++) {
			double t = ((h / 10 + w * 37) % 100) / 100.0 * 1.6 - 0.8, up = l.foot[k] + 2 + storey * ((h / 1000 + w) % l.floors[k] + 0.55) - drop;
			int alpha = (int) (255 * Math.exp(-r / CLEAR) * Math.clamp((r - housesFrom) / 24, 0, 1) * (0.55 + 0.45 * (h / 7 % 10) / 10.0));
			wall(dx + sx * way + wx * t, dz + sz * way + wz * t, wx * size / half, wz * size / half, up - size, up + size, alpha << 24 | (h % 11 == 0 ? 0xF4F1E4 : LIT));
		}
	}

	/** A colour in a light: 1 as it is. */
	static int lit(int rgb, double light) {
		return channel(rgb >> 16, light) << 16 | channel(rgb >> 8, light) << 8 | channel(rgb, light);
	}

	/** A lamp for every built-up hectare that can be seen, a dozen more for the houses of Erice. */
	private void lights(HorizonModel land, TerrainModel near) {
		for (int cz = 0; cz < land.rows; cz++) {
			for (int cx = 0; cx < land.cols; cx++) {
				double mx = land.minX + (cx + 0.5) * land.cell, mz = land.minZ + (cz + 0.5) * land.cell;
				if (land.cover(mx, mz) != Cover.BUILT) {
					continue;
				}
				for (int k = 0; k < 2; k++) {
					int h = CityHash.at(cx, cz, 0x17A0 + k);
					lamp(land, near, mx + (h % 80) - 40, mz + (h / 80 % 80) - 40, h / 6400);
				}
			}
		}
	}

	private void lamp(HorizonModel land, TerrainModel near, double lx, double lz, int h) {
		double dx = lx - x, dz = lz - z, r = Math.hypot(dx, dz);
		if (r < ring[0] * 1.6 || r > FARTHEST) {
			return;
		}
		double up = (SEA + ground(land, near, lx, lz, r) + 4 - r * r / CURVE - y) / r; // a lamp by a door
		int i = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (2 * Math.PI) * DIRECTIONS), DIRECTIONS);
		int j = Arrays.binarySearch(ring, r * 0.97);
		j = Math.clamp((j < 0 ? -j - 1 : j) - 1, 0, RINGS - 1);
		if (up < horizon[i][j]) {
			return; // behind a hill
		}
		// a small square turned to the eye, never smaller than a point of the screen
		double size = Math.max(0.6, r * 0.00055), sx = -dz / r * size, sz = dx / r * size, vy = up * r;
		int alpha = (int) (255 * Math.exp(-r / CLEAR) * (0.6 + 0.4 * (h % 10) / 10.0)), rgb = h % 7 == 0 ? 0xF4F1E4 : 0xFFCF8E;
		vertex(dx - sx, vy - size, dz - sz, alpha << 24 | rgb);
		vertex(dx + sx, vy - size, dz + sz, alpha << 24 | rgb);
		vertex(dx + sx, vy + size, dz + sz, alpha << 24 | rgb);
		vertex(dx - sx, vy + size, dz - sz, alpha << 24 | rgb);
	}
}
