package it.trapanimafia.realestate.bottega;

import it.trapanimafia.core.CityCalendar;

/**
 * The shopping centre outside the town (phase 22 [CO-26]), «Quattro Venti e Mezzo»: open from nine to nine, on Sundays too. What it takes from the shops of the old town, on Sundays and in the last
 * days before Christmas: about an eighth. The building is one the map has without a name; the name is ours. Pure.
 */
public final class Periferia {
	public static final String NOME = "Quattro Venti e Mezzo";
	/** About where its building is. */
	public static final int X = 1_705, Z = 746;
	public static final double APRE = 9, CHIUDE = 21;
	static final double PERDE = 0.12;

	private Periferia() {
	}

	public static boolean aperto(long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		return hour >= APRE && hour < CHIUDE && c != 27 && c != CityCalendar.EASTER_DAY && c != 0; // only at Christmas, at Easter and on the first of the year is it shut
	}

	/** What is left to a shop of the customers of a day: less in the old town on a Sunday, a little more for who is out there. */
	public static double fattore(int x, int z, long day) {
		boolean away = CityCalendar.weekday(day) == 6 || CityCalendar.cycleDay(day) >= 24;
		if (!away || !aperto(day, 12)) {
			return 1;
		}
		return Serrande.centro(x, z) ? 1 - PERDE : Math.hypot(x - X, z - Z) < 700 ? 1 + PERDE / 2 : 1;
	}
}
