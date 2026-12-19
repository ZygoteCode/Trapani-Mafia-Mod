package it.trapanimafia.core;

import java.util.Map;

/**
 * Sicilian names of the players' sub-commands of {@code /trapani} (docs/studi/SICILIANIZZAZIONE.md, 4.4). The Italian
 * ones stay; the aliases work in every language. Only lowercase ASCII letters, as typing and suggestions need.
 * Operator commands have none.
 */
public final class CommandAliases {
	/** First level: Italian sub-command to its Sicilian name. */
	public static final Map<String, String> FIRST = Map.ofEntries(
			Map.entry("entra", "trasi"), Map.entry("esci", "nesci"), Map.entry("info", "unni"), Map.entry("npc", "genti"),
			Map.entry("economia", "sordi"), Map.entry("telefono", "telefunu"), Map.entry("fazione", "fazzioni"),
			Map.entry("ruolo", "ruolu"), Map.entry("missioni", "ncarichi"), Map.entry("giustizia", "giustizzia"),
			Map.entry("indagine", "ndagini"), Map.entry("famiglia", "famigghia"), Map.entry("provincia", "pruvincia"),
			Map.entry("calendario", "calannariu"));
	/** Second level: "parent/child" (Italian) to the Sicilian name of the child. */
	public static final Map<String, String> SECOND = Map.of(
			"vai/via", "strata", "vai/piazza", "chiazza", "vai/quartiere", "quarteri",
			"economia/preleva", "pigghia", "economia/versa", "metti", "npc/inspect", "talia");

	private CommandAliases() {
	}
}
