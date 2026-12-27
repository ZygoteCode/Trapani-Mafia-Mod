package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * An evening that has ended badly (phase 30 [DD-36]). It is seldom, never twice in sixty days; it is somebody of the town, of whom the family has asked that nothing be said: no name, no place, no how. Nobody one knows is taken away from the
 * game, nothing is ever seen; there is a morning in front of a church. Pure.
 */
final class Perdita {
	/** Among so many days there is one; how far the first of them may be from the beginning; the least between one and the next. */
	static final int OGNI = 91, LARGO = 20, MINIMO = 60;
	/** When it is, the morning after; for how many days one hears of it. */
	static final double DALLE = 10, ALLE = 11;
	static final int SE_NE_PARLA = 3;

	private Perdita() {
	}

	private static boolean libero(long day) {
		return !CityCalendar.solemn(day) && !CityCalendar.quiet(day) && !CityCalendar.holiday(day) && CityCalendar.festa(day).isEmpty() && !Prevenzione.giornata(day);
	}

	/** The day of a stretch of days on which it is known: neither it nor the morning after are days of something else. */
	private static long giorno(long stretch) {
		long d = stretch * OGNI + 7 + Math.floorMod(CityHash.mix(stretch * 0x9E3779B97F4A7C15L ^ 0x51L), (long) LARGO);
		while (!libero(d) || !libero(d + 1) || CityCalendar.weekday(d + 1) == 6) {
			d++;
		}
		return d;
	}

	/** Whether it is known on this day. */
	static boolean saputo(long day) {
		return day >= 0 && giorno(Math.floorDiv(day, (long) OGNI)) == day;
	}

	/** Whether this is the morning of the goodbye. */
	static boolean saluto(long day) {
		return day >= 1 && saputo(day - 1);
	}

	/** Whether people still speak low. */
	static boolean silenzio(long day) {
		for (int k = 0; k <= SE_NE_PARLA; k++) {
			if (day - k >= 0 && saputo(day - k)) {
				return true;
			}
		}
		return false;
	}

	/** Which of the churches of the town, so many of them. */
	static int chiesa(long day, int many) {
		return (int) Math.floorMod(CityHash.mix(Math.floorDiv(day, (long) OGNI) * 31 + 7), (long) many);
	}
}
