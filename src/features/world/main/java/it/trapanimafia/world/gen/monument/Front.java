package it.trapanimafia.world.gen.monument;

/**
 * The front of a monument row by row of the grid: an outline hardly ever runs along the blocks, and a front measured in
 * metres loses a window here and doubles a pillar there. Here each row of blocks across the front has one column of the
 * wall, its face, and the places are counted in blocks from the middle row, so that the two halves of a front are always
 * the same. Where the wall slants, the face steps by a block now and then: {@link #flatten} keeps a portal, an arch or a
 * dial on one plane and leaves the steps to the piers between them.
 */
public final class Front {
	/** What {@link #t} returns beside the front. */
	public static final int FAR = Integer.MIN_VALUE;

	/** The facings into the building, towards the street, and to the left and right of whoever looks at the front. */
	public final String in, out, left, right;
	private final int dx, dz, along, first;
	private final int[] face;

	Front(Monument m, Frame f) {
		this(m, f, 0, 0);
	}

	/**
	 * @param moreLeft  rows to add at the left end, as seen from the street (fewer than none to leave some out), so that
	 *                  a front whose ornaments have a middle of their own comes out with an odd number of rows
	 * @param moreRight the same at the right end
	 */
	Front(Monument m, Frame f, int moreLeft, int moreRight) {
		in = f.inward();
		out = f.outward();
		left = f.left();
		right = f.right();
		int[] d = Frame.step(in), r = Frame.step(right);
		dx = d[0];
		dz = d[1];
		along = dx != 0 ? r[1] : r[0];
		double from = dx != 0 ? f.z() : f.x(), step = dx != 0 ? f.uz() : f.ux();
		int lo = (int) Math.floor(Math.min(from, from + step * f.width())) - 1, hi = (int) Math.ceil(Math.max(from, from + step * f.width())) + 1;
		int[] found = new int[hi - lo + 1];
		int start = FAR, end = FAR; // rows can be negative
		for (int row = lo; row <= hi; row++) {
			found[row - lo] = FAR;
			double u = (row + 0.5 - from) / step;
			if (u < -0.3 || u > f.width() + 0.3) {
				continue;
			}
			double[] on = f.at(u, 0);
			int bx = dx != 0 ? (int) Math.floor(on[0]) : row, bz = dx != 0 ? row : (int) Math.floor(on[1]);
			for (int k = -2; k <= 2; k++) {
				if (m.inside(bx + k * dx, bz + k * dz)) {
					found[row - lo] = (bx + k * dx) * dx + (bz + k * dz) * dz;
					start = start == FAR ? row : start;
					end = row;
					break;
				}
			}
		}
		if (start == FAR) {
			throw new IllegalStateException("no front on the outline of " + m.name());
		}
		for (int row = start + 1; row <= end; row++) {
			found[row - lo] = found[row - lo] == FAR ? found[row - lo - 1] : found[row - lo];
		}
		first = start - (along > 0 ? moreLeft : moreRight);
		face = new int[end + (along > 0 ? moreRight : moreLeft) - first + 1];
		for (int k = 0; k < face.length; k++) {
			face[k] = found[Math.max(start, Math.min(end, first + k)) - lo];
		}
	}

	/** How many rows of blocks the front is wide. */
	public int rows() {
		return face.length;
	}

	private int row(int x, int z) {
		return dx != 0 ? z : x;
	}

	/** Steps into the building from the face of the row of column (x, z): 0 the face, -1 the block before it; FAR beside the front. */
	public int t(int x, int z) {
		int k = row(x, z) - first;
		return k < 0 || k >= face.length ? FAR : x * dx + z * dz - face[k];
	}

	/** Blocks from the middle of the front to the row of column (x, z), positive to the right of whoever looks at it. */
	public double s(int x, int z) {
		return along * (row(x, z) - first - (face.length - 1) / 2.0);
	}

	/** The place of a row nearest to {@code s}: whole blocks from the middle when the rows are odd, halves when even. */
	public double snap(double s) {
		double half = (face.length - 1) / 2.0;
		return Math.max(-half, Math.min(half, face.length % 2 == 1 ? Math.rint(s) : Math.floor(s) + 0.5));
	}

	private int index(double s) {
		return Math.max(0, Math.min(face.length - 1, (int) Math.round((face.length - 1) / 2.0 + along * snap(s))));
	}

	/** The column {@code s} blocks from the middle and {@code t} steps into the building. */
	public int[] column(double s, int t) {
		int k = index(s), at = face[k] + t;
		return dx != 0 ? new int[] {at * dx, first + k} : new int[] {first + k, at * dz};
	}

	/** Puts the rows within {@code half} blocks of {@code s} on the plane of its middle one. */
	public Front flatten(double s, double half) {
		int plane = face[index(s)];
		for (int k = 0; k < face.length; k++) {
			if (Math.abs(along * (k - (face.length - 1) / 2.0) - snap(s)) <= half + 1e-9) {
				face[k] = plane;
			}
		}
		return this;
	}

	/** The same on both sides of the middle. */
	public Front flattenBoth(double s, double half) {
		return flatten(s, half).flatten(-s, half);
	}

	/** Puts the rows from {@code s0} to {@code s1} on the plane of the first one, and the same on the other side of the middle. */
	public Front flattenPairs(double s0, double s1) {
		for (int side = -1; side <= 1; side += 2) {
			int plane = face[index(side * s0)];
			for (double s = s0; s <= s1 + 1e-9; s++) {
				face[index(side * s)] = plane;
			}
		}
		return this;
	}

	/** The plane of the row at {@code s}, to compare with {@link #depth}. */
	public int plane(double s) {
		return face[index(s)];
	}

	/** The position of a column across the front, in the same measure as {@link #plane}. */
	public int depth(int x, int z) {
		return x * dx + z * dz;
	}

	/** Whether the rows follow the z axis (the front looks east or west). */
	public boolean alongZ() {
		return dx != 0;
	}
}
