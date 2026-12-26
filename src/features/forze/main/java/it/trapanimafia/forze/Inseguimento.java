package it.trapanimafia.forze;

import it.trapanimafia.world.gen.monument.CampoManovra;

/**
 * How the station turns, and what it counts (phase 28 [FA-46]): its tubes go after the eyes of who sits on it, a little late and not faster than its gear lets them; a thing is kept while it stays in the ring; a round of the model aeroplane is a
 * turn. Nothing leaves it. The figures are of the game. Pure.
 */
public final class Inseguimento {
	/** Where it stands in the plan: right of the last of the three places, a step behind their edge. */
	static final double POSTO_U = -8.5, POSTO_V = 141.5;
	/** How many degrees a tick it turns and rises at the most; how much of what is left it does in one; how far down and up it goes. */
	static final float GIRA = 4.6f, SALE = 3.2f, PARTE = 0.32f, GIU = -4, SU = 72;
	/** The ring: within how many degrees a thing is in it. How high the axis is over the ground, and how far behind it who sits there is, in blocks. */
	public static final double ANELLO = 3, ASSE = 34 / 16.0, INDIETRO = 13.5 / 16;

	/** How much of a turn one has to keep the thing in the ring, out of a hundred, for it to be well done, and for so and so. */
	public static final int BENE = 55, COSI = 25;

	/** Where it points: from the front of the trailer, more than nothing to the right; up. */
	public record Punta(float giro, float alza) {
		public static final Punta RIPOSO = new Punta(0, 10);

		/** After a tick, towards where somebody looks: yaw and pitch of their eyes (down more than nothing), yaw of the trailer. */
		public Punta segue(float eyesYaw, float eyesPitch, float trailer) {
			return verso(gradi(eyesYaw - trailer), Math.clamp(-eyesPitch, GIU, SU));
		}

		public Punta torna() {
			return verso(RIPOSO.giro, RIPOSO.alza);
		}

		private Punta verso(float turn, float rise) {
			return new Punta(gradi(giro + Math.clamp(gradi(turn - giro) * PARTE, -GIRA, GIRA)), alza + Math.clamp((rise - alza) * PARTE, -SALE, SALE));
		}

		/** The way it points in the world: {dx, dy, dz}. */
		public double[] verso(float trailer) {
			double a = Math.toRadians(trailer + giro), p = Math.toRadians(alza);
			return new double[] {-Math.sin(a) * Math.cos(p), Math.sin(p), Math.cos(a) * Math.cos(p)};
		}
	}

	private Inseguimento() {
	}

	static float gradi(float a) {
		float b = a % 360;
		return b >= 180 ? b - 360 : b < -180 ? b + 360 : b;
	}

	/** By how many degrees a thing is out of the middle of the ring. */
	static double fuori(Punta p, double x, double y, double z, float trailer, double[] thing) {
		double[] w = p.verso(trailer);
		double dx = thing[0] - x, dy = thing[1] - y - ASSE, dz = thing[2] - z, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		return len < 1e-6 ? 0 : Math.toDegrees(Math.acos(Math.clamp((dx * w[0] + dy * w[1] + dz * w[2]) / len, -1, 1)));
	}

	/** How a turn went, by the part of it one has kept the thing in the ring, out of a hundred. */
	static int voto(int percent) {
		return percent >= BENE ? 2 : percent >= COSI ? 1 : 0;
	}

	/** Where it stands in the world: {x, y, z, yaw}. */
	static double[] posto() {
		return new double[] {Terrequiete.x(POSTO_U, POSTO_V), Terrequiete.livello() + (CampoManovra.quota((int) Math.round(POSTO_U), (int) Math.round(POSTO_V))), Terrequiete.z(POSTO_U, POSTO_V), Terrequiete.yaw(0, 1)};
	}
}
