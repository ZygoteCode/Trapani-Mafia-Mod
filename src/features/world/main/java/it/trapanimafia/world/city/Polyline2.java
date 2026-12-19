package it.trapanimafia.world.city;

/**
 * Open polyline in decimetre units of the block grid (10 units = 1 block).
 */
public final class Polyline2 {
	private final int[] xs;
	private final int[] zs;
	public final int minX;
	public final int minZ;
	public final int maxX;
	public final int maxZ;

	public Polyline2(int[] xs, int[] zs) {
		if (xs.length != zs.length || xs.length < 2) {
			throw new IllegalArgumentException("A polyline needs at least two points");
		}
		this.xs = xs;
		this.zs = zs;
		int mnx = Integer.MAX_VALUE, mnz = Integer.MAX_VALUE, mxx = Integer.MIN_VALUE, mxz = Integer.MIN_VALUE;
		for (int i = 0; i < xs.length; i++) {
			mnx = Math.min(mnx, xs[i]);
			mxx = Math.max(mxx, xs[i]);
			mnz = Math.min(mnz, zs[i]);
			mxz = Math.max(mxz, zs[i]);
		}
		minX = mnx;
		minZ = mnz;
		maxX = mxx;
		maxZ = mxz;
	}

	public int size() {
		return xs.length;
	}

	public int x(int i) {
		return xs[i];
	}

	public int z(int i) {
		return zs[i];
	}

	public int[] xs() {
		return xs;
	}

	public int[] zs() {
		return zs;
	}

	/** Length in metres. */
	public double lengthMetres() {
		double len = 0;
		for (int i = 1; i < xs.length; i++) {
			len += Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
		}
		return len / 10.0;
	}

	/** Distance in decimetres from a point to the polyline. */
	public double distance(double px, double pz) {
		double best = Double.MAX_VALUE;
		for (int i = 1; i < xs.length; i++) {
			best = Math.min(best, Polygon2.segmentDistance(px, pz, xs[i - 1], zs[i - 1], xs[i], zs[i]));
		}
		return best;
	}
}
