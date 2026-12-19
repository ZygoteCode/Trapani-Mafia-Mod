package it.trapanimafia.importer;

import it.trapanimafia.world.city.LandMask;

import java.util.Arrays;
import java.util.BitSet;

/**
 * Builds the land/sea mask of the region from OSM coastline ways.
 * <p>
 * OSM coastlines are directed with land on the left. Each segment is drawn as an 8-connected line
 * into a 1 m raster and leaves "sea" hints on its right side and "land" hints on its left side.
 * Connected components of non-coast cells (4-connected, so they cannot leak through diagonal steps)
 * are then classified by majority vote of the hints they contain. Components without hints are land.
 * This needs no hand-picked seed points and tolerates a few wrongly oriented ways.
 */
final class CoastlineRasterizer {
	private final int minX, minZ, width, height;
	private final BitSet coast;
	private final BitSet seaHint;
	private final BitSet landHint;
	int segments;

	CoastlineRasterizer(int minX, int minZ, int maxX, int maxZ) {
		this.minX = minX;
		this.minZ = minZ;
		this.width = maxX - minX + 1;
		this.height = maxZ - minZ + 1;
		long cells = (long) width * height;
		if (cells > Integer.MAX_VALUE - 64) {
			throw new IllegalArgumentException("Region too large for the coastline raster: " + cells + " cells");
		}
		this.coast = new BitSet((int) cells);
		this.seaHint = new BitSet((int) cells);
		this.landHint = new BitSet((int) cells);
	}

	/** Adds a directed coastline segment in decimetres (land on the left). */
	void addSegment(double x0dm, double z0dm, double x1dm, double z1dm) {
		segments++;
		int bx0 = (int) Math.floor(x0dm / 10.0);
		int bz0 = (int) Math.floor(z0dm / 10.0);
		int bx1 = (int) Math.floor(x1dm / 10.0);
		int bz1 = (int) Math.floor(z1dm / 10.0);
		drawLine(bx0, bz0, bx1, bz1);
		double dx = x1dm - x0dm;
		double dz = z1dm - z0dm;
		double len = Math.hypot(dx, dz);
		if (len < 1e-6) {
			return;
		}
		// right-hand normal in block space (x east, z south) is (-dz, dx)
		double nx = -dz / len;
		double nz = dx / len;
		int samples = Math.max(1, (int) (len / 40.0)); // one sample every ~4 m
		for (int i = 0; i < samples; i++) {
			double t = (i + 0.5) / samples;
			double px = x0dm + dx * t;
			double pz = z0dm + dz * t;
			hint(seaHint, px + nx * 20.0, pz + nz * 20.0);
			hint(landHint, px - nx * 20.0, pz - nz * 20.0);
		}
	}

	private void hint(BitSet target, double xdm, double zdm) {
		int px = (int) Math.floor(xdm / 10.0) - minX;
		int pz = (int) Math.floor(zdm / 10.0) - minZ;
		if (px >= 0 && pz >= 0 && px < width && pz < height) {
			target.set(pz * width + px);
		}
	}

	private void drawLine(int x0, int z0, int x1, int z1) {
		int dx = Math.abs(x1 - x0);
		int dz = -Math.abs(z1 - z0);
		int sx = x0 < x1 ? 1 : -1;
		int sz = z0 < z1 ? 1 : -1;
		int err = dx + dz;
		int x = x0, z = z0;
		int guard = 0;
		while (true) {
			int px = x - minX;
			int pz = z - minZ;
			if (px >= 0 && pz >= 0 && px < width && pz < height) {
				coast.set(pz * width + px);
			}
			if ((x == x1 && z == z1) || ++guard > 5_000_000) {
				break;
			}
			int e2 = 2 * err;
			if (e2 >= dz) {
				err += dz;
				x += sx;
			}
			if (e2 <= dx) {
				err += dx;
				z += sz;
			}
		}
	}

