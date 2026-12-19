package it.trapanimafia.world.map;

import it.trapanimafia.world.route.StreetGraph;

import java.util.List;

/**
 * A window on the map of the city: the tiles turned, moved and enlarged as wanted, the walk to follow in blue, the pins of the
 * places, the arrow of who looks. Drawn pixel by pixel into an array that the client uploads as a texture (the minimap is a
 * disc, the map of the phone a rectangle). Pure, so that the tests can look at it.
 */
public final class MapView {
	/** Gives the tiles; null for one that is still being drawn. */
	@FunctionalInterface
	public interface Tiles {
		int[] tile(int level, int tx, int tz);
	}

	/** A place on the map. {@code stay}: shown on the rim of the disc when it is farther than that. */
	public record Pin(double x, double z, int colour, boolean stay) {
	}

	/** What a pixel is when nothing is known of it yet. */
	private static final int BLANK = 0xFFDAD3C4;
	private static final int ROUTE = 0x2F7BF0, ROUTE_EDGE = 0xFFFFFF, WALKED = 0x9DB4CF;

	public final int w, h;
	/** Colours with their transparency (ARGB), row by row. */
	public final int[] px;
	private final boolean round;
	private final double radius;

	private double cx, cz, blocks, sin, cos;

	// the tiles of the last pixel
	private Tiles tiles;
	private int level, lastX = Integer.MIN_VALUE, lastZ;
	private int[] last;

	public MapView(int w, int h, boolean round) {
		this.w = w;
		this.h = h;
		this.round = round;
		this.radius = Math.min(w, h) / 2.0 - 1;
		px = new int[w * h];
	}

