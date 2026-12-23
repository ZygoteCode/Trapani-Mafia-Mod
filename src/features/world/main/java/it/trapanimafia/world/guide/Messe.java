package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.Locale;

/**
 * When mass is said in each church (phase 23 [CC-1]), and what else there is on a day: a wedding, the first communions, a baptism, the confirmations. The hours are likely ones, not the real ones of any
 * church: a priest has two or three churches, so that no two of a pair are at the same time. The other Christians have their own hour on Sunday. Always the same for the same church. Pure.
 */
public final class Messe {
	/** How long a mass lasts, on a working day and on a feast, in hours of the game. */
	public static final double FERIALE = 0.6, FESTIVA = 0.95;
	private static final double[][] FERIALI = {{8, 18.5}, {7.5, 18}, {18}, {9, 18.5}, {8.5, 17.5}}, FESTIVI = {{8, 10, 18.5}, {9, 11.5}, {8.5, 11, 19}, {10, 18}, {9.5, 12}};

	/** Which community a place is of, by its name on the map. */
	public enum Comunita {
		PARROCCHIA, ORTODOSSA, ALTRA, NESSUNA;

		public static Comunita di(String name) {
			String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
			if (n.contains("museo") || n.contains("ex chiesa")) {
				return NESSUNA;
			}
			return n.contains("ortodoss") ? ORTODOSSA : n.contains("parola di fede") || n.contains("evangel") || n.contains("valdes") || n.contains("avventist") || n.contains("pentecost") || n.contains("testimoni") || n.contains("moschea") || n.contains("islam") ? ALTRA : PARROCCHIA;
		}
	}

	public enum Tipo {
		MESSA, MATRIMONIO, COMUNIONE, CRESIMA, BATTESIMO;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** How long it lasts, in hours. */
		public double dura() {
			return this == MATRIMONIO || this == COMUNIONE ? 1.1 : this == BATTESIMO ? 0.7 : 1;
		}
	}

	/** Something besides the masses: what, and at what hour. */
	public record Cerimonia(Tipo tipo, double ora) {
		public double fine() {
			return ora + tipo.dura();
		}
	}

	private Messe() {
	}

	private static long tiro(long church, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(church * 0x9E3779B97F4A7C15L ^ day * 7_919L ^ salt * 104_729L), of);
	}

	public static boolean festivo(long day) {
		Anno.Momento m = Anno.momento(day);
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || m != null && m.festa;
	}

	/** The hours of a church on a day; none where nobody says mass, none on Good Friday, when there is none anywhere. */
	public static double[] ore(Comunita whose, long church, long day) {
		if (whose == Comunita.NESSUNA || HolyWeek.of(day) == HolyWeek.Phase.GOOD_FRIDAY && whose == Comunita.PARROCCHIA) {
			return new double[0];
		}
		if (whose != Comunita.PARROCCHIA) {
			return CityCalendar.weekday(day) == 6 ? new double[] {whose == Comunita.ORTODOSSA ? 10 : 10.5} : new double[0];
		}
		double night = Anno.notte(day);
		if (night > 0) { // the vigil has the whole evening to itself; on the eve of Christmas there are the masses of the morning too
			double[] before = Anno.momento(day) == Anno.Momento.VEGLIA ? new double[0] : FESTIVI[(int) tiro(church, 0, 1, FERIALI.length)];
			double[] out = java.util.Arrays.copyOf(before, before.length + 1);
			out[before.length] = night;
			return out;
		}
		int own = (int) tiro(church, 0, 1, FERIALI.length);
		if (festivo(day)) {
			return FESTIVI[own];
		}
		double[] hours = FERIALI[own];
		return CityCalendar.weekday(day) == 5 ? new double[] {18.5} : hours; // on Saturday only in the evening, and it counts for Sunday
	}

	public static double dura(long day) {
		return festivo(day) ? FESTIVA : FERIALE;
	}

	/** At what hour the mass that is being said now began, or less than nothing. */
	public static double inCorso(Comunita whose, long church, long day, double hour) {
		for (double h : ore(whose, church, day)) {
			if (hour >= h && hour < h + dura(day)) {
				return h;
			}
		}
		return -1;
	}

	/** The next mass of the day, or less than nothing. */
	public static double prossima(Comunita whose, long church, long day, double hour) {
		for (double h : ore(whose, church, day)) {
			if (h > hour) {
				return h;
			}
		}
		return -1;
	}

	/** Whether it is Lent, when nobody marries with a feast. */
	public static boolean quaresima(long day) {
		int c = CityCalendar.cycleDay(day);
		return c > CityCalendar.CARNEVALE_DAY && c < CityCalendar.EASTER_DAY;
	}

	/**
	 * What there is in a church besides the masses, or null: the first communions on the Sunday between May and June, the confirmations in October, the weddings on the Saturdays of the good season, the
	 * baptisms on some Sundays after the last mass of the morning.
	 */
	public static Cerimonia cerimonia(Comunita whose, long church, long day) {
		if (whose != Comunita.PARROCCHIA || quaresima(day)) {
			return null;
		}
		int wd = CityCalendar.weekday(day), month = Tempo.mese(day);
		if (wd == 5 && month >= 5 && month <= 10 && tiro(church, day, 3, 100) < 42) {
			return new Cerimonia(Tipo.MATRIMONIO, tiro(church, day, 4, 2) == 0 ? 11 : 16.5);
		}
		if (wd != 6) {
			return null;
		}
		if (month == 5 || month == 6) {
			return tiro(church, 0, 5, 100) < 70 ? new Cerimonia(Tipo.COMUNIONE, 16) : null;
		}
		if (month == 10 && tiro(church, 0, 6, 100) < 45) {
			return new Cerimonia(Tipo.CRESIMA, 16);
		}
		return tiro(church, day, 7, 100) < 38 ? new Cerimonia(Tipo.BATTESIMO, 13) : null;
	}

	/** The same on a day: Ash Wednesday, the Dead, Christmas bring to church those who do not go every Sunday. */
	public static int fedeli(int age, long day) {
		Anno.Momento m = Anno.momento(day);
		int share = fedeli(age, festivo(day));
		return m == null ? share : Math.min(80, m == Anno.Momento.VEGLIA || m == Anno.Momento.CENERI || m == Anno.Momento.DEFUNTI ? Math.max(share * m.affluenza / 100, age >= 40 ? 14 : age >= 14 ? 4 : 0) : share * m.affluenza / 100);
	}

	/** The share of those of an age who go, in hundredths. */
	public static int fedeli(int age, boolean feast) {
		return feast ? age >= 65 ? 52 : age >= 40 ? 21 : age >= 14 ? 8 : age >= 6 ? 17 : 0 : age >= 65 ? 8 : age >= 50 ? 2 : 0;
	}
}
