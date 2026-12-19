package it.trapanimafia.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Name days (onomastici): in the South they count as much as birthdays (docs/studi/CULTURA_SICILIANA.md). The saint's
 * day of the common first names of the census, from the Roman calendar and the custom of western Sicily (feminine
 * names keep the day of the saint of the masculine one), and its day in the compressed calendar of the town. Names
 * without a clear saint of their own have no name day here.
 */
public final class NameDays {
	/** First name, month, day of the month. */
	private static final Map<String, int[]> SAINTS = Map.ofEntries(
			// January: the Magi at the Epiphany, a common name in the province of Trapani
			Map.entry("Gaspare", new int[]{1, 6}), Map.entry("Gaspara", new int[]{1, 6}),
			Map.entry("Baldassare", new int[]{1, 6}), Map.entry("Baldo", new int[]{1, 6}),
			Map.entry("Mario", new int[]{1, 19}), Map.entry("Paola", new int[]{1, 26}), Map.entry("Angela", new int[]{1, 27}),
			Map.entry("Martina", new int[]{1, 30}),
			Map.entry("Valentina", new int[]{2, 14}),
			Map.entry("Francesca", new int[]{3, 9}),
			Map.entry("Giuseppe", new int[]{3, 19}), Map.entry("Giuseppa", new int[]{3, 19}), Map.entry("Giuseppina", new int[]{3, 19}),
			Map.entry("Giorgio", new int[]{4, 23}), Map.entry("Giorgia", new int[]{4, 23}), Map.entry("Marco", new int[]{4, 25}),
			Map.entry("Caterina", new int[]{4, 29}),
			Map.entry("Mattia", new int[]{5, 14}), Map.entry("Giulia", new int[]{5, 22}),
			Map.entry("Antonio", new int[]{6, 13}), Map.entry("Antonino", new int[]{6, 13}), Map.entry("Antonina", new int[]{6, 13}),
			Map.entry("Antonella", new int[]{6, 13}),
			Map.entry("Vito", new int[]{6, 15}), Map.entry("Vita", new int[]{6, 15}),
			Map.entry("Giovanni", new int[]{6, 24}),
			Map.entry("Pietro", new int[]{6, 29}), Map.entry("Pietra", new int[]{6, 29}), Map.entry("Paolo", new int[]{6, 29}),
			Map.entry("Tommaso", new int[]{7, 3}),
			Map.entry("Benedetto", new int[]{7, 11}), Map.entry("Benedetta", new int[]{7, 11}),
			// the Madonna del Carmine
			Map.entry("Carmelo", new int[]{7, 16}), Map.entry("Carmela", new int[]{7, 16}),
			Map.entry("Anna", new int[]{7, 26}), Map.entry("Gioacchino", new int[]{7, 26}),
			Map.entry("Marta", new int[]{7, 29}), Map.entry("Ignazio", new int[]{7, 31}),
			// the Santissimo Salvatore (the Transfiguration), as many in Sicily keep it; elsewhere 18 March
			Map.entry("Salvatore", new int[]{8, 6}),
			// Sant'Alberto degli Abati, patron of Trapani
			Map.entry("Alberto", new int[]{8, 7}),
			Map.entry("Domenico", new int[]{8, 8}),
			// San Lorenzo, to whom the cathedral of Trapani is dedicated
			Map.entry("Lorenzo", new int[]{8, 10}),
			Map.entry("Chiara", new int[]{8, 11}), Map.entry("Elena", new int[]{8, 18}), Map.entry("Monica", new int[]{8, 27}),
			Map.entry("Rosalia", new int[]{9, 4}),
			// the Most Holy Name of Mary
			Map.entry("Maria", new int[]{9, 12}),
			Map.entry("Matteo", new int[]{9, 21}),
			Map.entry("Michele", new int[]{9, 29}), Map.entry("Gabriele", new int[]{9, 29}), Map.entry("Girolamo", new int[]{9, 30}),
			Map.entry("Francesco", new int[]{10, 4}),
			// the Madonna del Rosario
			Map.entry("Rosario", new int[]{10, 7}), Map.entry("Rosaria", new int[]{10, 7}),
			Map.entry("Teresa", new int[]{10, 15}),
			Map.entry("Simone", new int[]{10, 28}), Map.entry("Simona", new int[]{10, 28}),
			Map.entry("Silvia", new int[]{11, 3}),
			Map.entry("Leonardo", new int[]{11, 6}), Map.entry("Leonarda", new int[]{11, 6}),
			Map.entry("Andrea", new int[]{11, 30}),
			Map.entry("Barbara", new int[]{12, 4}),
			Map.entry("Nicola", new int[]{12, 6}), Map.entry("Nicolò", new int[]{12, 6}), Map.entry("Nicolina", new int[]{12, 6}),
			// the Immacolata Concezione
			Map.entry("Concetta", new int[]{12, 8}),
			Map.entry("Lucia", new int[]{12, 13}), Map.entry("Stefano", new int[]{12, 26}), Map.entry("Davide", new int[]{12, 29}));

