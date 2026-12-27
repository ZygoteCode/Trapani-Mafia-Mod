package it.trapanimafia.core;

/**
 * What is special about a day in town (NC-17, NC-19): the Thursday market, the weeks of Christmas, and now and then something that
 * changes the day for everybody: the buses on strike, the road works, a concert in the square, a cruise ship in the port, a new
 * exhibition. The same for every world and known to both sides, so the paper announces it, the buses do not run, the citizens go
 * to the square and the navigator goes round the road works. Never on the days of memory, of the Misteri and of the feasts: those
 * have their own.
 */
public final class DailyEvents {
	public enum Event {
		NONE,
		/** The buses stay in the depot, except in the hours that the law guarantees. */
		SCIOPERO,
		/** A stretch of Via Fardella closed for the day. */
		LAVORI,
		/** A stage in the square, music from nine in the evening. */
		CONCERTO,
		/** A cruise ship in the port: the Corso full of visitors. */
		CROCIERA,
		/** The opening of an exhibition in the afternoon. */
		MOSTRA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Christmas in the compressed calendar: the huts of the market in the square, from the eighth of December on. */
	public static final int CHRISTMAS_FROM = 26;
	private static final int THURSDAY = 3;

	private static volatile long forcedDay = -1;
	private static volatile Event forced = Event.NONE;

	private DailyEvents() {
	}

	/** The days the road redone with a rigged contract is dug up again (phase 10 [16]): set by civic. */
	public static volatile java.util.function.LongPredicate badRoad = d -> false;
	/** The days the school roof leaks and the pupils stay home (phase 10 [16]): set by civic. */
	public static volatile java.util.function.LongPredicate schoolShut = d -> false;
	/** The Thursdays on which the stalls stay in the lorries, for the rain or for the wind (phase 32 [AD-1]): set by who tells the alerts. */
	public static volatile java.util.function.LongPredicate marketOff = d -> false;

	public static Event of(long day) {
		if (day == forcedDay) {
			return forced;
		}
		int cycle = CityCalendar.cycleDay(day);
		if (day < 1 || cycle == CityCalendar.MISTERI_DAY || CityCalendar.solemn(day)) {
			return Event.NONE;
		}
		if (badRoad.test(day) && CityCalendar.weekday(day) < 5) {
			return Event.LAVORI;
		}
		long h = (day + 0x51C1) * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		int roll = (int) Math.floorMod(h ^ h >>> 27, 100L), weekday = CityCalendar.weekday(day);
		Event e = roll < 10 ? Event.SCIOPERO : roll < 21 ? Event.LAVORI : roll < 35 ? Event.CONCERTO : roll < 50 ? Event.CROCIERA : roll < 59 ? Event.MOSTRA : Event.NONE;
		return switch (e) {
			// nobody works on a Sunday, and nobody plays in the maestrale
			case SCIOPERO, LAVORI -> weekday >= 5 ? Event.NONE : e;
			// under the extraordinary commission the Comune puts on no concerts and no exhibitions
			case CONCERTO -> CityWeather.of(day) == CityWeather.Wind.MAESTRALE || weekday < 3 || Prefettura.dissolved.getAsBoolean() ? Event.NONE : e;
			case MOSTRA -> Prefettura.dissolved.getAsBoolean() ? Event.NONE : e;
			case CROCIERA -> CityWeather.of(day) == CityWeather.Wind.MAESTRALE ? Event.NONE : e;
			default -> e;
		};
	}

	/** The weekly market: every Thursday, unless it is a feast. */
	public static boolean market(long day) {
		return CityCalendar.weekday(day) == THURSDAY && !feast(day) && CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY && !marketOff.test(day);
	}

	/** Sant'Alberto and the Madonna di Trapani: the stands of calia e simenza are out. */
	public static boolean feast(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle == CityCalendar.SANT_ALBERTO_DAY || cycle == CityCalendar.FESTA_DAY;
	}

	public static boolean christmas(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle >= CHRISTMAS_FROM || cycle == 0; // up to the Epiphany, which is on the first day of the cycle (NameDays)
	}

	/** The evenings when one sits out before the door: from June to September in the compressed year, when it does not blow. */
	public static boolean summer(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle >= 12 && cycle <= 19;
	}

	/** The bathing season, from June to September: from the tenth to the twentieth day of the cycle. */
	public static boolean bathing(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle >= 10 && cycle <= 20;
	}

	/** Whether the schools are open in this part of the year: not from June to the middle of September, nor at Christmas. */
	public static boolean school(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return !(cycle >= 11 && cycle <= 19) && !christmas(day) && !schoolShut.test(day);
	}

	/** The buses that run in spite of a strike: to work and back. */
	public static boolean guaranteed(double hour) {
		return hour >= 6 && hour < 9 || hour >= 17.5 && hour < 20.5;
	}

	/** Forces the event of one day (admin command, autotest). */
	public static void force(long day, Event event) {
		forced = event;
		forcedDay = day;
	}

	/** How much the town is that of who lives there and how much that of who visits it, from 0 in January to 1 in August (phase 32 [AD-24]). */
	public static double turisti(long day) {
		int month = it.trapanimafia.core.provincia.Tempo.mese(day);
		double summer = Math.exp(-Math.pow((month - 8) / 1.7, 2)), spring = 0.35 * Math.exp(-Math.pow((month - 5) / 1.3, 2)), christmas = month == 12 ? 0.16 : 0;
		return Math.min(1, 0.06 + summer + spring + christmas);
	}
}
