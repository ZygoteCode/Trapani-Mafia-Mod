package it.trapanimafia.sanita;

/**
 * The helicopter in the hands of a player (phase 27 [OS-42]): a toy that holds itself in the air, goes where one leans it and stops when one lets go. It is nothing like the real thing, on purpose. Pure, the same on both sides.
 *
 * @param vx, vy, vz blocks a tick; {@code giro} degrees a tick
 */
public record Pilotaggio(double x, double y, double z, double vx, double vy, double vz, float yaw, float giro) {
	/** What one asks for, each from -1 to 1: ahead, to the right, up. */
	public record Comandi(double avanti, double destra, double su) {
		public static final Comandi NIENTE = new Comandi(0, 0, 0);
	}

	/** The fastest it goes ahead, climbs, comes down, turns; how high above the ground it stops climbing. */
	public static final double AVANTI = 0.62, SALE = 0.26, SCENDE = 0.24, GIRA = 3.2, TETTO = 90;
	/** How near the middle of the pad one must be to have come down on it, and how gently. */
	public static final double SULLA_H = 4.5, DOLCE = 0.13;

	public static Pilotaggio fermo(double x, double y, double z, float yaw) {
		return new Pilotaggio(x, y, z, 0, 0, 0, yaw, 0);
	}

	/**
	 * One tick.
	 *
	 * @param ground how high the ground is below
	 * @param wx, wz where the wind pushes, in blocks a tick: most of it is held
	 */
	public Pilotaggio passo(Comandi c, double ground, double wx, double wz) {
		double high = y - ground;
		boolean down = high < 0.02;
		float turn = (float) (giro + (Math.clamp(c.destra, -1, 1) * GIRA - giro) * 0.16);
		float to = down ? yaw : yaw + turn;
		double a = Math.toRadians(to), fx = -Math.sin(a), fz = Math.cos(a);
		// near the ground one goes slower, whatever one asks
		double most = AVANTI * Math.clamp(0.25 + high / 14, 0.25, 1), want = Math.clamp(c.avanti, -0.5, 1) * most;
		// with the hands off it holds its place, or nearly; low down the houses keep the wind away
		double blown = (Math.abs(c.avanti) < 0.05 ? 0.04 : 0.16) * Math.clamp(high / 12, 0.2, 1);
		double nx = vx + (fx * want + wx * blown - vx) * 0.07, nz = vz + (fz * want + wz * blown - vz) * 0.07;
		double lift = c.su > 0 ? c.su * SALE * Math.clamp((TETTO - high) / 12, 0, 1) : c.su * SCENDE * Math.clamp(0.3 + high / 9, 0.3, 1);
		double ny = vy + (lift - vy) * 0.12;
		if (down && lift <= 0) {
			nx = nz = 0;
			ny = 0;
		}
		double h = y + ny;
		if (h < ground) {
			h = ground;
			ny = 0;
		}
		return new Pilotaggio(x + nx, h, z + nz, nx, ny, nz, to, down ? 0 : turn);
	}

	public double passo() {
		return Math.hypot(vx, vz);
	}

	/** How it leans, ahead and aside, in degrees: for the eye alone. */
	public float inclina() {
		double a = Math.toRadians(yaw);
		return (float) (-(-Math.sin(a) * vx + Math.cos(a) * vz) * 16);
	}

	public float sbanda() {
		return giro * 2.2f;
	}

	/** The marks of a landing, from 0 to 100: how far from the middle, how hard it touched, how many seconds more than needed. */
	public static int voto(double far, double hard, int late) {
		double middle = Math.clamp(1 - (far - 0.6) / SULLA_H, 0, 1), soft = Math.clamp(1 - (hard - 0.05) / DOLCE, 0, 1), soon = Math.clamp(1 - late / 60.0, 0, 1);
		return (int) Math.round(100 * (0.5 * middle + 0.35 * soft + 0.15 * soon));
	}
}
