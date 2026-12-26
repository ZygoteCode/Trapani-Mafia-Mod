package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;

/**
 * When the range of the training ground is in use (phase 28 [FA-23, FA-47]): on Tuesdays and Thursdays from half past eight to half past twelve, with the red flag up and the way to it shut; never on a holiday nor on the days the town is
 * silent. Pure.
 */
public final class Poligono {
	static final double DALLE = 8.5, ALLE = 12.5;
	/** How long the red flag takes to go up and to come down, in hours; how far one hears it, in blocks. */
	static final double SALE = 0.1, SI_SENTE = 600;
	private static final int[] GIORNI = {1, 3};

	private Poligono() {
	}

	public static boolean giorno(long day) {
		int week = CityCalendar.weekday(day);
		return (week == GIORNI[0] || week == GIORNI[1]) && Orario.feriale(day) && !VoliMilitari.silenzio(day);
	}

	public static boolean aperto(long day, double hour) {
		return giorno(day) && hour >= DALLE && hour < ALLE;
	}

	/** How high the red flag is: it is up before the first shot, and comes down when nobody is at the benches any more. */
	public static double bandiera(long day, double hour) {
		return !giorno(day) ? 0 : Math.clamp(Math.min((hour - DALLE + SALE) / SALE, (ALLE + 2 * SALE - hour) / SALE), 0, 1);
	}

	/** The first day of the range from one on. */
	static long prossimo(long day) {
		long d = day;
		while (!giorno(d)) {
			d++;
		}
		return d;
	}
}
