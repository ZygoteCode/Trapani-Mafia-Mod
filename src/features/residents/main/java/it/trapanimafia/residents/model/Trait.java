package it.trapanimafia.residents.model;

import java.util.Locale;

/**
 * Personality traits. They weight dialogue choice, reactions to the player and daily habits.
 */
public enum Trait {
	SOCIEVOLE, RISERVATO, DIFFIDENTE, GENEROSO, IRACONDO, ALLEGRO, CURIOSO, AMBIZIOSO, PAUROSO, ONESTO, OPPORTUNISTA,
	ROMANTICO, PETTEGOLO, PERMALOSO, TESTARDO, IRONICO;

	/** Traits that cannot coexist in the same person. */
	public boolean conflictsWith(Trait other) {
		return pair(SOCIEVOLE, RISERVATO, other) || pair(ONESTO, OPPORTUNISTA, other) || pair(ALLEGRO, IRACONDO, other)
				|| pair(GENEROSO, OPPORTUNISTA, other) || pair(PAUROSO, IRACONDO, other) || pair(DIFFIDENTE, SOCIEVOLE, other);
	}

	private boolean pair(Trait a, Trait b, Trait other) {
		return (this == a && other == b) || (this == b && other == a);
	}

	public String key() {
		return "trapani_mafia.trait." + name().toLowerCase(Locale.ROOT);
	}

	public static Trait byName(String name) {
		try {
			return valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
