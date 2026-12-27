package it.trapanimafia.quotidiano.sport;

/**
 * A pitch as who plays on it sees it (phase 32 [NC3-101]): its middle on the map, the way of its long side, half its length and half its width, the ground. Everything a sport reckons is in its own measures, {@code u} along and {@code v}
 * across; the real ones lie any way they like, and here they do too. Pure.
 *
 * @param ax   the long way, with {@code az}: one long
 * @param y    the height of the feet
 */
public record Campo(String id, double x, double z, double ax, double az, double mezzo, double largo, double y) {
	public Campo {
		double n = Math.hypot(ax, az);
		ax /= n;
		az /= n;
	}

	/** Where a point of the pitch is on the map: {x, z}. */
	public double[] mondo(double u, double v) {
		return new double[] {x + u * ax - v * az, z + u * az + v * ax};
	}

	/** Where a point of the map is on the pitch: {u, v}. */
	public double[] campo(double wx, double wz) {
		double dx = wx - x, dz = wz - z;
		return new double[] {dx * ax + dz * az, dz * ax - dx * az};
	}

	/** The way, in the degrees of the game, that somebody looks who faces along (du, dv). */
	public float verso(double du, double dv) {
		double dx = du * ax - dv * az, dz = du * az + dv * ax;
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	/** A flight reckoned on the pitch, from its ground, as it is on the map. */
	public Volo mondo(Volo f) {
		double[] at = mondo(f.x(), f.z());
		return new Volo(at[0], f.y() + y, at[1], f.vx() * ax - f.vz() * az, f.vy(), f.vx() * az + f.vz() * ax, f.g(), f.da());
	}

	/** Whether a point is on it, with so much round it. */
	public boolean dentro(double u, double v, double more) {
		return Math.abs(u) <= mezzo + more && Math.abs(v) <= largo + more;
	}

	/** The other way round: what was at the far end is near. */
	public Campo girato() {
		return new Campo(id, x, z, -ax, -az, mezzo, largo, y);
	}
}
