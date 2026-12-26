package it.trapanimafia.forze;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;

/**
 * The training ground as who works there knows it (phase 28 [FA-23, FA-41…FA-47]): its places by the columns of its plan ({@link CampoManovra}), when somebody is there, how far one may go with what one drives. The place is on no map. Pure.
 */
public final class Terrequiete {
	public static final String ZONA = "terrequiete";
	/** From when to when there is somebody. */
	static final double APRE = 7.4, CHIUDE = 17;
	/** How far over the fence what one drives may stick out before it is out. */
	private static final double FUORI = 2;

	private Terrequiete() {
	}

	public static Zona zona() {
		return ZoneMilitari.di(ZONA);
	}

	static boolean qui(Zona zone) {
		return zone != null && zone.id().equals(ZONA);
	}

	/** Whether people work there: not on Saturdays, Sundays and holidays, as in the barracks. */
	static boolean lavora(long day, double hour) {
		return Orario.feriale(day) && hour >= APRE && hour < CHIUDE;
	}

	/** A point of the plan in the world: the middle of the column (u, v) is (u, v). */
	static double x(double u, double v) {
		Zona o = zona();
		return o.x(0, 0) + 0.5 + (o.x(1, 0) - o.x(0, 0)) * u + (o.x(0, 1) - o.x(0, 0)) * v;
	}

	static double z(double u, double v) {
		Zona o = zona();
		return o.z(0, 0) + 0.5 + (o.z(1, 0) - o.z(0, 0)) * u + (o.z(0, 1) - o.z(0, 0)) * v;
	}

	/** A point of the world in the plan. */
	static double u(double x, double z) {
		Zona o = zona();
		return (x - 0.5 - o.x(0, 0)) * (o.x(1, 0) - o.x(0, 0)) + (z - 0.5 - o.z(0, 0)) * (o.z(1, 0) - o.z(0, 0));
	}

	static double v(double x, double z) {
		Zona o = zona();
		return (x - 0.5 - o.x(0, 0)) * (o.x(0, 1) - o.x(0, 0)) + (z - 0.5 - o.z(0, 0)) * (o.z(0, 1) - o.z(0, 0));
	}

	/** Which way one looks who goes so much to the right and so much in, in degrees. */
	static float yaw(double du, double dv) {
		double dx = x(du, dv) - x(0, 0), dz = z(du, dv) - z(0, 0);
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	/** Where one stands on its level ground, and on a column with a hump or a dip. */
	static int livello() {
		return CityTerrain.standY(zona().varco()[0], zona().varco()[1]);
	}

	static int suolo(double u, double v) {
		return livello() + CampoManovra.quota((int) Math.round(u), (int) Math.round(v));
	}

	/** Whether what one drives is still in it: inside the fence, or in its gate. */
	static boolean dentro(double u, double v) {
		return u >= -CampoManovra.SINISTRA - FUORI && u <= CampoManovra.DESTRA + FUORI && v <= CampoManovra.FONDO + FUORI && v >= -FUORI;
	}
}
