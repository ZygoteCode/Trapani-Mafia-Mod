package it.trapanimafia.world.city;

import java.util.Arrays;

/**
 * Run-length encoded land/sea raster at 1 block resolution.
 * Row {@code r} covers block z = {@code minZ + r}; its runs are half-open land intervals [start, end) in block x.
 */
public final class LandMask {
	private final int minZ;
	private final int[] rowStart;
	private final int[] runs;

	public LandMask(int minZ, int[] rowStart, int[] runs) {
		this.minZ = minZ;
		this.rowStart = rowStart;
		this.runs = runs;
	}

	public int minZ() {
		return minZ;
	}

	public int rows() {
		return rowStart.length - 1;
	}

	public int[] rowStart() {
		return rowStart;
	}

	public int[] runs() {
		return runs;
	}

	/** True when the column is land. Outside the raster everything is sea. */
	public boolean isLand(int x, int z) {
		int r = z - minZ;
		if (r < 0 || r >= rows()) {
			return false;
		}
		int from = rowStart[r];
		int to = rowStart[r + 1];
		// runs are stored as flattened pairs; binary search on starts
		int lo = 0, hi = (to - from) / 2 - 1;
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			int start = runs[from + mid * 2];
			int end = runs[from + mid * 2 + 1];
			if (x < start) {
				hi = mid - 1;
			} else if (x >= end) {
				lo = mid + 1;
			} else {
				return true;
			}
		}
		return false;
	}

	/** Fills a 16x16 (or any size) window, row-major: out[dz * w + dx]. */
	public void fill(int x0, int z0, int w, int h, boolean[] out) {
		Arrays.fill(out, 0, w * h, false);
		for (int dz = 0; dz < h; dz++) {
			int r = z0 + dz - minZ;
			if (r < 0 || r >= rows()) {
				continue;
			}
			for (int i = rowStart[r]; i < rowStart[r + 1]; i += 2) {
				int s = Math.max(runs[i], x0);
				int e = Math.min(runs[i + 1], x0 + w);
				for (int x = s; x < e; x++) {
					out[dz * w + (x - x0)] = true;
				}
			}
		}
	}

	/** Number of land columns (square metres). */
	public long landArea() {
		long total = 0;
		for (int i = 0; i + 1 < runs.length; i += 2) {
			total += runs[i + 1] - runs[i];
		}
		return total;
	}
}
