package it.trapanimafia.events.corrieri;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;

/**
 * The rounds of the couriers (phase 19 [UL-9]): three invented firms with their vans, the hours of the rounds (Monday to Friday eight to six, Saturday
 * eight to one), how many days a parcel travels by where it comes from (the province one, Sicily two, off the island three, working days), the order of the
 * stops by the nearest one each time, how long a round lasts, and what comes of each stop: delivered by hand, left with a neighbour, or taken to the locker.
 * A parcel never disappears: every stop ends in one of the three. Pure.
 */
public final class GiroCorrieri {
	public static final String[] FIRMS = {"Spedizioni Ponente", "Corriere Grecale", "Pacchi Levante"};
	/** Minutes at a stop, and the blocks the van goes in a minute of the game between stops. */
	static final double STOP_MINUTES = 5, BLOCKS_A_MINUTE = 180;

	public enum Esito {
		CONSEGNATO, VICINO, GIACENZA
	}

	/** Where a parcel comes from, with the working days it travels. */
	public enum Origine {
		PROVINCIA(1), SICILIA(2), CONTINENTE(3);

		public final int days;

		Origine(int days) {
			this.days = days;
		}
	}

	private GiroCorrieri() {
	}

	/** Whether the couriers go round at an hour of a day: weekdays 8-18, Saturday 8-13, never on Sundays and holidays. {@code weekday} 0 is Monday. */
	public static boolean working(int weekday, boolean holiday, double hour) {
		if (holiday || weekday == 6) {
			return false;
		}
		return hour >= 8 && hour < (weekday == 5 ? 13 : 18);
	}

	/** The day a parcel ordered on a day arrives: so many working days later, the days when nobody goes round skipped. */
	public static long arrives(long ordered, Origine from, LongPredicate workingDay) {
		long day = ordered;
		int left = from.days;
		while (left > 0) {
			day++;
			if (workingDay.test(day)) {
				left--;
			}
		}
		return day;
	}

	/** The stops in the order of the round: from the depot, each time the nearest one not yet done. */
	public static List<int[]> order(List<int[]> stops, int fromX, int fromZ) {
		List<int[]> left = new ArrayList<>(stops), out = new ArrayList<>();
		int x = fromX, z = fromZ;
		while (!left.isEmpty()) {
			int best = 0;
			double d = Double.MAX_VALUE;
			for (int k = 0; k < left.size(); k++) {
				double e = Math.hypot(left.get(k)[0] - x, left.get(k)[1] - z);
				if (e < d) {
					d = e;
					best = k;
				}
			}
			int[] next = left.remove(best);
			out.add(next);
			x = next[0];
			z = next[1];
		}
		return out;
	}

	/** How long a round lasts, in minutes of the game: the stops and the way between them. */
	public static double minutes(List<int[]> ordered, int fromX, int fromZ) {
		double way = 0;
		int x = fromX, z = fromZ;
		for (int[] s : ordered) {
			way += Math.hypot(s[0] - x, s[1] - z);
			x = s[0];
			z = s[1];
		}
		return ordered.size() * STOP_MINUTES + way / BLOCKS_A_MINUTE;
	}

	/** What comes of a stop: by hand to whoever is at home; else to a neighbour who is; else to the locker. */
	public static Esito esito(boolean home, boolean neighbour) {
		return home ? Esito.CONSEGNATO : neighbour ? Esito.VICINO : Esito.GIACENZA;
	}

	/** Where a parcel comes from, by the seed of the order: most from off the island, as in the shops online. */
	public static Origine origine(long seed) {
		int roll = (int) Math.floorMod(seed, 10L);
		return roll < 2 ? Origine.PROVINCIA : roll < 4 ? Origine.SICILIA : Origine.CONTINENTE;
	}
}
