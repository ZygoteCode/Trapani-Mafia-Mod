package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;

import java.util.SplittableRandom;

/**
 * The weather of the province day by day (phase 20 [PV-14, PV-15, PV-40]): the month a day of the cycle stands for, the wind of CityWeather, the rain in
 * millimetres and the highest temperature. The same in every world. The averages of the months are those of the west coast of Sicily, rounded. Pure.
 */
public final class Tempo {
	public enum Stagione {
		INVERNO, PRIMAVERA, ESTATE, AUTUNNO
	}

	/** The weather of a day: the wind, the rain in millimetres, the highest temperature in degrees. */
	public record Giorno(CityWeather.Wind vento, int pioggia, int massima) {
	}

	/** The month each day of the cycle stands for, between the feasts of the calendar (Carnival, San Giuseppe, the Misteri, Sant'Alberto, the Dead, Christmas). */
	private static final int[] MESE = {1, 2, 3, 3, 3, 4, 4, 4, 4, 4, 5, 5, 6, 6, 7, 8, 8, 8, 8, 9, 10, 10, 11, 11, 11, 12, 12, 12};
	/** By month: the share of days with rain in hundredths, and the average highest temperature. */
	private static final int[] RAINY = {38, 34, 28, 22, 12, 5, 2, 5, 18, 28, 36, 40}, HIGHEST = {15, 15, 17, 19, 23, 27, 30, 31, 27, 24, 19, 16};

	/** The rain of a day an administrator has asked for (for tests and storytelling), or none. */
	private static volatile long forcedDay = Long.MIN_VALUE;
	private static volatile int forced;

	private Tempo() {
	}

	/** Makes it rain so many millimetres on a day. */
	public static void forza(long day, int millimetres) {
		forced = millimetres;
		forcedDay = day;
	}

	public static int mese(long day) {
		return MESE[CityCalendar.cycleDay(day)];
	}

	public static Stagione stagione(long day) {
		int m = mese(day);
		return m == 12 || m <= 2 ? Stagione.INVERNO : m <= 5 ? Stagione.PRIMAVERA : m <= 9 ? Stagione.ESTATE : Stagione.AUTUNNO;
	}

	/** The weather of a day over the whole province. */
	public static Giorno di(long day) {
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ 0x7E3F0L);
		CityWeather.Wind wind = CityWeather.of(day);
		int month = mese(day) - 1;
		double chance = RAINY[month] / 100.0 * (wind == CityWeather.Wind.SCIROCCO ? 0.4 : wind == CityWeather.Wind.MAESTRALE ? 1.4 : 1);
		// a few millimetres most of the times, seldom a storm: the ones of the autumn are the heaviest
		int rain = rng.nextDouble() < chance ? (int) Math.round(1 + -Math.log(1 - rng.nextDouble() * 0.985) * (month == 8 || month == 9 || month == 10 ? 17 : 10)) : 0;
		if (day == forcedDay) {
			rain = forced;
		}
		int hot = HIGHEST[month] + (wind == CityWeather.Wind.SCIROCCO ? 6 : wind == CityWeather.Wind.MAESTRALE ? -2 : 0) + rng.nextInt(-2, 3) - (rain > 0 ? 2 : 0);
		return new Giorno(wind, rain, hot);
	}
}
