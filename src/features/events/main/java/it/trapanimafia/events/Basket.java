package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.world.gen.CityHash;

/**
 * The town's basketball (phase 16 [NC-93]): «Drepanum Basket», an invented team, plays on Sunday from autumn to spring; on Monday the Gazzetta tells how
 * it went, in a few words, as the town says it at the bar. Teams and players invented: no real club.
 */
final class Basket {
	static final int VARIANTS = 3;

	private Basket() {
	}

	static void register() {
		NewsDesk.addSpecial(Basket::news);
	}

	/** Whether the team played on a day: Sundays out of summer. */
	static boolean played(long day) {
		return CityCalendar.weekday(day) == 6 && !DailyEvents.summer(day);
	}

	/** Whether the team won the match of a day: a little more than half of the times. */
	static boolean won(long day) {
		return Math.floorMod(CityHash.mix(day * 0xBA5CE7L), 100L) < 55;
	}

	/** The Monday news of the Sunday match, or null. */
	static String news(long day) {
		long sunday = day - 1;
		if (CityCalendar.weekday(day) != 0 || !played(sunday)) {
			return null;
		}
		int k = (int) Math.floorMod(CityHash.mix(sunday ^ 0x7E57L), (long) VARIANTS);
		return "trapani_mafia.news.special.basket." + (won(sunday) ? "vinto" : "perso") + "." + k;
	}
}
