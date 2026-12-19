package it.trapanimafia.world.city;

import java.util.Arrays;

/**
 * Polygon with holes in decimetre units of the block grid (10 units = 1 block).
 * Rings are implicitly closed. Containment uses the even-odd rule over all rings,
 * so inner rings (courtyards) are holes regardless of their winding.
 */
public final class Polygon2 {
	private final int[][] xs;
	private final int[][] zs;
	public final int minX;
	public final int minZ;
	public final int maxX;
	public final int maxZ;

	public Polygon2(int[][] xs, int[][] zs) {
		if (xs.length != zs.length || xs.length == 0) {
			throw new IllegalArgumentException("Invalid rings");
		}
		this.xs = xs;
		this.zs = zs;
		int mnx = Integer.MAX_VALUE, mnz = Integer.MAX_VALUE, mxx = Integer.MIN_VALUE, mxz = Integer.MIN_VALUE;
		for (int r = 0; r < xs.length; r++) {
			if (xs[r].length != zs[r].length || xs[r].length < 3) {
				throw new IllegalArgumentException("Ring " + r + " has fewer than 3 points");
			}
			for (int i = 0; i < xs[r].length; i++) {
				mnx = Math.min(mnx, xs[r][i]);
				mxx = Math.max(mxx, xs[r][i]);
				mnz = Math.min(mnz, zs[r][i]);
				mxz = Math.max(mxz, zs[r][i]);
			}
		}
		minX = mnx;
		minZ = mnz;
		maxX = mxx;
		maxZ = mxz;
	}

	public int ringCount() {
		return xs.length;
	}

	public int[] ringX(int ring) {
		return xs[ring];
	}

	public int[] ringZ(int ring) {
		return zs[ring];
	}

	public int vertexCount() {
		int n = 0;
		for (int[] r : xs) {
			n += r.length;
		}
		return n;
	}

	/** Even-odd containment test for a point in decimetres. */
	public boolean contains(double px, double pz) {
		if (px < minX || px > maxX || pz < minZ || pz > maxZ) {
			return false;
		}
		boolean inside = false;
		for (int r = 0; r < xs.length; r++) {
			int[] rx = xs[r];
			int[] rz = zs[r];
			int n = rx.length;
			for (int i = 0, j = n - 1; i < n; j = i++) {
				double zi = rz[i];
				double zj = rz[j];
				if ((zi > pz) != (zj > pz)) {
					double xCross = rx[i] + (pz - zi) * (rx[j] - rx[i]) / (zj - zi);
					if (px < xCross) {
						inside = !inside;
					}
				}
			}
		}
		return inside;
	}

	/** Contains test for the centre of block column (x, z). */
	public boolean containsBlock(int x, int z) {
		return contains(x * 10.0 + 5.0, z * 10.0 + 5.0);
	}

	/**
	 * Computes the sorted x crossings (decimetres) of all ring edges with the horizontal line {@code pz}.
	 * Consecutive pairs delimit the inside spans (even-odd).
	 *
	 * @return number of crossings written into {@code out} (array grown if needed via the holder)
	 */
	public int crossings(double pz, double[][] holder) {
		double[] out = holder[0];
		int count = 0;
		for (int r = 0; r < xs.length; r++) {
			int[] rx = xs[r];
			int[] rz = zs[r];
			int n = rx.length;
			for (int i = 0, j = n - 1; i < n; j = i++) {
				double zi = rz[i];
				double zj = rz[j];
				if ((zi > pz) != (zj > pz)) {
					if (count == out.length) {
						out = Arrays.copyOf(out, out.length * 2);
						holder[0] = out;
					}
					out[count++] = rx[i] + (pz - zi) * (rx[j] - rx[i]) / (zj - zi);
				}
			}
		}
		Arrays.sort(out, 0, count);
		return count;
	}

	/** Signed area of all rings in square metres (holes subtract when wound opposite). */
	public double areaSquareMetres() {
		double total = 0;
		for (int r = 0; r < xs.length; r++) {
			total += Math.abs(ringSignedArea(r));
		}
		// Approximation: first ring is the main outer ring, remaining rings treated by even-odd with the outer.
		if (xs.length == 1) {
			return total / 100.0;
		}
		double outer = Math.abs(ringSignedArea(0));
		double rest = 0;
		for (int r = 1; r < xs.length; r++) {
			double a = Math.abs(ringSignedArea(r));
			rest += containsRing(r) ? -a : a;
		}
		return Math.max(0, outer + rest) / 100.0;
	}

	private boolean containsRing(int ring) {
		// a ring is a hole if its first vertex lies inside ring 0
		int[] rx = xs[0];
		int[] rz = zs[0];
		double px = xs[ring][0];
		double pz = zs[ring][0];
		boolean inside = false;
		for (int i = 0, j = rx.length - 1; i < rx.length; j = i++) {
			if ((rz[i] > pz) != (rz[j] > pz)) {
				double xCross = rx[i] + (pz - rz[i]) * (double) (rx[j] - rx[i]) / (rz[j] - rz[i]);
				if (px < xCross) {
					inside = !inside;
				}
			}
		}
		return inside;
	}

	public double ringSignedArea(int ring) {
		int[] rx = xs[ring];
		int[] rz = zs[ring];
		double a = 0;
		for (int i = 0, j = rx.length - 1; i < rx.length; j = i++) {
			a += (double) rx[j] * rz[i] - (double) rx[i] * rz[j];
		}
		return a / 2.0;
	}

	/** Area-weighted centroid of the outer ring in decimetres. */
	public double[] centroid() {
		int[] rx = xs[0];
		int[] rz = zs[0];
		double a = 0, cx = 0, cz = 0;
		for (int i = 0, j = rx.length - 1; i < rx.length; j = i++) {
			double cross = (double) rx[j] * rz[i] - (double) rx[i] * rz[j];
			a += cross;
			cx += (rx[j] + rx[i]) * cross;
			cz += (rz[j] + rz[i]) * cross;
		}
		if (Math.abs(a) < 1e-9) {
			return new double[]{(minX + maxX) / 2.0, (minZ + maxZ) / 2.0};
		}
		return new double[]{cx / (3.0 * a), cz / (3.0 * a)};
	}

	/** Distance in decimetres from a point to the nearest edge of any ring. */
	public double distanceToEdge(double px, double pz) {
		double best = Double.MAX_VALUE;
		for (int r = 0; r < xs.length; r++) {
			int[] rx = xs[r];
			int[] rz = zs[r];
			for (int i = 0, j = rx.length - 1; i < rx.length; j = i++) {
				best = Math.min(best, segmentDistance(px, pz, rx[j], rz[j], rx[i], rz[i]));
			}
		}
		return best;
	}

	public static double segmentDistance(double px, double pz, double ax, double az, double bx, double bz) {
		double dx = bx - ax;
		double dz = bz - az;
		double len2 = dx * dx + dz * dz;
		double t = len2 == 0 ? 0 : ((px - ax) * dx + (pz - az) * dz) / len2;
		t = Math.max(0, Math.min(1, t));
		double qx = ax + t * dx - px;
		double qz = az + t * dz - pz;
		return Math.sqrt(qx * qx + qz * qz);
	}
}
