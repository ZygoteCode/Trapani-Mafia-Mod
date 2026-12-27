package it.trapanimafia.core;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The end of the year (phase 31 [CB-5]). By the cycle the thirty-first of December is its last day and the first of January the first one, as the hunters and the 118 have always had it; the day before, what sparkles is in the shops; on
 * the evening of the first day the Befana sets out, and with the next morning it is over. With the option of the real calendar it is New Year's Eve when it is so in Trapani, by the date of the server: then every day of the game is what
 * today is, and every midnight the year turns. Pure but for that date.
 */
public final class SanSilvestro {
	public enum Fase {
		/** A time like any other. */
		NIENTE,
		/** From the twenty-second to the thirtieth of December: the shops have it, the notice is on the walls. */
		STAGIONE,
		/** The thirty-first. */
		SILVESTRO,
		/** The first of January. */
		PRIMO,
		/** Until the fifth. */
		FESTE,
		/** The sixth: the Befana, and the end of it all. */
		EPIFANIA
	}

	/** The date of the server; the tests have their own. */
	private static volatile Clock clock = Clock.system(ZoneId.of("Europe/Rome"));
	/** What the server has said, on a client: null where one decides by oneself. */
	private static volatile Fase told;
	private static volatile boolean toldReal;

	private SanSilvestro() {
	}

	/** What a date is. */
	public static Fase di(LocalDate date) {
		int d = date.getDayOfMonth();
		return switch (date.getMonth()) {
			case DECEMBER -> d == 31 ? Fase.SILVESTRO : d >= 22 ? Fase.STAGIONE : Fase.NIENTE;
			case JANUARY -> d == 1 ? Fase.PRIMO : d < 6 ? Fase.FESTE : d == 6 ? Fase.EPIFANIA : Fase.NIENTE;
			default -> Fase.NIENTE;
		};
	}

	/** What a day of the game is. The very first one of a world is a day like any other: nobody comes into being on New Year's Day. */
	public static Fase di(long day) {
		if (reale()) {
			return !CityCalendar.adesso(day) ? Fase.NIENTE : adesso();
		}
		int c = (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
		return day < 1 ? Fase.NIENTE : c == CityCalendar.CYCLE - 2 ? Fase.STAGIONE : c == CityCalendar.CYCLE - 1 ? Fase.SILVESTRO : c == 0 ? Fase.PRIMO : Fase.NIENTE;
	}

	/** Where we are in the real year, when it counts. */
	public static Fase adesso() {
		return !reale() ? Fase.NIENTE : told != null ? told : di(LocalDate.now(clock));
	}

	/** The next thirty-first of December, from today on. */
	public static LocalDate prossimo() {
		return LocalDate.of(LocalDate.now(clock).getYear(), 12, 31);
	}

	/** Whether the real date counts here. */
	public static boolean reale() {
		return told != null ? toldReal : TrapaniConfig.get().events.realNewYear;
	}

	/** Whether the evening of a day is that of the thirty-first. */
	public static boolean vigilia(long day) {
		return di(day) == Fase.SILVESTRO;
	}

	/** Whether the hours just after the midnight with which a day begins are the first of the year. */
	public static boolean primeOre(long day) {
		return reale() ? di(day) == Fase.SILVESTRO || di(day) == Fase.PRIMO : di(day) == Fase.PRIMO;
	}

	/** How many hours there are to the midnight of the year, less than nothing before it; NaN from eight in the morning on, and until noon of the thirty-first. */
	public static double daMezzanotte(long day, double hour) {
		return vigilia(day) && hour >= 12 ? hour - 24 : primeOre(day) && hour < 8 ? hour : Double.NaN;
	}

	/** The night itself: from ten in the evening to two. */
	public static boolean notte(long day, double hour) {
		double h = daMezzanotte(day, hour);
		return h >= -2 && h < 2;
	}

	/** From the twenty-second of December to the sixth of January, both included: when the mayors forbid what bangs. */
	public static boolean feste(long day) {
		return di(day) != Fase.NIENTE;
	}

	/** Whether what sparkles is in the shops: from the twenty-sixth, one would say, to the evening of the thirty-first. */
	public static boolean stagione(long day) {
		return di(day) == Fase.STAGIONE || di(day) == Fase.SILVESTRO;
	}

	/** Whether the Befana goes about: the evening before the sixth, and the morning after. By the cycle that is the evening of the first day and the first hours of the next. */
	public static boolean befana(long day, double hour) {
		if (reale()) {
			return di(day) == Fase.EPIFANIA;
		}
		return di(day) == Fase.PRIMO && hour >= 17 || day > 1 && di(day - 1) == Fase.PRIMO && hour < 10;
	}

	/** On a client: follows the calendar of the server; with null it goes back to its own. */
	public static void follow(Boolean real, Fase phase) {
		toldReal = real != null && real;
		told = real == null ? null : phase;
	}

	/** For the tests. */
	static void clock(Clock c) {
		clock = c;
	}
}
