package it.trapanimafia.core;

/**
 * The football team of the town in the game, the «Granata Falce», maroon like the real colours of Trapani but invented, as are its opponents (phase 11 [26]): a
 * match every Sunday afternoon outside the summer, at home one week and away the next; the result worked out from the week, the same for everybody. Pure.
 */
public final class Granata {
	public static final String TEAM = "Granata Falce";
	/** The opponents of the season, all invented. */
	public static final String[] OPPONENTS = {"atletico_scirocco", "sporting_maestrale", "virtus_saline", "real_egadi", "unione_tonnara", "dinamo_cassatella",
			"folgore_zibibbo", "libertas_libeccio"};

	/** A match: against whom, at home or away, the goals of the granata and of the others. */
	public record Partita(String opponent, boolean home, int us, int them) {
		public String outcome() {
			return us > them ? "vittoria" : us == them ? "pareggio" : "sconfitta";
		}
	}

	private Granata() {
	}

	/** Whether there is a match on a day: on Sundays, outside the summer. */
	public static boolean matchDay(long day) {
		return CityCalendar.weekday(day) == 6 && !DailyEvents.summer(day);
	}

	/** The match of the week of a day (its Sunday). */
	public static Partita of(long day) {
		long week = Math.floorDiv(day, 7L);
		long h = (week + 0x6A7A7AL) * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
		h ^= h >>> 29;
		// at home one Sunday in two; the order shifts every cycle, so that the summer break does not always take the same
		boolean home = Math.floorMod(week + Math.floorDiv(week, 4L), 2L) == 0;
		String opponent = OPPONENTS[(int) Math.floorMod(week, (long) OPPONENTS.length)];
		return new Partita(opponent, home, goals(h, home ? 16 : 11), goals(h >>> 20, home ? 10 : 14));
	}

	/** When the match begins, when it ends: two halves with the break between them. */
	public static final double INIZIO = 15, FINE = 16.9;

	/** A goal: at which hour of the afternoon, whether it is ours. */
	public record Gol(double ora, boolean nostro) {
	}

	/** The goals of the match of a day, one after the other; as many as its result says. */
	public static java.util.List<Gol> gol(long day) {
		if (!matchDay(day)) {
			return java.util.List.of();
		}
		Partita p = of(day);
		java.util.SplittableRandom rng = new java.util.SplittableRandom(day * 7_919L + 0x60AL);
		java.util.List<Gol> out = new java.util.ArrayList<>();
		for (int k = 0; k < p.us() + p.them(); k++) {
			double at = rng.nextDouble();
			out.add(new Gol(at < 0.5 ? INIZIO + 0.06 + at * 1.56 : 16.02 + (at - 0.5) * 1.7, k < p.us()));
		}
		out.sort(java.util.Comparator.comparingDouble(Gol::ora));
		return java.util.List.copyOf(out);
	}

	/** The score at an hour: ours, theirs. */
	public static int[] punteggio(long day, double hour) {
		int us = 0, them = 0;
		for (Gol g : gol(day)) {
			if (g.ora <= hour) {
				us += g.nostro ? 1 : 0;
				them += g.nostro ? 0 : 1;
			}
		}
		return new int[] {us, them};
	}

	/** Goals from a number: mostly none, one or two, now and then more; {@code strength} in tenths. */
	private static int goals(long h, int strength) {
		int roll = (int) Math.floorMod(h, 100L), goals = 0, need = 100 - strength * 4;
		while (roll >= need && goals < 5) {
			goals++;
			need += (100 - need) / 2 + 1;
		}
		return goals;
	}
}
