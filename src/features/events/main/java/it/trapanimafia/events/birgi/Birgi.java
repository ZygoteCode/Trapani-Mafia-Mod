package it.trapanimafia.events.birgi;

/**
 * The airport of Birgi as a node of the town (phase 19 [UL-31]): the flights of the day (Voli of the world, a timetable of their kind) bring the passengers
 * who come into town, by the shuttle to the bus terminal an hour after the landing, by taxi, by a rented car, or picked up by somebody; for the departures
 * the shuttle leaves the terminal two hours and a little before. About a million passengers a year, more in summer: some ninety a flight in winter, a
 * hundred and fifty in summer. The taxi rank of the terminal empties as the taxis come back; the desk of the car hire (an invented firm) rents a car for a
 * day to who has the licence. Figures of the game, to be checked. Pure.
 */
public final class Birgi {
	/** From the landing to the shuttle at the terminal, and from the shuttle at the terminal to the departure, in hours. */
	public static final double SHUTTLE_AFTER = 1.1, SHUTTLE_BEFORE = 2.2;
	/** How the passengers go: by the shuttle, by taxi, by a rented car (the rest are picked up). */
	static final double BY_SHUTTLE = 0.45, BY_TAXI = 0.2, BY_RENTAL = 0.15;
	/** People in a taxi on average, and how long a taxi takes to come back to the rank, in minutes of the game. */
	static final double PER_TAXI = 2.2, ROUND_MINUTES = 25;

	/** What a flight brings to the terminal: people on the shuttle, groups for the taxis, cars to rent. */
	public record Domanda(int shuttle, int taxis, int rentals) {
	}

	private Birgi() {
	}

	public static int passengers(boolean summer) {
		return summer ? 150 : 90;
	}

	public static Domanda domanda(int passengers) {
		int shuttle = (int) Math.round(passengers * BY_SHUTTLE);
		int taxis = (int) Math.ceil(passengers * BY_TAXI / PER_TAXI);
		int rentals = (int) Math.round(passengers * BY_RENTAL / 2.5);
		return new Domanda(shuttle, taxis, rentals);
	}

	/** When the shuttle of a landing is at the terminal, and when the one of a departure leaves it. */
	public static double atTerminal(double landing) {
		return landing + SHUTTLE_AFTER;
	}

	public static double leavesTerminal(double departure) {
		return departure - SHUTTLE_BEFORE;
	}

	/** The groups still waiting at the taxi rank so many minutes after the shuttle came, with so many taxis going round. */
	public static int queue(int groups, int taxis, double minutes) {
		if (minutes < 0) {
			return 0;
		}
		int served = taxis * (1 + (int) Math.floor(minutes / ROUND_MINUTES));
		return Math.max(0, groups - served);
	}

	/** The car hire of a day: dearer in summer (cents). */
	public static long rental(boolean summer) {
		return summer ? 6_500 : 4_500;
	}
}
