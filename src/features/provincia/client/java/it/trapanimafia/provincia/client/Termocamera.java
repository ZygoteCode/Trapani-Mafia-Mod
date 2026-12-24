package it.trapanimafia.provincia.client;

import java.util.List;

/**
 * What a thermal camera shows (phase 26 [VF-22]): a small picture, made of rays that go from the eye through the smoke, which it does not see, to the first wall or the first body, and take the colour of how warm that is. No effect on
 * the world, and none on what the eyes see. Pure.
 */
public final class Termocamera {
	public static final int W = 80, H = 60;
	/** How far it sees, in blocks; the half of its field, across and up, as tangents. */
	private static final double FAR = 18, TX = 0.72, TY = 0.54;

	/** What is around: whether a cell is full, and how warm a point of it is, 0 to 1. */
	public interface Mondo {
		boolean pieno(int x, int y, int z);

		double calore(double x, double y, double z);
	}

	/** Somebody: their box, how warm they are. */
	public record Corpo(double x0, double y0, double z0, double x1, double y1, double z1, double caldo) {
	}

	private Termocamera() {
	}

	/** Works out one row in {@code step}, from {@code first} on: the others keep what they had, as the slow screens of these things do. {@code f}, {@code u}, {@code l}: forward, up, left. */
	public static void guarda(int[] out, int first, int step, double[] eye, double[] f, double[] u, double[] l, Mondo world, List<Corpo> bodies) {
		for (int j = first; j < H; j += step) {
			double v = -((j + 0.5) / H * 2 - 1) * TY;
			for (int i = 0; i < W; i++) {
				double h = -((i + 0.5) / W * 2 - 1) * TX;
				double dx = f[0] + u[0] * v + l[0] * h, dy = f[1] + u[1] * v + l[1] * h, dz = f[2] + u[2] * v + l[2] * h, n = Math.sqrt(dx * dx + dy * dy + dz * dz);
				out[j * W + i] = colore(raggio(eye[0], eye[1], eye[2], dx / n, dy / n, dz / n, world, bodies));
			}
		}
	}

	/** How warm what a ray meets is. */
	static double raggio(double ex, double ey, double ez, double dx, double dy, double dz, Mondo world, List<Corpo> bodies) {
		double near = FAR, warm = -1;
		for (Corpo b : bodies) {
			double t0 = 0, t1 = near;
			double[] o = {ex, ey, ez}, d = {dx, dy, dz}, lo = {b.x0, b.y0, b.z0}, hi = {b.x1, b.y1, b.z1};
			for (int k = 0; k < 3 && t0 <= t1; k++) {
				if (Math.abs(d[k]) < 1e-9) {
					t1 = o[k] < lo[k] || o[k] > hi[k] ? -1 : t1;
					continue;
				}
				double a = (lo[k] - o[k]) / d[k], c = (hi[k] - o[k]) / d[k];
				t0 = Math.max(t0, Math.min(a, c));
				t1 = Math.min(t1, Math.max(a, c));
			}
			if (t0 <= t1 && t0 > 0.05) {
				// the middle of a body is warmer than its edges, the head more than the coat
				double side = Math.min(1, (t1 - t0) / 0.55), up = (ey + dy * t0 - b.y0) / (b.y1 - b.y0);
				near = t0;
				warm = b.caldo * (0.72 + 0.2 * side + (up > 0.76 ? 0.08 : 0));
			}
		}
		int x = (int) Math.floor(ex), y = (int) Math.floor(ey), z = (int) Math.floor(ez);
		int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
		double ax = dx == 0 ? 1e9 : Math.abs(1 / dx), ay = dy == 0 ? 1e9 : Math.abs(1 / dy), az = dz == 0 ? 1e9 : Math.abs(1 / dz);
		double mx = dx == 0 ? 1e9 : (dx > 0 ? x + 1 - ex : ex - x) * ax, my = dy == 0 ? 1e9 : (dy > 0 ? y + 1 - ey : ey - y) * ay, mz = dz == 0 ? 1e9 : (dz > 0 ? z + 1 - ez : ez - z) * az;
		double t = 0, face = 0;
		while (t < near) {
			if (mx <= my && mx <= mz) {
				x += sx;
				t = mx;
				mx += ax;
				face = 0.012;
			} else if (my <= mz) {
				y += sy;
				t = my;
				my += ay;
				face = sy > 0 ? 0.03 : -0.03;
			} else {
				z += sz;
				t = mz;
				mz += az;
				face = -0.012;
			}
			if (t < near && world.pieno(x, y, z)) {
				double at = Math.max(0, t - 1e-3);
				return Math.clamp(world.calore(ex + dx * at, ey + dy * at, ez + dz * at) + face - t * 0.004, 0, 1);
			}
		}
		return warm >= 0 ? Math.clamp(warm, 0, 1) : 0.04;
	}

	/** The colours of the screen, from cold to hot: each a little lighter than the one before. */
	private static final int[][] SCALA = {{8, 6, 26}, {44, 12, 96}, {120, 22, 122}, {196, 48, 74}, {240, 120, 32}, {255, 200, 60}, {255, 252, 226}};

	/** The colour of a warmth, 0 to 1. */
	public static int colore(double warm) {
		double at = Math.clamp(warm, 0, 1) * (SCALA.length - 1);
		int k = Math.min(SCALA.length - 2, (int) at);
		double part = at - k;
		int out = 0xFF;
		for (int c = 0; c < 3; c++) {
			out = out << 8 | (int) Math.round(SCALA[k][c] + (SCALA[k + 1][c] - SCALA[k][c]) * part);
		}
		return out;
	}
}
