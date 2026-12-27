package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Disegno;

import java.util.List;

/**
 * The exercise with paint (phase 29 [AR-39]): on the mornings of Monday, Wednesday and Friday, when nobody shoots at paper, the short range is a field with things to hide behind; two squads, little balls of colour that wash off with water. Here is where
 * everything stands, how a ball goes, and what a morning is worth: what one has painted, how long one has been behind something, and what one wears for the times one is caught. Pure.
 */
final class Vernice {
	/** From when to when one may begin. */
	static final double DALLE = 8.8, ALLE = 12.3;
	private static final int[] GIORNI = {0, 2, 4};

	/** Something to hide behind, two blocks wide: its first cell, on the right of who comes; the other is the one before. */
	record Riparo(String pezzo, int u, int v) {
		double mezzo() {
			return u - 0.5;
		}
	}

	/** On the way of who plays, from the benches to the flag. */
	static final List<Riparo> RIPARI = List.of(new Riparo("riparo_tavole", 26, 68), new Riparo("riparo_sacchi", 19, 73), new Riparo("fusti_prova", 32, 75), new Riparo("riparo_tavole", 24, 80), new Riparo("riparo_sacchi", 34, 83),
			new Riparo("riparo_sacchi", 16, 84), new Riparo("riparo_tavole", 28, 91), new Riparo("fusti_prova", 17, 96), new Riparo("riparo_sacchi", 31, 102));
	/** Where the three of the other squad stand, each behind a row of sacks one block before them; the one of one's own who keeps count. */
	static final int[][] ALTRI = {{21, 90}, {35, 97}, {24, 107}};
	static final int[] COMPAGNO = {18, 71};
	/** The round boards, one block wide. */
	static final int[][] TAVOLE = {{14, 78}, {37, 79}, {29, 87}, {13, 95}, {38, 103}, {17, 106}};
	/** Where one begins, where the flag is. */
	static final double[] PARTENZA = {25, 65.4};
	static final int[] BANDIERA = {28, 109};
	/** How many balls there are in the bowl, how many times one may be caught before it is over. */
	static final int PALLINE = 40, FUORI = 6;
	/** How fast a ball goes, of who plays and of the others, and how much it falls, in blocks and ticks; for how long. */
	static final double PASSO = 2.0, PASSO_ALTRI = 1.5, CADE = 0.009;
	static final int DURATA = 34;
	/** The other three: every so many ticks one lifts the thing, looks, and lets go; the three of them one after the other. */
	static final int OGNI = 72, ALZA = 18, ABBASSA = 34;
	/** A round board: how high its middle is, how large it is. */
	static final double TAVOLA_ALTA = 20.6 / 16, TAVOLA_MEZZA = 0.5;

	private Vernice() {
	}

	static boolean giorno(long day) {
		int week = CityCalendar.weekday(day);
		return (week == GIORNI[0] || week == GIORNI[1] || week == GIORNI[2]) && Orario.feriale(day) && !VoliMilitari.silenzio(day);
	}

	static boolean aperta(long day, double hour) {
		return giorno(day) && hour >= DALLE && hour < ALLE;
	}

	static long prossima(long day) {
		long d = day;
		while (!giorno(d)) {
			d++;
		}
		return d;
	}

	/** What one of the three is doing at a tick: 0 waits, 1 has it up and looks, 2 lets go now. */
	static int fa(int who, long tick) {
		long t = Math.floorMod(tick + who * (long) (OGNI / ALTRI.length), (long) OGNI);
		return t == ALZA ? 2 : t < ABBASSA ? 1 : 0;
	}

	/** A step of a ball: where it is and how it goes, {x, y, z, dx, dy, dz}, a tick later. */
	static double[] passo(double[] b) {
		return new double[] {b[0] + b[3], b[1] + b[4], b[2] + b[5], b[3], b[4] - CADE, b[5]};
	}

