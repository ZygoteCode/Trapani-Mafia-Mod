package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.HolyWeek;

/**
 * The fishing boats of Trapani and what comes ashore (docs/studi/TRAPANI.md, idea 8): they stay in port when the maestrale blows, on Sundays and on the feasts,
 * and one year in three they stop for some days all together, because the fuel costs more than the fish is worth, as in 2026. When nobody has been out the fish
 * is dear, when they have all been out it is cheap. The same on both sides and in every world. Pure.
 */
public final class Marineria {
	/** The days of the stop in the years when there is one, and how many years out of how many. */
	private static final int FROM = 19, DAYS = 3, EVERY = 3;

	private Marineria() {
	}

	/** Whether the boats are stopped because of the price of the fuel. */
	public static boolean stopped(long day) {
		if (day < 1) {
			return false;
		}
		int cycle = (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
		return Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE), (long) EVERY) == 1 && cycle >= FROM && cycle < FROM + DAYS;
	}

	/** The first day of a stop, the last one, or neither: 1, -1, 0. */
	public static int turn(long day) {
		return !stopped(day) ? 0 : !stopped(day - 1) ? 1 : !stopped(day + 1) ? -1 : 0;
	}

	/** Whether the boats go out on a day. */
	public static boolean out(long day) {
		return !stopped(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE && CityCalendar.weekday(day) != 6 && !ashore(day);
	}

	/** The days on which nobody goes to sea, whatever the sea is like: Good Friday, Easter, the patron of the sailors, the two feasts of August. */
	private static boolean ashore(long day) {
		HolyWeek.Phase holy = HolyWeek.of(day);
		return holy == HolyWeek.Phase.GOOD_FRIDAY || holy == HolyWeek.Phase.EASTER || DailyEvents.feast(day) || CityCalendar.cycleDay(day) == CityCalendar.SANTU_PATRI_DAY;
	}

	/** Whether there is fish to sell on the quay in the morning: what the boats bring back. */
	public static boolean landing(long day) {
		return out(day);
	}

	/** How many days it is that nobody has brought fish, today included. */
	public static int without(long day) {
		int n = 0;
		while (n < 6 && !out(day - n)) {
			n++;
		}
		return n;
	}

	/** What fish costs on a day, in hundredths of what it costs on a day like the others: more for each day without boats, less when they have been out for days. */
	public static int price(long day) {
		int without = without(day);
		if (without > 0) {
			return Math.min(190, 112 + without * 13 + (stopped(day) ? 15 : 0));
		}
		int days = 0;
		while (days < 5 && out(day - days)) {
			days++;
		}
		return 100 - (days - 1) * 3;
	}

	/** Whether a thing is fish that comes from the boats. */
	public static boolean fish(String item) {
		return item.endsWith(":cod") || item.endsWith(":salmon") || item.endsWith(":sgombro") || item.endsWith(":tropical_fish") || item.endsWith(":pufferfish");
	}
}
