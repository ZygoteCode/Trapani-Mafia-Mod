package it.trapanimafia.sanita;

/**
 * A stretch of the way of the helicopter, or of the sea ambulance (phase 27 [OS-25, OS-26]): from a place to another, off the ground and on to it, or from a point in the sky to a point in the sky. Where
 * it is at a tick is the same for the server and for every screen: a function of the clock. Pure.
 *
 * @param barca   whether it is the boat: it never leaves the water
 * @param quota   how high it goes over the two ends
 * @param parte   the tick of the game it begins at
 * @param yawA    which way it looks before it leaves, {@code yawB} once it has come down
 * @param daTerra whether it begins standing, with the blades still; {@code aTerra} whether it ends so
 */
public record Rotta(boolean barca, double ax, double ay, double az, double bx, double by, double bz, double quota, long parte, float yawA, float yawB, boolean daTerra, boolean aTerra) {
	/** Where it is: the point, the way it looks, how it leans, how fast the blades turn, 0 to 1; whether it touches the ground. */
	public record Punto(double x, double y, double z, float yaw, float pitch, float bank, float giri, boolean aTerra) {
	}

	/** In ticks: the blades from still to full speed, and back; how long it takes to gather way, and to lose it; how long to climb, and to come down. */
	static final int SCALDA = 90, SPEGNE = 80, PRENDE = 90, FRENA = 130, SALE = 110, SCENDE = 150;
	/** Blocks a tick. */
	static final double VOLO = 1.7, MARE = 0.9;

	double velocita() {
		return barca ? MARE : VOLO;
	}

	double lontano() {
		return Math.hypot(bx - ax, bz - az);
	}

	private int prende() {
		return daTerra ? PRENDE : 0;
	}

	private int frena() {
		return aTerra ? FRENA : 0;
	}

	/** How long it is under way. */
	int viaggio() {
		return (int) Math.ceil(lontano() / velocita() + (prende() + frena()) / 2.0);
	}

	private int prima() {
		return daTerra ? barca ? 20 : SCALDA : 0;
	}

	private int dopo() {
		return aTerra ? barca ? 20 : SPEGNE : 0;
	}

	/** From the first moment to the last, in ticks. */
	public int lungo() {
		return prima() + viaggio() + dopo();
	}

	/** When it is down again, or where it was going. */
	int arriva() {
		return prima() + viaggio();
	}

	/** How far it has gone after so many ticks under way, in blocks. */
	private double strada(double t) {
		int all = viaggio(), up = prende(), down = frena();
		double v = velocita();
		if (t <= 0) {
			return 0;
		}
		if (t >= all) {
			return lontano();
		}
		if (t < up) {
			return v * t * t / (2 * up);
		}
		if (t > all - down) {
			return lontano() - v * (all - t) * (all - t) / (2 * down);
		}
		return Math.min(lontano(), v * (t - up / 2.0));
	}

	static double liscio(double v) {
		double t = Math.clamp(v, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static double giro(double degrees) {
		double d = degrees % 360;
		return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
	}

	/** Where it is after so many ticks. */
	public Punto at(double gone) {
		double t = gone - prima(), all = viaggio(), far = Math.max(1e-6, lontano()), s = strada(t) / far;
		double rise = daTerra ? liscio(t / Math.min(SALE, all * 0.5)) : 1, fall = aTerra ? liscio((all - t) / Math.min(SCENDE, all * 0.55)) : 1;
		double high = barca ? 0 : quota * Math.min(rise, fall);
		double way = Math.toDegrees(Math.atan2(-(bx - ax), bz - az)), yaw = way, bank = 0;
		if (daTerra) {
			double k = liscio(t / 70), turn = giro(way - yawA);
			yaw = yawA + turn * k;
			bank = k > 0 && k < 1 ? Math.clamp(turn, -40, 40) * 0.25 * Math.sin(Math.PI * k) : 0;
		}
		if (aTerra) {
			double k = liscio((t - all + 90) / 80), turn = giro(yawB - way);
			if (k > 0) {
				yaw = way + turn * k;
				bank = k < 1 ? Math.clamp(turn, -40, 40) * 0.25 * Math.sin(Math.PI * k) : 0;
			}
		}
		double lean = barca ? 0 : (daTerra ? 10 * Math.sin(Math.PI * Math.clamp(t / (PRENDE * 1.4), 0, 1)) : 0) - (aTerra ? 9 * Math.sin(Math.PI * Math.clamp((all - t) / FRENA, 0, 1)) : 0) + 4 * Math.min(rise, fall);
		double blades = barca ? 0 : t < 0 ? daTerra ? liscio(gone / SCALDA) : 1 : t > all ? 1 - liscio((t - all) / SPEGNE) : 1;
		double x = ax + (bx - ax) * s, z = az + (bz - az) * s, y = ay + (by - ay) * s + high;
		return new Punto(x, y, z, (float) yaw, (float) (t <= 0 || t >= all ? 0 : lean), (float) bank, (float) blades, high < 0.05 && (t <= 0 || t >= all));
	}

	/** As one word, for whoever draws it far away. */
	String scritta() {
		return (barca ? "b" : "e") + ";" + ax + ";" + ay + ";" + az + ";" + bx + ";" + by + ";" + bz + ";" + quota + ";" + parte + ";" + yawA + ";" + yawB + ";" + (daTerra ? 1 : 0) + ";" + (aTerra ? 1 : 0);
	}

	/** What {@link #scritta} wrote; null for nothing one can read. */
	static Rotta leggi(String s) {
		String[] v = s.split(";");
		if (v.length != 13) {
			return null;
		}
		try {
			return new Rotta(v[0].equals("b"), Double.parseDouble(v[1]), Double.parseDouble(v[2]), Double.parseDouble(v[3]), Double.parseDouble(v[4]), Double.parseDouble(v[5]), Double.parseDouble(v[6]), Double.parseDouble(v[7]), Long.parseLong(v[8]),
					Float.parseFloat(v[9]), Float.parseFloat(v[10]), v[11].equals("1"), v[12].equals("1"));
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