	/** What each time one is caught takes away: less, the better one is covered by what one wears. */
	static int costo(int protection) {
		return 12 - Math.clamp(protection, 0, 10);
	}

	/**
	 * How a morning went.
	 *
	 * @param tavole     the round boards painted, {@code compagni} the others; {@code coperto} how much of the time nobody could see them, in hundredths
	 * @param macchie    how many times they were caught, {@code protezione} what they had on for it
	 * @param via        where they went, {@code presi} where they were caught: {u, v}
	 */
	record Esito(int tavole, int compagni, int coperto, int macchie, int protezione, boolean arrivato, List<double[]> via, List<double[]> presi) {
		int lordo() {
			return tavole * 5 + compagni * 10 + coperto * 3 / 10 + (arrivato ? 10 : 0);
		}

		int punti() {
			return Math.max(0, lordo() - macchie * costo(protezione));
		}

		int voto() {
			return !arrivato && macchie >= FUORI ? 0 : punti() >= 65 ? 2 : punti() >= 35 ? 1 : 0;
		}
	}

	// ------------------------------------------------------------------ the field as one sees it afterwards

	private static final double SCALA = 3.9;

	private static int px(double v) {
		return (int) Math.round(4 + (v - 64.5) * SCALA * 0.96);
	}

	private static int py(double u) {
		return (int) Math.round(4 + (u - 11) * SCALA * 0.92);
	}

	/** From above, the benches on the left and the flag on the right: the covers, the others, the way one has gone, where one was caught. */
	static Disegno campo(Esito e) {
		int high = py(40) + 4;
		Disegno d = new Disegno(high);
		d.pieno(0, 0, Disegno.LARGO, high, 0x7F9A5C).cornice(1, 1, Disegno.LARGO - 1, high - 1, 0x5E7544);
		for (Riparo r : RIPARI) {
			riparo(d, r.mezzo(), r.v, r.pezzo.equals("riparo_tavole") ? 0x8A6238 : r.pezzo.equals("fusti_prova") ? 0xB5402E : 0xD2B483);
		}
		for (int[] a : ALTRI) {
			riparo(d, a[0], a[1] - 1, 0xD2B483);
			d.pieno(px(a[1]) - 2, py(a[0]) - 2, px(a[1]) + 3, py(a[0]) + 3, 0x2F6FA8);
		}
		for (int[] t : TAVOLE) {
			d.pieno(px(t[1]) - 1, py(t[0]) - 2, px(t[1]) + 1, py(t[0]) + 3, 0xF4F2EA);
		}
		d.pieno(px(BANDIERA[1]), py(BANDIERA[0]) - 5, px(BANDIERA[1]) + 6, py(BANDIERA[0]) - 1, 0xF07A1E).linea(0x3A3A3A, px(BANDIERA[1]), py(BANDIERA[0]) - 5, px(BANDIERA[1]), py(BANDIERA[0]) + 4);
		if (e.via.size() > 1) {
			int[] pts = new int[e.via.size() * 2];
			for (int k = 0; k < e.via.size(); k++) {
				pts[2 * k] = Math.clamp(px(e.via.get(k)[1]), 2, Disegno.LARGO - 2);
				pts[2 * k + 1] = Math.clamp(py(e.via.get(k)[0]), 2, high - 2);
			}
			d.linea(0xFFFFFF, pts);
		}
		for (double[] p : e.presi) {
			int x = Math.clamp(px(p[1]), 4, Disegno.LARGO - 4), y = Math.clamp(py(p[0]), 4, high - 4);
			d.pieno(x - 3, y - 1, x + 3, y + 2, 0x54AAE0).pieno(x - 1, y - 3, x + 2, y + 4, 0x54AAE0);
		}
		return d;
	}

	private static void riparo(Disegno d, double middle, int v, int rgb) {
		d.pieno(px(v) - 1, py(middle - 1), px(v) + 2, py(middle + 1), rgb);
	}
}
