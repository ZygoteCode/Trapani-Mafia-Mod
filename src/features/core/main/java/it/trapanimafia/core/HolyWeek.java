package it.trapanimafia.core;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * The option of the real calendar for Holy Week (NC-20): a server can let the Misteri leave on the real Good Friday, by its own date in
 * Trapani, instead of on the seventh day of every cycle. That day every game day is the day of the procession, the day before they are
 * announced, and in the days from Palm Sunday on the town gets ready; for the rest of the year the cycle goes by without them. Easter
 * is worked out with the algorithm of Meeus. Without the option nothing changes.
 */
public final class HolyWeek {
	public enum Phase {
		/** A time like any other. */
		NONE,
		/** The first days, from Palm Sunday on: the town gets ready. */
		HOLY_WEEK, THURSDAY, GOOD_FRIDAY, EASTER, TUESDAY, WEDNESDAY, SATURDAY
	}

	/** The date of the server; the tests have their own. */
	private static volatile Clock clock = Clock.system(ZoneId.of("Europe/Rome"));
	/** What the server has said, on a client: null where one decides by oneself. */
	private static volatile Phase told;
	private static volatile boolean toldReal;

	private HolyWeek() {
	}

	/** The date of Easter in a year of the Gregorian calendar (Meeus, Astronomical Algorithms, chapter 8). */
	public static LocalDate easter(int year) {
		int a = year % 19, b = year / 100, c = year % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
		int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = (a + 11 * h + 22 * l) / 451;
		int n = h + l - 7 * m + 114;
		return LocalDate.of(year, n / 31, n % 31 + 1);
	}

	public static Phase phase(LocalDate date) {
		long before = ChronoUnit.DAYS.between(date, easter(date.getYear()));
		return before == 2 ? Phase.GOOD_FRIDAY : before == 3 ? Phase.THURSDAY : before == 4 ? Phase.WEDNESDAY : before == 5 ? Phase.TUESDAY : before == 6 || before == 7 ? Phase.HOLY_WEEK
				: before == 1 ? Phase.SATURDAY : before == 0 || before == -1 ? Phase.EASTER : Phase.NONE;
	}

	/**
	 * What a day of the game is in Holy Week: by the cycle, where the Tuesday of the first procession comes two days before Good Friday and the
	 * Wednesday the day before it; by the real year, when that counts, and then every day of the game is what today is.
	 */
	public static Phase of(long day) {
		if (real()) {
			return CityCalendar.adesso(day) ? now() : Phase.NONE;
		}
		int cycle = (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
		return day < 1 ? Phase.NONE : switch (cycle) {
			case CityCalendar.MISTERI_DAY - 2 -> Phase.TUESDAY;
			case CityCalendar.MISTERI_DAY - 1 -> Phase.WEDNESDAY;
			case CityCalendar.MISTERI_DAY -> Phase.GOOD_FRIDAY;
			case CityCalendar.MISTERI_DAY + 1 -> Phase.SATURDAY;
			case CityCalendar.EASTER_DAY -> Phase.EASTER;
			default -> Phase.NONE;
		};
	}

	/** Whether the real calendar counts here. */
	public static boolean real() {
		return told != null ? toldReal : TrapaniConfig.get().events.realHolyWeek;
	}

	/** Where we are in the real year, when it counts. */
	public static Phase now() {
		return !real() ? Phase.NONE : told != null ? told : phase(LocalDate.now(clock));
	}

	/** The next Good Friday, from today on. */
	public static LocalDate nextGoodFriday() {
		LocalDate today = LocalDate.now(clock), friday = easter(today.getYear()).minusDays(2);
		assert friday.getDayOfWeek() == DayOfWeek.FRIDAY;
		return friday.isBefore(today) ? easter(today.getYear() + 1).minusDays(2) : friday;
	}

	/** The day of the cycle as it is lived: with the real calendar the Misteri and their eve come when they come. */
	static int cycleDay(long day) {
		int cycle = (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
		if (!real()) {
			return cycle;
		}
		return switch (CityCalendar.adesso(day) ? now() : Phase.NONE) {
			case GOOD_FRIDAY -> CityCalendar.MISTERI_DAY;
			case THURSDAY -> CityCalendar.MISTERI_DAY - 1;
			default -> cycle == CityCalendar.MISTERI_DAY ? CityCalendar.MISTERI_DAY + 1 : cycle == CityCalendar.MISTERI_DAY - 1 ? CityCalendar.MISTERI_DAY - 2 : cycle;
		};
	}

	/** On a client: follows the calendar of the server; with null it goes back to its own. */
	public static void follow(Boolean real, Phase phase) {
		toldReal = real != null && real;
		told = real == null ? null : phase;
	}

	/** For the tests. */
	static void clock(Clock c) {
		clock = c;
	}
}
