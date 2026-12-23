package it.trapanimafia.realestate.abitare;

import it.trapanimafia.core.provincia.Tempo;

/**
 * What a home uses and what one pays for it (phase 21 [CI-13, CI-15]): light, gas, water and the line, by its square metres, its energy class, who lives there and the season; every eight days
 * a bill, once a year the refuse tax. The figures are of the game, on the scale of its wages. Pure.
 */
public enum Utenze {
	LUCE, GAS, ACQUA, LINEA;

	/** Every how many days a bill comes, within how many it is to be paid, after how many more it is cut off. */
	public static final int OGNI = 8, SCADE = 5, STACCO = 10;
	/** What is added to a bill that is late, in hundredths; what it costs to have a supply put back, in cents. */
	public static final int MORA = 5;
	public static final long RIALLACCIO = 3_000;
	private static final double[] CLASSE = {0.35, 0.5, 0.65, 0.8, 1, 1.2, 1.45};

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** Whether the heating is on, and whether the air conditioning is. */
	public static boolean inverno(long day) {
		int m = Tempo.mese(day);
		return m >= 11 || m <= 3;
	}

	public static boolean estate(long day) {
		int m = Tempo.mese(day);
		return m >= 6 && m <= 9;
	}

	/** What one day costs, in cents. */
	public double giorno(int metres, char energyClass, int people, long day) {
		double k = CLASSE[Math.clamp(energyClass - 'A', 0, 6)];
		return switch (this) {
			case LUCE -> 35 + metres * (estate(day) ? 0.75 + 0.75 * k : 0.55 + 0.25 * k) + 8 * people;
			case GAS -> 18 + 6 * people + (inverno(day) ? metres * 1.7 * k : 0);
			case ACQUA -> 20 + 14 * people;
			case LINEA -> 85;
		};
	}

	/** The refuse tax of a year, by the metres and by who lives there; two thirds of it for who has little. */
	public static long tari(int metres, int people, boolean bonus) {
		long all = 900 + metres * 22L + people * 450L;
		return Math.round(all * (bonus ? 0.67 : 1) / 10) * 10;
	}
}
