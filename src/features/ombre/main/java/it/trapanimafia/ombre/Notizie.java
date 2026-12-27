package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * What the Gazzetta says of all this on the days on which nothing special happens (phase 30 [DD-37]): a course, two people taken on, somebody who has felt ill and is better, a seizure without figures. Never a title that attracts; beside each
 * a line of service, for whoever needs it and would not ask. Pure.
 */
final class Notizie {
	static final String N = "trapani_mafia.news.special.ombre_giorno.", VOCE = "trapani_mafia.ombre.controvoce.", SILENZIO = "trapani_mafia.news.special.ombre_silenzio";
	/** How many there are, how many lines of service; one day out of so many, on the average. */
	static final int TUTTE = 12, VOCI = 4, OGNI = 5;

	private Notizie() {
	}

	/** The one of a day, with its line of service; null on most of them. */
	static String di(long day) {
		if (Perdita.saputo(day)) {
			return SILENZIO + "|" + VOCE + 0;
		}
		if (day < 0 || Perdita.silenzio(day) || CityCalendar.quiet(day) || CityCalendar.solemn(day) || Math.floorMod(CityHash.mix(day * 0x51ED27L ^ 0x30L), (long) OGNI) != 0) {
			return null;
		}
		long before = 0; // each has its turn before the first comes back
		for (long d = Math.max(0, day - 400); d < day; d++) {
			before += Math.floorMod(CityHash.mix(d * 0x51ED27L ^ 0x30L), (long) OGNI) == 0 ? 1 : 0;
		}
		return N + (before * 5 % TUTTE) + "|" + VOCE + Math.floorMod(day, (long) VOCI);
	}
}
