package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;

import java.util.List;
import java.util.Locale;

/**
 * The hours of the barracks (phase 28 [FA-3]): when the bugle sounds and for what, when the flag goes up and comes down. They are hours of the game, taken from no real barracks. Pure.
 */
public final class Orario {
	public enum Squillo {
		SVEGLIA, ALZABANDIERA, ADUNATA, AMMAINABANDIERA, SILENZIO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** A call and its hour. */
	public record Suona(Squillo quale, double ora) {
	}

	/** How long the flag takes, in hours: half a minute for who looks at it. */
	public static final double SALE = 0.5;
	/** When the sun goes down, by month: the sky of the game changes little, the winter a bit earlier. */
	private static final double[] TRAMONTO = {17.4, 17.6, 17.9, 18.1, 18.4, 18.6, 18.6, 18.4, 18.1, 17.8, 17.5, 17.3};

	private Orario() {
	}

	/** A day on which everybody is in: not a Saturday, a Sunday or a holiday. */
	public static boolean feriale(long day) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day);
	}

	public static double tramonto(long day) {
		return TRAMONTO[Tempo.mese(day) - 1];
	}

	/** The calls of a day, in order. */
	public static List<Suona> squilli(long day) {
		Suona down = new Suona(Squillo.AMMAINABANDIERA, tramonto(day)), quiet = new Suona(Squillo.SILENZIO, 22.5);
		return feriale(day) ? List.of(new Suona(Squillo.SVEGLIA, 6.5), new Suona(Squillo.ALZABANDIERA, 8), new Suona(Squillo.ADUNATA, 14), down, quiet) : List.of(new Suona(Squillo.ALZABANDIERA, 9), down, quiet);
	}

	/** The call that sounds between two hours of the same day, or null. */
	public static Squillo fra(long day, double from, double to) {
		for (Suona s : squilli(day)) {
			if (s.ora > from && s.ora <= to) {
				return s.quale;
			}
		}
		return null;
	}

	/** How high the flag is on its pole: 0 when it is folded away, 1 at the top. */
	public static double bandiera(long day, double hour) {
		double up = feriale(day) ? 8 : 9, down = tramonto(day);
		return Math.clamp(Math.min((hour - up) / SALE, (down + SALE - hour) / SALE), 0, 1);
	}

	/** Which of the four hours of guard it is, counted from the first day: who stands at the gate changes with it. */
	public static long guardia(long day, double hour) {
		return day * 6 + (long) Math.floor(hour / 4);
	}
}
