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

	private final double x, y, z, cloud;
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

	private Panorama(double x, double y, double z, double nearest, double cloud) {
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
		HorizonModel horizon = HorizonModel.get();
		return horizon == null ? null : new Panorama(x, y, z, nearest, cloud).draw(horizon);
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
		for (int j = RINGS - 1; j > 0; j--) {
			for (int i = 0; i < DIRECTIONS; i++) {
				quad(i, (i + 1) % DIRECTIONS, j);
			}
		}
		float[] c = Arrays.copyOf(corners, n * 3);
		int[] p = Arrays.copyOf(colours, n);
		n = 0;
		lights(land, near);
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
