package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;

/**
 * The Saturday of June on which the headquarters of Milo opens its doors (phase 26 [VF-44]): in the south of the yard a little house of wood with painted flames to knock down with the water, a table with the small helmets, a pile of wood
 * that a fireman puts out now and then to show how; the children take turns, who has them by the hand looks on. Nothing sharp and nothing hot is within their reach. Pure.
 */
public final class PorteAperte {
	static final double DALLE = 9, ALLE = 13.2;
	/** The little house, that looks at who has the nozzle; the table; the pile of wood, on the far side of a line of cones. */
	static final int[] CASETTA = {5719, 870}, TAVOLO = {5725, 870}, CATASTA = {5734, 869};
	/** From where one aims at the little house; how many jets it takes; how far one may be. */
	static final int[] MIRA = {5719, 864};
	static final int GETTI = 6, BAMBINI = 8, GENITORI = 5;
	static final double LONTANO = 9;

	private PorteAperte() {
	}

	public static boolean giorno(long day) {
		return CityCalendar.cycleDay(day) == CityCalendar.PORTE_APERTE_DAY;
	}

	public static boolean aperto(long day, double hour) {
		return giorno(day) && hour >= DALLE && hour < ALLE;
	}

	/** Where the k-th child is at a turn: one at the line with the nozzle, the others in a queue, two at the table. */
	static int[] bambino(int k, long turn) {
		int n = (int) Math.floorMod(k + turn, (long) BAMBINI);
		return n == 0 ? new int[] {MIRA[0], MIRA[1]} : n < 6 ? new int[] {MIRA[0] - 1 - (n - 1) % 3, MIRA[1] - 1 - (n - 1) / 3 * 2} : new int[] {TAVOLO[0] + n - 6, TAVOLO[1] - 2};
	}

	/** Whether the k-th child has the nozzle at a turn. */
	static boolean alLancio(int k, long turn) {
		return Math.floorMod(k + turn, (long) BAMBINI) == 0;
	}

	static int[] genitore(int k) {
		return new int[] {5723 + k * 2, 865 - k % 2}; // beside the line of the water, not across it
	}

	/** Those of the crew: by the little house, at the table, at the pile of wood. */
	static int[] vigile(int k) {
		return switch (k) {
			case 0 -> new int[] {MIRA[0] + 1, MIRA[1] - 1};
			case 1 -> new int[] {TAVOLO[0], TAVOLO[1] + 1};
			default -> new int[] {CATASTA[0] - 3, CATASTA[1] - 2};
		};
	}
}
