package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The dogs that wait at «Quattro Cucce» (phase 32 [AD-57]): four a week, each with its age, its size, its character; and the talk one has before taking one home, that matches people and dogs and does not judge the people. No dog is ever put
 * down, and whoever is not chosen is there next week. Pure.
 */
public final class Rifugio {
	/** One of them: which of the names it has, its coat, its years, how much it has to run (0 to 2), whether it is good with children, with cats, and with being alone. */
	public record Cane(int id, int nome, int manto, int anni, int corre, boolean bimbi, boolean gatti, boolean solo) {
	}

	/** What one is asked, and how many answers each has. */
	public enum Domanda {
		CASA(2), TEMPO(3), CAMMINA(3), BIMBI(2), GATTI(2);

		public final int risposte;

		Domanda(int answers) {
			risposte = answers;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int QUANTI = 4, NOMI = 20;
	/** How many of the five things must go well together. */
	public static final int BASTA = 4;

	private Rifugio() {
	}

	private static int tiro(long week, int k, int what, int sides) {
		return (int) Math.floorMod(CityHash.mix(week * 7_919 + k * 131L + what * 17L + 3), (long) sides);
	}

	/** Those of a week. */
	public static List<Cane> settimana(long week) {
		List<Cane> out = new ArrayList<>();
		List<Integer> names = new ArrayList<>();
		for (int k = 0; k < QUANTI; k++) {
			int name = tiro(week, k, 0, NOMI);
			while (names.contains(name)) {
				name = (name + 1) % NOMI;
			}
			names.add(name);
			int years = 1 + tiro(week, k, 2, 11);
			out.add(new Cane((int) (week * 10 + k), name, tiro(week, k, 1, 4), years, years > 8 ? 0 : tiro(week, k, 3, 3), tiro(week, k, 4, 4) != 0, tiro(week, k, 5, 5) < 3, tiro(week, k, 6, 2) == 0));
		}
		return out;
	}

	/**
	 * How many of the five things go well: the house (0 a flat, 1 with a yard), the time one is out (0 little, 1 half the day, 2 all of it), how much one walks (0 to 2), children at home (0 no, 1 yes), cats at home (0 no, 1 yes).
	 */
	public static int adatto(Cane c, int[] a) {
		int good = 0;
		good += a[0] == 1 || c.corre < 2 ? 1 : 0;
		good += a[1] == 0 || a[1] == 1 && (c.solo || c.anni > 3) || a[1] == 2 && c.solo ? 1 : 0;
		good += a[2] >= c.corre ? 1 : 0;
		good += a[3] == 0 || c.bimbi ? 1 : 0;
		good += a[4] == 0 || c.gatti ? 1 : 0;
		return good;
	}

	/** The first thing that does not go well, or null when all does. */
	public static Domanda intoppo(Cane c, int[] a) {
		if (a[4] == 1 && !c.gatti) {
			return Domanda.GATTI;
		}
		if (a[3] == 1 && !c.bimbi) {
			return Domanda.BIMBI;
		}
		if (a[2] < c.corre) {
			return Domanda.CAMMINA;
		}
		if (a[0] == 0 && c.corre == 2) {
			return Domanda.CASA;
		}
		return adatto(c, a) < Domanda.values().length ? Domanda.TEMPO : null;
	}
}
