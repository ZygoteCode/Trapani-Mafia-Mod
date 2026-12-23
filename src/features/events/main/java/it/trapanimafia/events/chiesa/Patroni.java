package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.world.guide.Anno;

import java.util.Locale;
import java.util.Map;

/**
 * The day of the saint a church is named after (phase 23 [CC-25]), from the Roman calendar, in the compressed year of the town. A feast never falls in Lent, nor on a day that already has something of the
 * whole town: it is moved to the nearest free day, as is done when two feasts meet. The cathedral, the Annunziata and Sant'Alberto have the great feasts of August. Pure.
 */
public final class Patroni {
	/** A piece of the name, month and day; the first that is found counts, so the longer ones come before. */
	private static final Map<String, int[]> SANTI = santi();

	private Patroni() {
	}

	private static Map<String, int[]> santi() {
		Map<String, int[]> m = new java.util.LinkedHashMap<>();
		Object[][] all = {{"sant'antonio abate", 1, 17}, {"lourdes", 2, 11}, {"antonio di padova", 6, 13}, {"francesco di paola", 5, 2}, {"francesco", 10, 4}, {"san pietro", 6, 29}, {"san giuseppe", 5, 1}, {"andrea", 11, 30},
				{"sacro cuore", 6, 12}, {"cristo re", 11, 24}, {"martino", 11, 11}, {"lucia", 12, 13}, {"loreto", 12, 10}, {"caterina", 11, 25}, {"maria maggiore", 8, 5}, {"ippolito", 8, 13}, {"custonaci", 8, 28}, {"porto salvo", 8, 20},
				{"rosario", 10, 7}, {"maddalena", 7, 22}, {"isidoro", 5, 15}, {"giovanni battista", 6, 24}, {"lacrime", 9, 1}, {"michele", 9, 29}, {"nicolò", 12, 6}, {"carmine", 7, 16}, {"itria", 6, 9}, {"addolorata", 9, 15},
				{"orsola", 10, 21}, {"ausiliatrice", 5, 24}, {"soccorso", 9, 12}, {"trinità", 6, 7}, {"cataldo", 5, 10}, {"salvatore", 8, 6}, {"liberale", 9, 20}, {"sant'anna", 7, 26}, {"domenico", 8, 8}, {"gesù", 9, 12},
				{"assunta", 8, 22}, {"lorenzo levita", 8, 10}};
		for (Object[] a : all) {
			m.put((String) a[0], new int[] {(Integer) a[1], (Integer) a[2]});
		}
		return m;
	}

	/** The day of the cycle a church has its feast on, or -1 for those that have none of their own. */
	public static int giorno(String name) {
		String n = name.toLowerCase(Locale.ROOT);
		if (n.contains("cattedrale") || n.contains("annunziata") || n.contains("alberto") || n.contains("purgatorio")) {
			return -1;
		}
		for (Map.Entry<String, int[]> e : SANTI.entrySet()) {
			if (n.contains(e.getKey())) {
				int c = NameDays.cycleDayOf(e.getValue()[0], e.getValue()[1]);
				for (int k = 0; k < CityCalendar.CYCLE; k++) { // the nearest free day, after rather than before
					for (int d : new int[] {c + k, c - k}) {
						if (d >= 0 && d < CityCalendar.CYCLE && libero(d)) {
							return d;
						}
					}
				}
			}
		}
		return -1;
	}

	private static boolean libero(int cycleDay) {
		long day = CityCalendar.CYCLE + cycleDay;
		return cycleDay > CityCalendar.EASTER_DAY && !CityCalendar.solemn(day) && Anno.momento(day) == null;
	}
}
