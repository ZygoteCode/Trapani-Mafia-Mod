package it.trapanimafia.arredi;

import it.trapanimafia.core.CityWeather;

/**
 * The wind over the city and the salt pans, which turns the sails of the mills (E-69). It comes only from the clock of the
 * world, from the wind of the day ({@link CityWeather}) and from the rain, so everybody sees the same: a breath in the calm
 * days, more with the scirocco, a gale with the maestrale; within the day it grows with the sun, as the breeze from the sea
 * does, and drops at night.
 */
public final class Vento {
	private static final double DAY = 24000;
	/** Under this the millers leave the sails still. */
	static final double CALM = 0.14;
	/** Turns a minute of the sails in the strongest wind: a mill of the salt pans is a slow machine. */
	static final double FULL_SPEED = 9;

	private Vento() {
	}

	/**
	 * @param clock the clock of the Overworld in ticks, 0 at six in the morning
	 * @param rain  how much it rains, 0 to 1: the rain comes with the wind
	 * @return 0 in a dead calm, 1 in the strongest wind
	 */
	public static double strength(double clock, double rain) {
		double days = clock / DAY - 0.25; // whole at noon
		double noon = Math.floor(days), part = days - noon;
		double smooth = part * part * (3 - 2 * part);
		double today = ofDay((long) noon) * (1 - smooth) + ofDay((long) noon + 1) * smooth;
		double hour = part + 0.5 - Math.floor(part + 0.5); // 0 at midnight, 0.5 at noon
		double breeze = hour > 0.25 && hour < 0.87 ? Math.sin(Math.PI * (hour - 0.25) / 0.62) : 0;
		return Math.clamp(today * (0.4 + 0.6 * breeze) + 0.3 * rain, 0, 1);
	}

	/** Degrees the sails of a mill turn in a tick. */
	public static double sails(double clock, double rain) {
		double wind = strength(clock, rain);
		return wind < CALM ? 0 : (0.2 + 0.8 * (wind - CALM) / (1 - CALM)) * FULL_SPEED * 360 / 1200;
	}

	/** The wind of a day at noon, from a quarter to 1. */
	private static double ofDay(long day) {
		long h = (day + 0x7AB) * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
		double own = (h >>> 40) / (double) (1 << 24);
		return switch (CityWeather.of(day)) {
			case CALMO -> 0.25 + 0.35 * own;
			case SCIROCCO -> 0.6 + 0.2 * own;
			case MAESTRALE -> 0.85 + 0.15 * own;
		};
	}
}
