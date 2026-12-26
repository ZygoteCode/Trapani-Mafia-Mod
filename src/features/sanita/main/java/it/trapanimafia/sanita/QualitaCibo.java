package it.trapanimafia.sanita;

import java.util.Map;

/**
 * How long food is good for (phase 27 [OS-29]): what has fish or ricotta in it is for the day, what is fried or baked for the day after too; then it smells, and whoever eats it all the same takes a
 * chance. Nothing more than what a grandmother says: fish is kept in the refrigerator. Pure.
 */
public final class QualitaCibo {
	/** How it is: of today, of yesterday, not to be eaten. */
	public enum Stato {
		FRESCO, IERI, VECCHIO;

		public String key() {
			return "trapani_mafia.cibo." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Until how many days after one may eat each: 0 the same day only. */
	private static final Map<String, Integer> GIORNI = Map.ofEntries(Map.entry("trapani_mafia:cuscus_pesce", 0), Map.entry("trapani_mafia:cannolo", 0), Map.entry("trapani_mafia:caldo_freddo", 0), Map.entry("trapani_mafia:cuoppu_panelle", 0),
			Map.entry("trapani_mafia:ricotta", 1), Map.entry("trapani_mafia:cassatella", 1), Map.entry("trapani_mafia:arancina", 1), Map.entry("trapani_mafia:busiate_pesto", 1), Map.entry("trapani_mafia:rianata", 1), Map.entry("trapani_mafia:pane_cunzato", 1),
			Map.entry("minecraft:cod", 0), Map.entry("minecraft:salmon", 0), Map.entry("minecraft:cooked_cod", 1), Map.entry("minecraft:cooked_salmon", 1));

	private QualitaCibo() {
	}

	/** Whether something spoils at all. */
	public static boolean deperibile(String item) {
		return GIORNI.containsKey(item);
	}

	/** How it is after so many days out of the refrigerator. */
	public static Stato stato(String item, long days) {
		int good = GIORNI.getOrDefault(item, Integer.MAX_VALUE);
		return days <= good ? Stato.FRESCO : days == good + 1 ? Stato.IERI : Stato.VECCHIO;
	}

	/** How likely one is to be unwell after it. */
	public static double rischio(String item, long days) {
		return switch (stato(item, days)) {
			case FRESCO -> 0;
			case IERI -> 0.12;
			case VECCHIO -> Math.min(0.85, 0.4 + 0.12 * (days - GIORNI.getOrDefault(item, 0)));
		};
	}

	/** What one gets of it. */
	public static String malanno(String item, long days, double roll) {
		return stato(item, days) == Stato.VECCHIO && roll < 0.6 ? "intossicazione" : "mal_di_pancia";
	}
}
