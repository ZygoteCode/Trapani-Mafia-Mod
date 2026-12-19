package it.trapanimafia.core;

/**
 * The wind of the day over Trapani, the same in every world: mostly calm, sometimes scirocco (the hot wind from the
 * Sahara: shutters closed, empty streets in the afternoon, sand in the air) or maestrale (the cold north-west wind,
 * the most frequent one; rough sea). See docs/studi/CULTURA_SICILIANA.md, section 6.
 */
public final class CityWeather {
	public enum Wind {
		CALMO, SCIROCCO, MAESTRALE
	}

	/** A day forced by an administrator (for tests and storytelling), or -1. */
	private static volatile long forcedDay = -1;
	private static volatile Wind forced = Wind.CALMO;

	private CityWeather() {
	}

	/** The wind of a game day: about one day in eight of scirocco and one in six of maestrale. */
	public static Wind of(long day) {
		if (day == forcedDay) {
			return forced;
		}
		long h = day * 0x9E3779B97F4A7C15L + 0x5DEECE66DL;
		h ^= h >>> 31;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 29;
		int roll = (int) Math.floorMod(h, 100L);
		return roll < 12 ? Wind.SCIROCCO : roll < 29 ? Wind.MAESTRALE : Wind.CALMO;
	}

	/** Forces the wind of one day (admin command, autotest). */
	public static void force(long day, Wind wind) {
		forced = wind;
		forcedDay = day;
	}

	/** True in the hot afternoon of a scirocco day, when the controra lasts until six. */
	public static boolean sciroccoAfternoon(long day, double hour) {
		return of(day) == Wind.SCIROCCO && hour >= 12.5 && hour < 18;
	}
}
