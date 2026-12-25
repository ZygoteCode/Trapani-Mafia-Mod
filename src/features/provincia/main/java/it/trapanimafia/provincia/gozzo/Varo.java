package it.trapanimafia.provincia.gozzo;

/**
 * How a boat goes down to the water (phase 25 [IT-46]): along the quay on its rollers, slowly and then not so slowly, over the edge, with a splash, and on for a few blocks until it lies still. Where it is
 * at every tick. Pure.
 *
 * @param x where it stands on the stocks, and which way it goes
 * @param edge how many blocks to the first water, along that way; the level of the water
 */
public record Varo(double x, double y, double z, int dx, int dz, double edge, double water) {
	/** Ticks: on the rollers, over the edge, on the water. */
	static final int SCIVOLA = 70, CADE = 12, CORRE = 50, TUTTO = SCIVOLA + CADE + CORRE;
	/** How far beyond the edge it is when it touches the water, and how far it goes after. */
	private static final double OLTRE = 2.2, POI = 3.4;

	/** Where it is after so many ticks: x, y, z. */
	public double[] a(int tick) {
		double along, high;
		if (tick < SCIVOLA) {
			double t = tick / (double) SCIVOLA;
			along = edge * t * t;
			high = y;
		} else if (tick < SCIVOLA + CADE) {
			double t = (tick - SCIVOLA) / (double) CADE;
			along = edge + OLTRE * t;
			high = y + (water - y) * t * t;
		} else {
			double t = Math.min(1, (tick - SCIVOLA - CADE) / (double) CORRE);
			along = edge + OLTRE + POI * (1 - (1 - t) * (1 - t));
			high = water + 0.12 * Math.sin(t * 9) * (1 - t);
		}
		return new double[] {x + dx * along, high, z + dz * along};
	}

	/** Whether it touches the water at this very tick. */
	public static boolean tuffo(int tick) {
		return tick == SCIVOLA + CADE;
	}

	/** The way the game turns a boat whose bow goes there. */
	public float yaw() {
		return dz > 0 ? 0 : dz < 0 ? 180 : dx > 0 ? -90 : 90;
	}
}
