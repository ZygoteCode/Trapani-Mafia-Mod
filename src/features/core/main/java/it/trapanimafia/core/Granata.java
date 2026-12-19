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
