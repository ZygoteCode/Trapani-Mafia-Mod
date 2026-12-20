package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;

/**
 * The cemetery as a service of the town (phase 19 [UL-32]); pure. The gate opens at half past seven and closes at five; on the day of All Saints and on
 * the day of the Dead it opens at seven, with the volunteers and their wheelchairs at the entrance and more buses; the offices are closed to the public on
 * the two days before. Absolute respect: this is a timetable, nothing else.
 */
final class ServizioCimitero {
	static final double OPEN = 7.5, OPEN_SPECIAL = 7, CLOSE = 17, OFFICE_FROM = 8.5, OFFICE_TO = 12.5;

	private ServizioCimitero() {
	}

	/** Whether a day is one of the two of the Dead: All Saints, the day before, and the day of the Dead. */
	static boolean special(long day) {
		int c = CityCalendar.cycleDay(day);
		return c == CityCalendar.MORTI_DAY || c == CityCalendar.MORTI_DAY - 1;
	}

	/** When the gate opens on a day. */
	static double opens(long day) {
		return special(day) ? OPEN_SPECIAL : OPEN;
	}

	/** Whether the gate is open at an hour of a day. */
	static boolean open(long day, double hour) {
		return hour >= opens(day) && hour < CLOSE;
	}

	/** Whether the offices of the cemetery receive the public: weekday mornings, not on the two days before the Dead nor on the days themselves. */
	static boolean office(long day, double hour) {
		int c = CityCalendar.cycleDay(day), w = CityCalendar.weekday(day);
		boolean before = c >= CityCalendar.MORTI_DAY - 3 && c <= CityCalendar.MORTI_DAY;
		return !before && w < 5 && !CityCalendar.holiday(day) && hour >= OFFICE_FROM && hour < OFFICE_TO;
	}

	/** Whether the custodian says that it is closing: the quarter of an hour before five. */
	static boolean closing(double hour) {
		return hour >= CLOSE - 0.25 && hour < CLOSE;
	}
}
