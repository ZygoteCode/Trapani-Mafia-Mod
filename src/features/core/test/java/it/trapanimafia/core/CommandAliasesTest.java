package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Sicilian aliases of the commands: plain ASCII words that never hide an Italian command. */
class CommandAliasesTest {
	/** The sub-commands of /trapani at the time of writing (README, docs/studi/SICILIANIZZAZIONE.md). */
	private static final Set<String> ITALIAN = Set.of("entra", "esci", "info", "mappa", "vai", "via", "piazza", "quartiere", "audit", "npc",
			"inspect", "performance", "economia", "preleva", "versa", "dai", "telefono", "fazione", "ruolo", "reset", "missioni",
			"giustizia", "ricercato", "libera", "indagine", "rete", "famiglia", "incarico", "casa", "veicolo", "evento", "provincia",
			"giorno", "operazione", "adesivi", "denuncia", "confisca", "fasi", "meteo", "dialoghi", "reload", "calendario", "dove");

	@Test
	void aliasesArePlainWordsThatDoNotClash() {
		Set<String> seen = new HashSet<>();
		for (String alias : CommandAliases.FIRST.values()) {
			assertTrue(alias.matches("[a-z]+"), alias);
			assertFalse(ITALIAN.contains(alias), alias + " is already an Italian command");
			assertTrue(seen.add(alias), alias + " twice");
		}
		for (String alias : CommandAliases.SECOND.values()) {
			assertTrue(alias.matches("[a-z]+"), alias);
			assertFalse(ITALIAN.contains(alias), alias + " is already an Italian command");
		}
		for (String italian : CommandAliases.FIRST.keySet()) {
			assertTrue(ITALIAN.contains(italian), "alias of an unknown command: " + italian);
		}
		for (String path : CommandAliases.SECOND.keySet()) {
			String[] parts = path.split("/");
			assertTrue(parts.length == 2 && ITALIAN.contains(parts[0]) && ITALIAN.contains(parts[1]), path);
		}
	}
}
