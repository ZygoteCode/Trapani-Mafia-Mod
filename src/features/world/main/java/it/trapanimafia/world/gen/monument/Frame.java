package it.trapanimafia.world.gen.monument;

/**
 * A rectangle turned on the block grid, to build a monument in its own metres: {@code u} along the front, from its left
 * corner as one sees it from the street to the right one, {@code v} from the front into the building (negative in the
 * street, where the ornaments stand out). One block is one metre.
 */
public record Frame(double x, double z, double ux, double uz, double width, double depth) {
	/** The frame of a front between two corners, left and right as seen from the street. */
	public static Frame of(double leftX, double leftZ, double rightX, double rightZ, double depth) {
		double w = Math.hypot(rightX - leftX, rightZ - leftZ);
		return new Frame(leftX, leftZ, (rightX - leftX) / w, (rightZ - leftZ) / w, w, depth);
	}

	/** Metres along the front of the middle of column (bx, bz). */
	public double u(int bx, int bz) {
		return (bx + 0.5 - x) * ux + (bz + 0.5 - z) * uz;
	}

	/** Metres into the building of the middle of column (bx, bz). */
	public double v(int bx, int bz) {
		return (bx + 0.5 - x) * uz - (bz + 0.5 - z) * ux;
	}

	/** The point at (u, v), in blocks. */
	public double[] at(double u, double v) {
		return new double[] {x + u * ux + v * uz, z + u * uz - v * ux};
	}

	/** The column the point at (u, v) falls in. */
	public int[] column(double u, double v) {
		double[] p = at(u, v);
		return new int[] {(int) Math.floor(p[0]), (int) Math.floor(p[1])};
	}

	/** The side of the grid nearest to "into the building", as a name of a facing. */
	public String inward() {
		return facing(uz, -ux);
	}

	/** The side of the grid nearest to "towards the street". */
	public String outward() {
		return facing(-uz, ux);
	}

	/** The side of the grid nearest to "to the right" as seen from the street. */
	public String right() {
		return facing(ux, uz);
	}

	public String left() {
		return facing(-ux, -uz);
	}

	/** The name of the facing nearest to a direction. */
	public static String facing(double dx, double dz) {
		return Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
	}

	/** {dx, dz} of a facing. */
	public static int[] step(String facing) {
		return switch (facing) {
			case "north" -> new int[] {0, -1};
			case "south" -> new int[] {0, 1};
			case "west" -> new int[] {-1, 0};
			default -> new int[] {1, 0};
		};
	}

	/**
	 * Whether column (bx, bz) is the one that carries a thin vertical element at {@code at} metres along the front: the
	 * nearest to it among the columns whose {@code v} is within the layer [from, to). A front that slants on the grid
	 * skips a metre here and there; this never loses a pillar or a window.
	 */
	public boolean carries(int bx, int bz, double at, double from, double to) {
		double v = v(bx, bz), d = Math.abs(u(bx, bz) - at);
		if (v < from || v >= to || d > 1.3) {
			return false;
		}
		for (int dz = -2; dz <= 2; dz++) {
			for (int dx = -2; dx <= 2; dx++) {
				double ov = v(bx + dx, bz + dz), od = Math.abs(u(bx + dx, bz + dz) - at);
				if ((dx != 0 || dz != 0) && ov >= from && ov < to && (od < d - 1e-9 || Math.abs(od - d) <= 1e-9 && (dz < 0 || dz == 0 && dx < 0))) {
					return false;
				}
			}
		}
		return true;
	}
}
