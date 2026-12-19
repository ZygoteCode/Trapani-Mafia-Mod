package it.trapanimafia.world.live.funivia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * When the cableway of Erice runs and which cabins are on it (phase 9 [1, 16, 27]). The hours are the real ones of 2026, season by season on the calendar of the town;
 * on Mondays it opens at two, one day a year it is shut for maintenance, and when the maestrale blows it does not run at all.
 * <p>
 * Forty-seven cabins at the same distance from each other, each with its number: whether one is on the line follows from the clock alone. In the morning they come out of
 * the store of the lower station one by one, and after the last ride each goes back into it.
 */
public final class Funivia {
	/** How many cabins there are, how many seats each has, how long after a cabin the next one passes, in ticks. */
	public static final int CABINS = 47, SEATS = 8;
	public static final double EVERY = 2 * Linea.RIDE / CABINS;

	public enum Stato {
		APERTA, CHIUSA, VENTO, MANUTENZIONE
	}

	/** The hours of a season: Monday, Tuesday to Thursday, Friday, Saturday and Sunday, {from, to}. */
	private static final double[][] SPRING = {{14, 20}, {8.5, 20}, {10, 23}, {10, 23}}, JUNE = {{14, 20}, {9.5, 20}, {10, 24}, {10, 24}}, SUMMER = {{14, 24}, {8.5, 24}, {8.5, 24}, {9, 24}},
			SEPTEMBER = {{14, 23}, {8.5, 23}, {8.5, 23}, {9, 24}}, WINTER = {{14, 20}, {8.5, 20}, {8.5, 23}, {9, 24}};
	/** The day of the cycle it is shut to look at the rope and at the rollers: in November, as in reality. */
	public static final int MAINTENANCE = 24;

	/** A cabin on the line: its number, the ride it is doing (one number for each time it passes the wheel of the valley), how long ago it passed there, where it is. */
	public record Cabina(int number, long ride, double ticks, Linea.Punto at) {
		/** Whether it is going up, with its wheel behind it. */
		public boolean up() {
			return ticks < Linea.RIDE;
		}
	}

	/** The clock of the line on a client, smoother than the one of the game (FuniviaRenderer); NaN on the server. */
	public static volatile java.util.function.DoubleSupplier clientClock = () -> Double.NaN;

	private Funivia() {
	}

	private static double[][] season(int cycle) {
		return cycle >= 12 && cycle <= 13 ? JUNE : cycle >= 14 && cycle <= 18 ? SUMMER : cycle >= 19 && cycle <= 20 ? SEPTEMBER : cycle >= 5 && cycle <= 11 ? SPRING : WINTER;
	}

	/** {when the first cabin leaves, when the last one does} on a day, or null when it does not run. */
	public static double[] hours(long day) {
		if (shut(day) != null) {
			return null;
		}
		int weekday = CityCalendar.weekday(day);
		return season(CityCalendar.cycleDay(day))[CityCalendar.holiday(day) || weekday >= 5 ? 3 : weekday == 4 ? 2 : weekday == 0 ? 0 : 1].clone();
	}

	/** Why it does not run on a day, or null. */
	public static Stato shut(long day) {
		return CityCalendar.cycleDay(day) == MAINTENANCE ? Stato.MANUTENZIONE : CityWeather.of(day) == CityWeather.Wind.MAESTRALE ? Stato.VENTO : null;
	}

	/** What the board at the entrance says at a moment. */
	public static Stato state(long clock) {
		long day = CityCalendar.day(clock);
		Stato shut = shut(day);
		double[] open = hours(day);
		double hour = CityCalendar.hour(clock);
		return shut != null ? shut : hour >= open[0] && hour < open[1] ? Stato.APERTA : Stato.CHIUSA;
	}

	/** Whether a cabin leaves the lower station at a moment. */
	private static boolean leaves(double clock) {
		long at = (long) Math.floor(clock);
		return state(at) == Stato.APERTA;
	}

	/** A ride at a moment, or null when no cabin does it then. */
	public static Cabina ride(long ride, double clock) {
		double left = ride * EVERY, ticks = clock - left;
		if (ticks < 0 || ticks >= 2 * Linea.RIDE || !leaves(left)) {
			return null;
		}
		return new Cabina(1 + (int) Math.floorMod(ride, (long) CABINS), ride, ticks, Linea.at(ticks, !leaves(left - 2 * Linea.RIDE), !leaves(left + 2 * Linea.RIDE)));
	}

	/** Every cabin that is out of the store at a moment. */
	public static List<Cabina> at(double clock) {
		List<Cabina> out = new ArrayList<>(CABINS);
		long last = (long) Math.floor(clock / EVERY);
		for (long ride = last - CABINS; ride <= last; ride++) {
			Cabina c = ride(ride, clock);
			if (c != null) {
				out.add(c);
			}
		}
		return out;
	}

	/** Whether the rope runs: there is somebody to be carried. */
	public static boolean running(double clock) {
		long last = (long) Math.floor(clock / EVERY);
		for (long ride = last; ride >= last - CABINS; ride--) {
			if (ride(ride, clock) != null) {
				return true;
			}
		}
		return false;
	}

	/** How many people of no name one sees in a cabin: more at the weekend and towards noon, more up in the morning and more down before dinner. */
	public static int riders(long ride, boolean up) {
		long clock = (long) (ride * EVERY);
		double hour = CityCalendar.hour(clock), busy = up ? Math.exp(-Math.pow((hour - 11) / 2.6, 2)) + 0.6 * Math.exp(-Math.pow((hour - 18) / 1.8, 2)) : Math.exp(-Math.pow((hour - 15.5) / 3.2, 2));
		long day = CityCalendar.day(clock);
		int weekday = CityCalendar.weekday(day);
		double most = (weekday >= 5 || CityCalendar.holiday(day) ? 5 : 3) + (season(CityCalendar.cycleDay(day)) == SUMMER ? 1.5 : 0);
		int luck = CityHash.at((int) (ride % 100_003), up ? 1 : 2, 771) % 100;
		return luck < 28 ? 0 : (int) Math.min(6, Math.round(most * busy * (0.5 + luck / 100.0)));
	}
}