	private static final int[] MONTH_START = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334};
	/**
	 * The anchors of the compressed calendar: day of the year (0 = 1 January) and day of the cycle. 21 March is the
	 * day of memory, 7 August Sant'Alberto, 16 August the feast of the Madonna; in between the year runs evenly.
	 */
	private static final int[][] ANCHORS = {
			{0, 0}, {79, CityCalendar.MEMORIA_DAY}, {218, CityCalendar.SANT_ALBERTO_DAY}, {227, CityCalendar.FESTA_DAY},
			{365, CityCalendar.CYCLE}};

	private NameDays() {
	}

	/** {month, day} of the saint of the first name, or null when the name has none here. */
	public static int[] saint(String firstName) {
		int[] d = firstName == null ? null : SAINTS.get(firstName);
		return d == null ? null : d.clone();
	}

	/** The day of the compressed calendar (0 .. CYCLE - 1) for a date of the year. */
	public static int cycleDayOf(int month, int dayOfMonth) {
		int doy = MONTH_START[Math.clamp(month, 1, 12) - 1] + Math.clamp(dayOfMonth, 1, 31) - 1;
		for (int i = 1; i < ANCHORS.length; i++) {
			if (doy < ANCHORS[i][0]) {
				double f = (doy - ANCHORS[i - 1][0]) / (double) (ANCHORS[i][0] - ANCHORS[i - 1][0]);
				return Math.min(CityCalendar.CYCLE - 1, (int) Math.floor(ANCHORS[i - 1][1] + f * (ANCHORS[i][1] - ANCHORS[i - 1][1])));
			}
		}
		return CityCalendar.CYCLE - 1;
	}

	/** The day of the year (0 = 1 January) in the middle of a day of the compressed calendar: what season it is. */
	public static int dayOfYear(int cycleDay) {
		double c = Math.floorMod(cycleDay, CityCalendar.CYCLE) + 0.5;
		for (int i = 1; i < ANCHORS.length; i++) {
			if (c < ANCHORS[i][1]) {
				double f = (c - ANCHORS[i - 1][1]) / (ANCHORS[i][1] - ANCHORS[i - 1][1]);
				return (int) Math.floor(ANCHORS[i - 1][0] + f * (ANCHORS[i][0] - ANCHORS[i - 1][0]));
			}
		}
		return 364;
	}

	/** The day of the cycle of the name day, or -1. */
	public static int cycleDay(String firstName) {
		int[] d = SAINTS.get(firstName == null ? "" : firstName);
		return d == null ? -1 : cycleDayOf(d[0], d[1]);
	}

	public static boolean isNameDay(String firstName, long day) {
		int c = cycleDay(firstName);
		return c >= 0 && c == CityCalendar.cycleDay(day);
	}

	/** The first names that have their name day on the day of the cycle, sorted. */
	public static List<String> names(int cycleDay) {
		List<String> out = new ArrayList<>();
		for (String n : SAINTS.keySet()) {
			if (cycleDay(n) == cycleDay) {
				out.add(n);
			}
		}
		out.sort(null);
		return out;
	}
}
