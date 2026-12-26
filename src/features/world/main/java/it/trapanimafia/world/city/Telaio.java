package it.trapanimafia.world.city;

/**
 * The frame an invented place is planned in: from the middle of its gate, {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate. Pure.
 *
 * @param verso the way in: 0 north, 1 east, 2 south, 3 west
 */
public record Telaio(int gateX, int gateZ, int verso) {
	/** The four ways: north, east, south, west, as those of the pieces. */
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final String[] LATI = {"north", "east", "south", "west"};

	public int x(int u, int v) {
		return gateX + DX[verso] * v + DX[verso + 1 & 3] * u;
	}

	public int z(int u, int v) {
		return gateZ + DZ[verso] * v + DZ[verso + 1 & 3] * u;
	}

	/** The middle of a place that is not a column: {@code u} and {@code v} counted from the middle of the column of the gate. */
	public double px(double u, double v) {
		return gateX + 0.5 + DX[verso] * v + DX[verso + 1 & 3] * u;
	}

	public double pz(double u, double v) {
		return gateZ + 0.5 + DZ[verso] * v + DZ[verso + 1 & 3] * u;
	}

	public int u(int x, int z) {
		return (x - gateX) * DX[verso + 1 & 3] + (z - gateZ) * DZ[verso + 1 & 3];
	}

	public int v(int x, int z) {
		return (x - gateX) * DX[verso] + (z - gateZ) * DZ[verso];
	}

	/** The same of a point, from the middle of the column of the gate. */
	public double pu(double x, double z) {
		return (x - gateX - 0.5) * DX[verso + 1 & 3] + (z - gateZ - 0.5) * DZ[verso + 1 & 3];
	}

	public double pv(double x, double z) {
		return (x - gateX - 0.5) * DX[verso] + (z - gateZ - 0.5) * DZ[verso];
	}

	/** The side of the grid that is ahead of who goes in (0), on their right (1), behind them (2), on their left (3). */
	public String lato(int turn) {
		return LATI[verso + turn & 3];
	}

	/** The same as the citizens count them. */
	public int way(int turn) {
		return verso + turn & 3;
	}

	/** Which way somebody looks who looks that way, in degrees. */
	public float yaw(int turn) {
		return ((verso + turn & 3) * 90 + 180) % 360;
	}
}