	/**
	 * Draws the map.
	 *
	 * @param blocks how many blocks a pixel covers
	 * @param yaw    the direction that is up, as the game gives it for the player (0 = south, 90 = west, 180 = north)
	 */
	public void map(Tiles tiles, double cx, double cz, double blocks, double yaw) {
		this.tiles = tiles;
		this.cx = cx;
		this.cz = cz;
		this.blocks = blocks;
		// the direction (-sin yaw, cos yaw) goes up
		double up = Math.toRadians(yaw);
		sin = -Math.sin(up);
		cos = Math.cos(up);
		level = 0;
		while (level < MapTile.LEVELS - 1 && MapTile.blocks(level) < blocks * 0.8) {
			level++;
		}
		lastX = Integer.MIN_VALUE;
		double texel = MapTile.blocks(level);
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				double u = i + 0.5 - w / 2.0, v = j + 0.5 - h / 2.0;
				int alpha = 255;
				if (round) {
					double d = Math.sqrt(u * u + v * v);
					if (d > radius) {
						px[j * w + i] = 0;
						continue;
					}
					alpha = d > radius - 1 ? (int) (255 * (radius - d)) : 255;
				}
				// right is the direction that is up turned a quarter clockwise
				double x = cx + (-u * cos - v * sin) * blocks, z = cz + (u * sin - v * cos) * blocks;
				px[j * w + i] = alpha << 24 | smooth(x / texel - 0.5, z / texel - 0.5) & 0xFFFFFF;
			}
		}
	}

	/** Where a place falls on the picture: {x, y} in pixels. */
	public double[] place(double x, double z) {
		double dx = (x - cx) / blocks, dz = (z - cz) / blocks;
		return new double[] {w / 2.0 + (-dx * cos + dz * sin), h / 2.0 + (-dx * sin - dz * cos)};
	}

	/** The place under a point of the picture, in blocks. */
	public double[] under(double i, double j) {
		double u = i - w / 2.0, v = j - h / 2.0;
		return new double[] {cx + (-u * cos - v * sin) * blocks, cz + (u * sin - v * cos) * blocks};
	}

	private int smooth(double x, double z) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		int fx = (int) ((x - x0) * 256), fz = (int) ((z - z0) * 256);
		int a = texel(x0, z0), b = texel(x0 + 1, z0), c = texel(x0, z0 + 1), d = texel(x0 + 1, z0 + 1);
		int wa = (256 - fx) * (256 - fz), wb = fx * (256 - fz), wc = (256 - fx) * fz, wd = fx * fz;
		int r = (a >> 16 & 0xFF) * wa + (b >> 16 & 0xFF) * wb + (c >> 16 & 0xFF) * wc + (d >> 16 & 0xFF) * wd;
		int g = (a >> 8 & 0xFF) * wa + (b >> 8 & 0xFF) * wb + (c >> 8 & 0xFF) * wc + (d >> 8 & 0xFF) * wd;
		int bl = (a & 0xFF) * wa + (b & 0xFF) * wb + (c & 0xFF) * wc + (d & 0xFF) * wd;
		return r >> 16 << 16 | g >> 16 << 8 | bl >> 16;
	}

	private int texel(int x, int z) {
		int tx = Math.floorDiv(x, MapTile.SIZE), tz = Math.floorDiv(z, MapTile.SIZE);
		if (tx != lastX || tz != lastZ || lastX == Integer.MIN_VALUE) {
			lastX = tx;
			lastZ = tz;
			last = tiles.tile(level, tx, tz);
		}
		return last == null ? BLANK : last[(z - tz * MapTile.SIZE) * MapTile.SIZE + x - tx * MapTile.SIZE];
	}

	// ------------------------------------------------------------------ what lies on the map

	/** The walk to follow: what is done of it pale, the rest blue with a white edge. */
	public void route(StreetGraph.Path path, double[] along, double done, double width) {
		for (int pass = 0; pass < 2; pass++) {
			for (int i = 1; i < path.size(); i++) {
				boolean walked = along[i] <= done;
				if (walked && pass == 0) {
					continue;
				}
				double[] a = place(path.x()[i - 1], path.z()[i - 1]), b = place(path.x()[i], path.z()[i]);
				if (along[i - 1] < done && !walked) {
					double t = (done - along[i - 1]) / (along[i] - along[i - 1]);
					a = new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
				}
				stroke(a[0], a[1], b[0], b[1], pass == 0 ? width / 2 + 1.2 : walked ? width / 2 - 0.3 : width / 2, pass == 0 ? ROUTE_EDGE : walked ? WALKED : ROUTE);
			}
		}
	}

	/** A stroke with smooth edges and round ends. */
	public void stroke(double ax, double ay, double bx, double by, double half, int c) {
		int i0 = (int) Math.max(0, Math.floor(Math.min(ax, bx) - half - 1)), i1 = (int) Math.min(w - 1, Math.ceil(Math.max(ax, bx) + half + 1));
		int j0 = (int) Math.max(0, Math.floor(Math.min(ay, by) - half - 1)), j1 = (int) Math.min(h - 1, Math.ceil(Math.max(ay, by) + half + 1));
		double dx = bx - ax, dy = by - ay, len2 = dx * dx + dy * dy;
		for (int j = j0; j <= j1; j++) {
			for (int i = i0; i <= i1; i++) {
				double x = i + 0.5, y = j + 0.5;
				double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (y - ay) * dy) / len2, 0, 1);
				blend(i, j, c, half + 0.5 - Math.hypot(ax + t * dx - x, ay + t * dy - y));
			}
		}
	}

	/** The pins, the ones too far away that must stay in sight on the rim of the picture. */
	public void pins(List<Pin> pins, double size) {
		for (Pin p : pins) {
			double[] at = place(p.x, p.z);
			double u = at[0] - w / 2.0, v = at[1] - h / 2.0, scale = size;
			if (round) {
				double d = Math.hypot(u, v), most = radius - size - 2;
				if (d > most) {
					if (!p.stay) {
						continue;
					}
					u *= most / d;
					v *= most / d;
					scale = size * 0.8;
				}
			} else if (Math.abs(u) > w / 2.0 - size || Math.abs(v) > h / 2.0 - size) {
				if (!p.stay) {
					continue;
				}
				u = Math.clamp(u, size + 1 - w / 2.0, w / 2.0 - size - 1);
				v = Math.clamp(v, size + 1 - h / 2.0, h / 2.0 - size - 1);
				scale = size * 0.8;
			}
			double x = w / 2.0 + u, y = h / 2.0 + v;
			stroke(x, y, x, y, scale + 1.4, 0x2A2420);
			stroke(x, y, x, y, scale + 0.4, 0xFFFFFF);
			stroke(x, y, x, y, scale - 0.9, p.colour);
		}
	}

	/** Who looks: an arrow in the middle of a place, turned as they are. {@code yaw} as the game gives it. */
	public void arrow(double x, double z, double yaw, double size, int colour) {
		double[] at = place(x, z);
		double a = Math.toRadians(yaw), dx = -Math.sin(a), dz = Math.cos(a);
		// the direction on the picture
		double ux = -dx * cos + dz * sin, uy = -dx * sin - dz * cos;
		double[][] tip = {{at[0] + ux * size, at[1] + uy * size}, {at[0] - ux * size * 0.75 - uy * size * 0.75, at[1] - uy * size * 0.75 + ux * size * 0.75},
				{at[0] - ux * size * 0.3, at[1] - uy * size * 0.3}, {at[0] - ux * size * 0.75 + uy * size * 0.75, at[1] - uy * size * 0.75 - ux * size * 0.75}};
		for (int pass = 0; pass < 2; pass++) {
			double grow = pass == 0 ? 1.6 : 0;
			int c = pass == 0 ? 0xFFFFFF : colour;
			int r = (int) Math.ceil(size + 3);
			for (int j = (int) at[1] - r; j <= at[1] + r; j++) {
				for (int i = (int) at[0] - r; i <= at[0] + r; i++) {
					double d = Math.max(0, inside(tip, i + 0.5, j + 0.5) ? -10 : edge(tip, i + 0.5, j + 0.5));
					blend(i, j, c, inside(tip, i + 0.5, j + 0.5) ? 1 : grow + 0.5 - d);
				}
			}
		}
	}

	private static boolean inside(double[][] p, double x, double y) {
		boolean in = false;
		for (int a = 0, b = p.length - 1; a < p.length; b = a++) {
			if (p[a][1] > y != p[b][1] > y && x < (p[b][0] - p[a][0]) * (y - p[a][1]) / (p[b][1] - p[a][1]) + p[a][0]) {
				in = !in;
			}
		}
		return in;
	}

	private static double edge(double[][] p, double x, double y) {
		double best = Double.MAX_VALUE;
		for (int a = 0, b = p.length - 1; a < p.length; b = a++) {
			double dx = p[b][0] - p[a][0], dy = p[b][1] - p[a][1], len2 = dx * dx + dy * dy;
			double t = len2 == 0 ? 0 : Math.clamp(((x - p[a][0]) * dx + (y - p[a][1]) * dy) / len2, 0, 1);
			best = Math.min(best, Math.hypot(p[a][0] + t * dx - x, p[a][1] + t * dy - y));
		}
		return best;
	}

	/** The rim of the disc: dark outside, brass inside. */
	public void rim(int brass, int dark) {
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				double d = radius - Math.hypot(i + 0.5 - w / 2.0, j + 0.5 - h / 2.0);
				if (d < 0 || d > 6) {
					continue;
				}
				if (d < 4.4) {
					int c = d < 1.4 ? dark : d < 3.4 ? brass : dark;
					blend(i, j, c, d < 3.4 ? 1 : 4.4 - d);
				}
			}
		}
	}

	private void blend(int i, int j, int c, double cover) {
		if (cover <= 0 || i < 0 || j < 0 || i >= w || j >= h) {
			return;
		}
		int at = j * w + i, was = px[at];
		if (was >>> 24 == 0) {
			return; // outside of the disc
		}
		px[at] = was & 0xFF000000 | (cover >= 1 ? c & 0xFFFFFF : MapTile.mix(was & 0xFFFFFF, c & 0xFFFFFF, cover));
	}
}
