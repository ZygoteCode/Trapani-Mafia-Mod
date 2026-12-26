package it.trapanimafia.vehicles;

/**
 * What turns on the tracked one (phase 28 [FA-44]): it follows the eyes of who aims it, not faster than its gear lets it, and its tube goes down and up only so far. Pure.
 *
 * @param giro how far it is turned from the front of the vehicle, in degrees, more than nothing to the right
 * @param alza how high the tube points, in degrees
 */
public record Torretta(float giro, float alza) {
	public static final Torretta AVANTI = new Torretta(0, 0);
	/** How many degrees a tick it turns and rises; how far the tube goes down and up. */
	public static final float GIRA = 3.2f, SALE = 1.4f, GIU = -6, SU = 16;
	/** Where its axis is, ahead of the middle of the vehicle and over the ground; how far before it the mouth of the tube is; how high the tube is over the axis' foot: blocks. */
	public static final double ASSE = -0.25, ALTA = 2.02, BOCCA = 2.05;

	private static float verso(float from, float to, float most) {
		return from + Math.clamp(to - from, -most, most);
	}

	private static float gradi(float a) {
		float b = a % 360;
		return b >= 180 ? b - 360 : b < -180 ? b + 360 : b;
	}

	/** After a tick, towards where somebody looks: yaw and pitch of their eyes (down more than nothing), yaw of the vehicle. */
	public Torretta segue(float eyesYaw, float eyesPitch, float vehicleYaw) {
		float want = gradi(eyesYaw - vehicleYaw), step = Math.clamp(gradi(want - giro), -GIRA, GIRA);
		return new Torretta(gradi(giro + step), verso(alza, Math.clamp(-eyesPitch, GIU, SU), SALE));
	}

	/** After a tick with nobody who aims: little by little ahead again. */
	public Torretta torna() {
		return new Torretta(gradi(giro + Math.clamp(-giro, -GIRA, GIRA)), verso(alza, 0, SALE));
	}

	public boolean avanti() {
		return Math.abs(giro) < 0.05f && Math.abs(alza) < 0.05f;
	}

	/** The mouth of the tube and the way it points, for a vehicle at a place: {x, y, z, dx, dy, dz}. */
	public double[] bocca(double x, double y, double z, float yaw) {
		double b = Math.toRadians(yaw), a = Math.toRadians(yaw + giro), p = Math.toRadians(alza), fx = -Math.sin(b), fz = Math.cos(b);
		double dx = -Math.sin(a) * Math.cos(p), dy = Math.sin(p), dz = Math.cos(a) * Math.cos(p);
		return new double[] {x + fx * ASSE + dx * BOCCA, y + ALTA + dy * BOCCA, z + fz * ASSE + dz * BOCCA, dx, dy, dz};
	}
}
