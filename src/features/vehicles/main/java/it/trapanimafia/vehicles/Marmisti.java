package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import net.minecraft.util.RandomSource;

/**
 * The lorries of the marble on the roads (phase 20 [PV-23]): on working days they go from the quarries of Custonaci down to the port of Trapani with their blocks, and come back empty. In the
 * marble basin one lorry in two is one of them, some more on the roads between it and the port. Pure, but for the dice.
 */
final class Marmisti {
	/** The marble basin, {x0, z0, x1, z1}; what lies between it and the port. */
	private static final int[] BACINO = {9500, -10_500, 21_500, -2600}, VIA = {-600, -10_500, 21_500, 2600};
	/** The commercial quay of Trapani. */
	static final double PORTO_X = 594.5, PORTO_Z = 762;
	private static final double DALLE = 7, ALLE = 17.5;

	private Marmisti() {
	}

	private static boolean in(int[] r, double x, double z) {
		return x >= r[0] && z >= r[1] && x <= r[2] && z <= r[3];
	}

	/** Whether what comes along a road of the country is one of them instead. */
	static boolean passa(RandomSource rng, VehicleType kind, double x, double z, long clock) {
		if (!in(VIA, x, z) || CityCalendar.weekday(CityCalendar.day(clock)) > 4 || CityCalendar.solemn(CityCalendar.day(clock)) || CityCalendar.hour(clock) < DALLE || CityCalendar.hour(clock) > ALLE) {
			return false;
		}
		return in(BACINO, x, z) ? rng.nextInt(100) < (kind == VehicleType.CAMION ? 70 : 7) : kind == VehicleType.CAMION && rng.nextInt(100) < 35;
	}

	/** Loaded towards the port, empty towards the quarries. */
	static int livrea(RandomSource rng, double x, double z, double dx, double dz) {
		boolean down = dx * (PORTO_X - x) + dz * (PORTO_Z - z) > 0;
		return rng.nextInt(2) + (down ? 0 : 2);
	}
}
