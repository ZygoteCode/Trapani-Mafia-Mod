package it.trapanimafia.events.industria;

import java.util.List;

/**
 * The wholesaler of fruit and vegetables of the industrial zone (phase 19 [UL-29]): an invented depot («Ortofrutta all'ingrosso») that from five in the
 * morning sells by the crate what the season brings — the red garlic of Nubia and the tomatoes in summer, the prickly pears at the end of it, the almonds
 * in autumn, the olives in winter, the basil in spring — at the price of the wholesale, below that of the shops. An official fruit market of Trapani is not
 * documented: a private wholesaler of the game, to be checked. Pure.
 */
public final class Grossista {
	/** A crate of the catalogue: the item, how many in a crate, the price of the crate (cents), the days of the cycle of the year it is about. */
	public record Cassetta(String item, int count, long cents, int from, int to) {
		public boolean inSeason(int cycleDay) {
			return from <= to ? cycleDay >= from && cycleDay <= to : cycleDay >= from || cycleDay <= to;
		}
	}

	/** Open from five to nine on working days. */
	public static final double FROM = 5, TO = 9;
	public static final List<Cassetta> CATALOGO = List.of(
			new Cassetta("trapani_mafia:aglio_nubia", 10, 900, 11, 19), new Cassetta("trapani_mafia:pomodori", 12, 1_000, 10, 20),
			new Cassetta("trapani_mafia:ficodindia", 12, 1_100, 17, 23), new Cassetta("trapani_mafia:mandorle", 8, 1_400, 20, 26),
			new Cassetta("trapani_mafia:olive_condite", 8, 1_200, 23, 6), new Cassetta("trapani_mafia:basilico", 10, 600, 6, 16));

	private Grossista() {
	}

	/** What is in the catalogue on a day of the cycle. */
	public static List<Cassetta> today(int cycleDay) {
		return CATALOGO.stream().filter(c -> c.inSeason(cycleDay)).toList();
	}

	/** Whether the depot sells at an hour of a weekday. */
	public static boolean open(int weekday, boolean holiday, double hour) {
		return weekday != 6 && !holiday && hour >= FROM && hour < TO;
	}

	/** The price of one thing in a crate. */
	public static long unit(Cassetta c) {
		return c.cents() / c.count();
	}
}
