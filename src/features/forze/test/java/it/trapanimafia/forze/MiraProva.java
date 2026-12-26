package it.trapanimafia.forze;

import it.trapanimafia.vehicles.Torretta;
import it.trapanimafia.world.gen.monument.CampoManovra;

/** Somebody up in the turret on the middle one of the three places, who aims at one of its silhouettes: for the pictures and for MirinoTest. */
public final class MiraProva {
	/** The mouth of the tube and its way; the eyes, and which way they look; how far the silhouette is. */
	public record Scena(double[] bocca, double x, double y, double z, double yaw, double pitch, int lontano) {
	}

	private MiraProva() {
	}

	public static Scena scena() {
		Bersagli.Bersaglio b = Bersagli.di(1).get(3);
		double u = CampoManovra.PIAZZOLE[1], v = 141.5, du = b.mezzo() - u, dv = b.v() - v, far = Math.hypot(du, dv), y = Terrequiete.livello();
		float yaw = Terrequiete.yaw(0, 1), turn = (float) Math.toDegrees(Math.atan2(du, dv)), rise = (float) Bersagli.alzo(far - Torretta.BOCCA);
		double x = Terrequiete.x(u, v), z = Terrequiete.z(u, v), a = Math.toRadians(yaw), sx = -Math.sin(a), sz = Math.cos(a);
		return new Scena(new Torretta(turn, rise).bocca(x, y, z, yaw), x - sx * 0.28, y + 2.13 + 1.02, z - sz * 0.28, yaw + turn, -rise, (int) Math.round(far));
	}

	public static void main(String[] args) {
		Scena s = scena();
		System.out.printf("MIRA %.2f %.2f %.2f yaw %.2f pitch %.2f far %d%n", s.x, s.y, s.z, s.yaw, s.pitch, s.lontano);
	}
}
