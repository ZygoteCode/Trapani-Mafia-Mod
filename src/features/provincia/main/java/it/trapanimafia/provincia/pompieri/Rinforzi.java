package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Mari;

/**
 * The summer crew of Pantelleria (phase 26 [VF-31]): from June to September four more, with their pick-up for the fires of the country. They come with the ferry from Trapani: on the days it stays in the harbour they stay there with it, and the
 * island waits. Pure.
 */
public final class Rinforzi {
	/** The months they are there, the first and the last; how many they are. */
	static final int DA = 6, A = 9, QUANTI = 4;

	private Rinforzi() {
	}

	private static boolean stagione(long day) {
		int m = Tempo.mese(day);
		return m >= DA && m <= A;
	}

	/** Whether the ferry for the island sails. */
	static boolean traghetto(long day) {
		return Mari.oggi(Mari.of("pantelleria"), day) == Mari.Esito.PARTE;
	}

	/** The day of this summer on which they have landed, or -1: not the season, or still waiting on the quay. */
	public static long arrivati(long day) {
		if (!stagione(day)) {
			return -1;
		}
		long first = day;
		while (stagione(first - 1)) {
			first--;
		}
		for (long d = first; d <= day; d++) {
			if (traghetto(d)) {
				return d;
			}
		}
		return -1;
	}

	/** Whether they are waiting in Trapani for the sea to calm down. */
	public static boolean aspettano(long day) {
		return stagione(day) && arrivati(day) < 0;
	}

	/** Whether they are on the island on a day. */
	public static boolean presenti(long day) {
		return arrivati(day) >= 0;
	}
}
