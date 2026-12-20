package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * The cleaning of the streets (phase 19 [UL-34]); pure. Every street is swept one morning a week, always the same for the same name, never on Sunday
 * nor on a holiday: from five to seven in the old town and its quarters (the first group of the water turns), from six to eight elsewhere. Parking is
 * forbidden in those hours, and the temporary signs stand from six of the evening before.
 */
final class Spazzamento {
	static final double SIGNS_FROM = 18;

	private Spazzamento() {
	}

	/** The weekday a street is swept, 0 Monday to 5 Saturday. */
	static int weekday(String street) {
		return (int) Math.floorMod(CityHash.mix(street.hashCode() * 0x9E37L + 11), 6L);
	}

	/** The hours of the sweeping in a quarter. */
	static double[] hours(String quarter) {
		return TurniIdrici.group(quarter).equals("A") ? new double[] {5, 7} : new double[] {6, 8};
	}

	/** Whether a street is swept on a day. */
	static boolean day(String street, long day) {
		return CityCalendar.weekday(day) == weekday(street) && !CityCalendar.holiday(day);
	}

	/** Whether a street of a quarter is being swept at an hour of a day: parking is forbidden. */
	static boolean sweeping(String street, String quarter, long day, double hour) {
		double[] h = hours(quarter);
		return day(street, day) && hour >= h[0] && hour < h[1];
	}

	/** Whether the temporary no-parking signs of a street stand: from six of the evening before to the end of the sweeping. */
	static boolean signs(String street, String quarter, long day, double hour) {
		return day(street, day + 1) && hour >= SIGNS_FROM || day(street, day) && hour < hours(quarter)[1];
	}
}
