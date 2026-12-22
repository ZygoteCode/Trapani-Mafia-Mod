package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni.Profilo;

import java.util.Map;

/**
 * How full of visitors a comune is on a day (phase 20 [PV-18]): a hundred is a town with its beds, its car parks and its beaches full; more than that is a queue at the crossroads. In July
 * and August come nearly four tenths of the visitors of a year, as the figures of the province say; the rest of it follows the months, the day of the week, the wind and the rain, and in
 * the inland towns the feast of the patron saint. The peaks are of the game. Pure: the same day always has the same crowd.
 */
public final class Folla {
	/** The middle of August on a Sunday without wind, comune by comune; the others have the few who come through all the year. */
	private static final Map<String, Integer> CULMINE = Map.ofEntries(Map.entry("san_vito_lo_capo", 128), Map.entry("favignana", 122), Map.entry("castellammare_del_golfo", 118), Map.entry("pantelleria", 92), Map.entry("alcamo", 90),
			Map.entry("castelvetrano", 90), Map.entry("campobello_di_mazara", 88), Map.entry("erice", 86), Map.entry("trapani", 84), Map.entry("custonaci", 84), Map.entry("marsala", 82), Map.entry("mazara_del_vallo", 68), Map.entry("valderice", 62),
			Map.entry("petrosino", 62), Map.entry("calatafimi_segesta", 54), Map.entry("misiliscemi", 46), Map.entry("gibellina", 34), Map.entry("salemi", 32));
	private static final int ALTROVE = 20;
	/** Month by month, August being one. */
	private static final double[] MESI = {0.15, 0.15, 0.25, 0.4, 0.42, 0.62, 0.86, 1, 0.58, 0.35, 0.18, 0.2};
	/** From here on the car parks are full in the middle of the day. */
	public static final int PIENO = 90;

	private Folla() {
	}

	/** The most a comune sees in the year, without its feast. */
	public static int culmine(Profilo c) {
		return CULMINE.getOrDefault(c.id(), ALTROVE);
	}

	/** Whether people come here for the summer: where there are lidi, shuttles, full car parks. */
	public static boolean meta(Profilo c) {
		return c.costa() && culmine(c) >= 60;
	}

	/** What the month and the day of the week make of the peak, from 0 to 1. */
	static double calendario(long day) {
		int week = CityCalendar.weekday(day);
		return MESI[Tempo.mese(day) - 1] * (CityCalendar.holiday(day) || week == 6 ? 1 : week == 5 ? 0.95 : 0.84);
	}

	/** How full a comune is on a day, a hundred being full. */
	public static int di(Profilo c, long day) {
		Tempo.Giorno w = Tempo.di(day);
		double sky = w.pioggia() >= 8 ? 0.55 : w.pioggia() > 0 ? 0.8 : w.vento() == CityWeather.Wind.MAESTRALE && c.costa() ? c.isola() ? 0.7 : 0.82 : 1;
		int feast = CityCalendar.cycleDay(day) == c.patrono().ciclo() ? 45 : 0;
		return (int) Math.round(Math.min(culmine(c) * calendario(day) * sky + feast, 135));
	}

	/** How many of those of the day are about at an hour, from 0 to 1: they come after breakfast, are all there from eleven to half past five, and half of them stay for dinner. */
	public static double ora(double hour) {
		return hour < 7 ? 0.3 : hour < 11 ? 0.3 + (hour - 7) * 0.175 : hour < 17.5 ? 1 : hour < 20 ? 1 - (hour - 17.5) * 0.14 : hour < 23.5 ? 0.65 : 0.3;
	}

	/** Whether the car parks of a comune are full now. */
	public static boolean parcheggiPieni(Profilo c, long day, double hour) {
		return meta(c) && di(c, day) * ora(hour) >= PIENO;
	}

	/** Of a hundred places in the car parks and along the kerbs, how many are taken now. */
	public static int posti(Profilo c, long day, double hour) {
		return meta(c) ? (int) Math.clamp(30 + 0.68 * di(c, day) * ora(hour), 30, 97) : 45;
	}

	/** The minutes more the last stretch of road takes at an hour, in the queue: nothing where the car parks have room. */
	public static int coda(Profilo c, long day, double hour) {
		double much = di(c, day) - PIENO;
		boolean there = hour >= 9.5 && hour < 12.5, back = hour >= 17.5 && hour < 20;
		return !meta(c) || much <= 0 || !there && !back ? 0 : (int) Math.round(6 + much * 0.6);
	}
}
