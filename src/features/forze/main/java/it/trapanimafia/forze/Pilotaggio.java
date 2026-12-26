package it.trapanimafia.forze;

/**
 * How the jet of who is learning goes (phase 28 [FA-45]): its nose comes after one's eyes, leaning as it turns, the engine a little more or a little less; it goes neither under a height nor over another, and at the edge of the piece of sea
 * kept for it it comes round by itself. A toy of the game: no measure of a real one and nothing one could learn to fly from. The same in the air and in the simulator. Pure.
 */
public final class Pilotaggio {
	/** How many blocks a tick, at the least and at the most; how high over the sea, at the least and at the most. */
	public static final double PIANO = 1.2, FORTE = 2.6, BASSO = 92, ALTO = 520;
	/** The piece of sea kept for it, off the north shore and far from every house: from one corner to the other. */
	public static final double X0 = -7000, Z0 = -9600, X1 = 1000, Z1 = -2600;
	/** How far inside its edge it begins to come round; how far from the lowest and the highest height the nose begins to be held. */
	private static final double BORDO = 260, MARGINE = 46;
	private static final float INCLINA = 66, ROLLA = 4.4f, ALZA = 1.6f, SU = 42, GIU = -38;

	/** Where it is and how it lies: the nose up and the right wing down more than nothing, in degrees; how many blocks it does in a tick. */
	public record Assetto(double x, double y, double z, float yaw, float pitch, float roll, double passo) {
		/** The way it goes. */
		public double[] verso() {
			double a = Math.toRadians(yaw), p = Math.toRadians(pitch);
			return new double[] {-Math.sin(a) * Math.cos(p), Math.sin(p), Math.cos(a) * Math.cos(p)};
		}

		/** The engine as it is shown, from 1 to 10. */
		public int motore() {
			return 1 + (int) Math.round(9 * (passo - PIANO) / (FORTE - PIANO));
		}
	}

	private Pilotaggio() {
	}

	/** Whether a place is over the piece of sea kept for it. */
	public static boolean dentro(double x, double z) {
		return x >= X0 && x <= X1 && z >= Z0 && z <= Z1;
	}

	/** Whether it comes round by itself, being too near the edge or beyond it with its nose outwards. */
	public static boolean bordo(Assetto a) {
		double[] w = a.verso();
		return a.x < X0 + BORDO && w[0] < 0.1 || a.x > X1 - BORDO && w[0] > -0.1 || a.z < Z0 + BORDO && w[2] < 0.1 || a.z > Z1 - BORDO && w[2] > -0.1;
	}

	private static float gradi(float a) {
		return Inseguimento.gradi(a);
	}

	/**
	 * After a tick.
	 *
	 * @param eyesYaw, eyesPitch which way one looks, as the game has it: down is more than nothing
	 * @param gas                1 more, -1 less, 0 as it is
	 */
	public static Assetto dopo(Assetto a, float eyesYaw, float eyesPitch, int gas) {
		float to = eyesYaw;
		if (bordo(a)) { // back to the middle, whatever one looks at
			to = (float) Math.toDegrees(Math.atan2(-((X0 + X1) / 2 - a.x), (Z0 + Z1) / 2 - a.z));
		}
		float turn = gradi(to - a.yaw), lean = Math.clamp(turn * 2.2f, -INCLINA, INCLINA), roll = a.roll + Math.clamp(lean - a.roll, -ROLLA, ROLLA);
		double pace = Math.clamp(a.passo + gas * 0.016 - Math.sin(Math.toRadians(a.pitch)) * 0.007, PIANO, FORTE);
		float yaw = gradi(a.yaw + (float) (Math.sin(Math.toRadians(roll)) * 3.4 / (0.55 + 0.45 * pace)));
		float up = Math.clamp(-eyesPitch, GIU, SU);
		// the nose is held where the lowest and the highest height are near
		double under = (a.y - BASSO) / MARGINE, over = (ALTO - a.y) / MARGINE;
		up = (float) Math.clamp(up, under < 1 ? GIU * Math.max(0, under) + (under < 0 ? 12 : 0) : GIU, over < 1 ? SU * Math.max(0, over) - (over < 0 ? 12 : 0) : SU);
		float pitch = a.pitch + Math.clamp((up - a.pitch) * 0.24f, -ALZA, ALZA);
		Assetto b = new Assetto(a.x, a.y, a.z, yaw, pitch, roll, pace);
		double[] w = b.verso();
		return new Assetto(a.x + w[0] * pace, Math.clamp(a.y + w[1] * pace, BASSO - 2, ALTO + 2), a.z + w[2] * pace, yaw, pitch, roll, pace);
	}

	/** How it leans, for who sees only its nose turn: degrees a tick to degrees. */
	public static float inclina(float turnATick) {
		return Math.clamp(turnATick * 26, -INCLINA, INCLINA);
	}
}