	record Result(LandMask mask, long seaCells, long landCells, int seaComponents, int landComponents,
				  int contestedComponents) {
	}

	Result build() {
		// hints that fell on coast pixels are meaningless
		seaHint.andNot(coast);
		landHint.andNot(coast);
		BitSet visited = new BitSet(width * height);
		BitSet sea = new BitSet(width * height);
		int seaComponents = 0, landComponents = 0, contested = 0;
		BitSet[] hintSets = {seaHint, landHint};
		for (BitSet hints : hintSets) {
			for (int idx = hints.nextSetBit(0); idx >= 0; idx = hints.nextSetBit(idx + 1)) {
				if (visited.get(idx)) {
					continue;
				}
				long[] votes = new long[2];
				fill(idx, visited, votes);
				if (votes[0] > votes[1]) {
					fill(idx, sea, null);
					seaComponents++;
				} else {
					landComponents++;
				}
				if (votes[0] > 0 && votes[1] > 0) {
					contested++;
				}
			}
		}
		// Encode land runs (everything not sea, coast pixels included)
		int[] rowStart = new int[height + 1];
		int[] runs = new int[1 << 16];
		int pos = 0;
		long land = 0;
		for (int z = 0; z < height; z++) {
			rowStart[z] = pos;
			int base = z * width;
			int x = 0;
			while (x < width) {
				int idx = sea.nextClearBit(base + x);
				if (idx >= base + width) {
					break;
				}
				int start = idx - base;
				int nextSea = sea.nextSetBit(base + start);
				int end = (nextSea < 0 || nextSea >= base + width) ? width : nextSea - base;
				if (pos + 2 > runs.length) {
					runs = Arrays.copyOf(runs, runs.length * 2);
				}
				runs[pos++] = minX + start;
				runs[pos++] = minX + end;
				land += end - start;
				x = end;
			}
		}
		rowStart[height] = pos;
		long total = (long) width * height;
		return new Result(new LandMask(minZ, rowStart, Arrays.copyOf(runs, pos)), total - land, land,
				seaComponents, landComponents, contested);
	}

	/** 4-connected scanline fill over non-coast cells; counts hints when {@code votes} is given. */
	private void fill(int seed, BitSet target, long[] votes) {
		int[] stack = new int[1 << 12];
		int sp = 0;
		stack[sp++] = seed;
		while (sp > 0) {
			int cur = stack[--sp];
			if (target.get(cur) || coast.get(cur)) {
				continue;
			}
			int cz = cur / width;
			int cx = cur - cz * width;
			int base = cz * width;
			int left = cx;
			while (left > 0 && !target.get(base + left - 1) && !coast.get(base + left - 1)) {
				left--;
			}
			int right = cx;
			while (right < width - 1 && !target.get(base + right + 1) && !coast.get(base + right + 1)) {
				right++;
			}
			target.set(base + left, base + right + 1);
			if (votes != null) {
				votes[0] += countSet(seaHint, base + left, base + right + 1);
				votes[1] += countSet(landHint, base + left, base + right + 1);
			}
			for (int nz = cz - 1; nz <= cz + 1; nz += 2) {
				if (nz < 0 || nz >= height) {
					continue;
				}
				int nbase = nz * width;
				boolean inRun = false;
				for (int x = left; x <= right; x++) {
					int n = nbase + x;
					boolean open = !target.get(n) && !coast.get(n);
					if (open && !inRun) {
						if (sp == stack.length) {
							stack = Arrays.copyOf(stack, stack.length * 2);
						}
						stack[sp++] = n;
						inRun = true;
					} else if (!open) {
						inRun = false;
					}
				}
			}
		}
	}

	private static int countSet(BitSet bits, int from, int to) {
		int count = 0;
		for (int i = bits.nextSetBit(from); i >= 0 && i < to; i = bits.nextSetBit(i + 1)) {
			count++;
		}
		return count;
	}
}
