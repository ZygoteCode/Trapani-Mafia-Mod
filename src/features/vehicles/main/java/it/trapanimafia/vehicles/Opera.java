package it.trapanimafia.vehicles;

/**
 * What a truck of the fire brigade does with what it carries (phase 26 [VF-3, VF-5]): it goes down on its legs, the ladder or the boom goes up, turns and slides out; on the truck of the rescues the shutters roll up and the mast rises. One
 * number of the world's clock says since when, so that who sees it works out by itself where everything is. Pure.
 *
 * @param giro    how far it turns from the front of the truck, in degrees, more than nothing to the right
 * @param alza    how high it points, in degrees
 * @param allunga how far out it is, 0 to 1
 * @param da      since when it goes out, or back when {@code chiude}
 */
public record Opera(float giro, float alza, float allunga, long da, boolean chiude) {
	/** Everything in its place. */
	public static final Opera FERMA = new Opera(0, 0, 0, 0, true);
	/** The ticks the legs, going up, turning and sliding out take; when each begins; how long all of it is. */
	private static final int GAMBE = 40, SU = 60, GIRA = 70, FUORI = 80, DA_SU = 34, DA_GIRA = 74, DA_FUORI = 120;
	public static final int TUTTO = DA_FUORI + FUORI;

	/** Where everything is at a moment. */
	public record Posa(float gambe, float giro, float alza, float allunga) {
		public static final Posa FERMA = new Posa(0, 0, 0, 0);

		public boolean ferma() {
			return gambe <= 0;
		}
	}

	/**
	 * The foot of a ladder and how long it is, in blocks.
	 *
	 * @param dietro how far behind the middle of the truck it turns; {@code alto} how high its hinge is; {@code spalla} how far behind the axis of the turntable
	 * @param corto  how long it is closed; {@code corsa} how much longer all out
	 */
	public record Braccio(double dietro, double alto, double spalla, double corto, double corsa) {
	}

	static final Braccio SCALA = new Braccio(45 / 16.0, 46.6 / 16, 7 / 16.0, 99 / 16.0, 172 / 16.0), GRU = new Braccio(26 / 16.0, 48.6 / 16, 14.6 / 16, 103.5 / 16, 148 / 16.0);

	/** That of a kind of truck, or null. */
	public static Braccio braccio(VehicleType kind) {
		return kind == VehicleType.AUTOSCALA ? SCALA : kind == VehicleType.AUTOGRU ? GRU : null;
	}

	private static double piano(double t) {
		double k = Math.clamp(t, 0.0, 1.0);
		return k * k * (3 - 2 * k);
	}

	public Posa posa(double now) {
		double gone = now - da, t = chiude ? TUTTO - gone : gone;
		if (t <= 0) {
			return Posa.FERMA;
		}
		return new Posa((float) piano(t / GAMBE), (float) (giro * piano((t - DA_GIRA) / GIRA)), (float) (alza * piano((t - DA_SU) / SU)), (float) (allunga * piano((t - DA_FUORI) / FUORI)));
	}

	/** Whether it stands still: all out, or all back. */
	public boolean ferma(double now) {
		return now - da >= TUTTO;
	}

	/** Everything back in its place, from now. */
	public Opera chiudi(long now) {
		return chiude ? this : new Opera(giro, alza, allunga, Math.max(now, da + TUTTO), true);
	}

	/** The monitor on the roof of the truck of the airport, turned and raised at once. */
	public static Opera cannone(float giro, float alza, long now) {
		return new Opera(giro, alza, 0, now - TUTTO, false);
	}

	/** The doors behind an ambulance (phase 27): they open, or shut, in two seconds. */
	public static Opera porte(boolean open, long now) {
		return new Opera(0, 0, 0, open ? now : now - TUTTO + GAMBE, !open);
	}

	/** The shutters and the mast. */
	public static Opera aperta(long now) {
		return new Opera(0, 0, 1, now, false);
	}

	/**
	 * The ladder of a truck towards a point: never past it, nor under the roof of the cab. What is nearer than the ladder is long is reached from above.
	 *
	 * @param x, y, z, yaw the truck; tx, ty, tz the point the basket goes to
	 */
	public static Opera verso(VehicleType kind, double x, double y, double z, float yaw, double tx, double ty, double tz, long now) {
		Braccio b = braccio(kind);
		double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
		double dx = tx - (x - fx * b.dietro), dz = tz - (z - fz * b.dietro), far = Math.max(0.5, Math.hypot(dx, dz)), high = ty - (y + b.alto);
		double turn = Math.toDegrees(Math.atan2(-dx, dz)) - yaw, along = far + b.spalla, need = Math.hypot(along, high);
		double pitch = need >= b.corto ? Math.atan2(high, along) : Math.max(Math.atan2(high, along), Math.acos(Math.min(1, along / b.corto)));
		turn = ((turn + 180) % 360 + 360) % 360 - 180;
		// over the cab it must not come down on it
		double low = Math.abs(turn) < 40 ? 6 : 0;
		return new Opera((float) turn, (float) Math.clamp(Math.toDegrees(pitch), low, 76), (float) Math.clamp((need - b.corto) / b.corsa, 0.0, 1.0), now, false);
	}

	/** Where the end of the ladder is, from the middle of the truck and its road, once it is all out: ahead, to the right, up. */
	double[] punta(VehicleType kind) {
		Braccio b = braccio(kind);
		double t = Math.toRadians(giro), p = Math.toRadians(alza), long_ = b.corto + b.corsa * allunga, flat = long_ * Math.cos(p) - b.spalla;
		return new double[] {flat * Math.cos(t) - b.dietro, flat * Math.sin(t), b.alto + long_ * Math.sin(p)};
	}
}
