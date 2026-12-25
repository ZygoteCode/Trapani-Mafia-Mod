package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.world.gen.CityHash;

import java.util.UUID;

/**
 * The deep-sea trawlers of Mazara del Vallo (phase 20 [PV-22]; docs/studi/PROVINCIA_SUD_OVEST.md): three groups of boats that stay out for days, come back in the afternoon with the red prawns
 * and leave again; when it blows from the north-west they wait outside until the sea lets them in. Once a year they all stop for some days, so that the fish may grow (in the game the thirty
 * days of the rule are three). How long the trips are is of the game. The same in every world and on both sides. Pure.
 */
public final class Flotta {
	public static final int GRUPPI = 3;
	/** Six days out, three at home; the hour they tie up and the one the auction begins. */
	private static final int GIRO = 9, FUORI = 6;
	public static final double ATTRACCO = 15.9, ASTA = 16.5;
	private static final int FERMO_DA = 18, FERMO_A = 20;
	/** Where the crews come ashore on the harbour canal: each group has one of the moorings nearest to it. */
	public static final int SBARCO_X = 5140, SBARCO_Z = 40849;

	private Flotta() {
	}

	/** Whether it is the time of the year in which nobody of them may fish. */
	public static boolean fermo(long day) {
		int d = CityCalendar.cycleDay(day);
		return d >= FERMO_DA && d <= FERMO_A;
	}

	/** Whether a group is at sea on a day; on the day it comes back it is not. */
	public static boolean inMare(int gruppo, long day) {
		if (day < 0 || fermo(day)) {
			return false;
		}
		int at = Math.floorMod(day + gruppo * (long) (GIRO / GRUPPI), GIRO);
		if (at < FUORI) {
			return true;
		}
		// the sea does not let them in: a day more, two at most
		for (int d = FUORI; d <= Math.min(at, FUORI + 1); d++) {
			if (CityWeather.of(day - at + d) != CityWeather.Wind.MAESTRALE) {
				return false;
			}
		}
		return at <= FUORI + 1;
	}

	public static boolean rientra(int gruppo, long day) {
		return !inMare(gruppo, day) && inMare(gruppo, day - 1);
	}

	/** The group that comes back on a day, or -1. */
	public static int rientro(long day) {
		for (int g = 0; g < GRUPPI; g++) {
			if (rientra(g, day)) {
				return g;
			}
		}
		return -1;
	}

	/** The next day, from one on, on which some of them come back. */
	public static long prossimo(long day) {
		for (long d = day; d < day + 2L * CityCalendar.CYCLE; d++) {
			if (rientro(d) >= 0) {
				return d;
			}
		}
		return day;
	}

	/** Whether there is fish to sell at the auction of the afternoon: what has just come in, or what the small boats have brought; not on a Sunday, not at Easter. */
	public static boolean asta(long day) {
		return CityCalendar.weekday(day) != 6 && HolyWeek.of(day) != HolyWeek.Phase.EASTER && (rientro(day) >= 0 || !fermo(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE);
	}

	/** Which group a fisherman sails with, or -1 for who goes out with the small boats and sleeps at home. */
	public static int gruppo(UUID id) {
		int n = (int) Math.floorMod(CityHash.mix(id.getLeastSignificantBits() ^ 0xF107A), 5L);
		return n < GRUPPI ? n : -1;
	}
}
