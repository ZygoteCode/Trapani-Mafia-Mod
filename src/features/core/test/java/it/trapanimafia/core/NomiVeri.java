package it.trapanimafia.core;

import java.util.List;
import java.util.Locale;

/** Names of real services, days and offices that have in them a word the mod does not use by itself (phase 30): the tests that look for the word take these away first, and only these. */
public final class NomiVeri {
	private static final List<String> TUTTI = List.of("telefono verde droga", "telefono-verde-droga", "telèfunu virdi droga", "giornata internazionale contro l'abuso e il traffico illecito di droga", "international day against drug abuse and illicit trafficking",
			"jurnata ntirnazziunali contra l'abbusu e lu tràfficu di droga");

	private NomiVeri() {
	}

	/** The text in small letters, without them. */
	public static String togli(String text) {
		String t = text.toLowerCase(Locale.ROOT);
		for (String n : TUTTI) {
			t = t.replace(n, "");
		}
		return t;
	}
}
