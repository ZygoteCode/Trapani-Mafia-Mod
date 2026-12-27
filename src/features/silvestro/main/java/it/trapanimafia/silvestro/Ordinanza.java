package it.trapanimafia.silvestro;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.silvestro.Catalogo.Prodotto;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What the mayors forbid at the end of the year (phase 31 [CB-4, CB-42]): in Trapani, as in the text of December 2025, what bangs, crackles or whistles, from the twenty-second of December to the sixth of January, also when it is of free
 * sale; what only gives light stays allowed, and the shows of those who do it for a living too. Of three towns something was found; of the others nothing, and there the rule is only the good manners of everywhere. Pure.
 */
public final class Ordinanza {
	public enum Regola {
		/** Nothing found: away from people and animals, as everywhere. */
		NESSUNA,
		/** What bangs is forbidden. */
		SCOPPI,
		/** It may be done only where there is nobody. */
		ISOLATE
	}

	/** One of them: the rule, the first and the last day as month times a hundred plus day, the fine in cents. */
	record Testo(Regola regola, int dal, int al, long minimo, long massimo) {
		/** Whether it holds in a part of these days. What the calendar calls the season runs from the twenty-second to the thirtieth; by the cycle of the game that is one day, and it stands for its last one. */
		boolean vale(Fase f) {
			return switch (f) {
				case NIENTE -> false;
				case STAGIONE -> dal <= 1230;
				case SILVESTRO -> dal <= 1231;
				case PRIMO -> al >= 101;
				case FESTE -> al >= 102;
				case EPIFANIA -> al >= 106;
			};
		}
	}

	private static final Map<String, Testo> TESTI = new HashMap<>();
	private static final Testo ALTROVE = new Testo(Regola.NESSUNA, 1222, 106, 2_500, 50_000);

	static {
		for (Map.Entry<String, JsonElement> e : Dati.leggi("ordinanze").getAsJsonObject("comuni").entrySet()) {
			JsonObject o = e.getValue().getAsJsonObject();
			TESTI.put(e.getKey(), new Testo(Regola.valueOf(o.get("regola").getAsString().toUpperCase(Locale.ROOT)), giorno(o.get("dal").getAsString()), giorno(o.get("al").getAsString()),
					o.getAsJsonArray("multa").get(0).getAsLong(), o.getAsJsonArray("multa").get(1).getAsLong()));
		}
	}

	private Ordinanza() {
	}

	private static int giorno(String date) {
		return Integer.parseInt(date.substring(0, 2)) * 100 + Integer.parseInt(date.substring(3));
	}

	static Testo testo(String comune) {
		return TESTI.getOrDefault(comune, ALTROVE);
	}

	/** What holds in a town on a day; with the quiet night everywhere what bangs is out, and without the ordinance nobody forbids anything. */
	public static Regola regola(String comune, long day) {
		TrapaniConfig.NewYear c = TrapaniConfig.get().newYear;
		Fase f = SanSilvestro.di(day);
		if (c.quietNight && f != Fase.NIENTE) {
			return Regola.SCOPPI;
		}
		Testo t = testo(comune);
		return "spenta".equals(c.ordinance) || !t.vale(f) ? Regola.NESSUNA : t.regola;
	}

	/** Whether something of the shops may not be let off there and then; {@code isolato} is whether there is nobody and no house about. */
	public static boolean vieta(Prodotto p, String comune, long day, boolean isolato) {
		return p.vietato() && switch (regola(comune, day)) {
			case NESSUNA -> false;
			case SCOPPI -> true;
			case ISOLATE -> !isolato;
		};
	}

	/** The fine, in cents: the lowest the text has the first time, twice that the second, and never more than its highest. */
	public static long multa(String comune, int volta) {
		Testo t = testo(comune);
		return Math.min(t.massimo, t.minimo * Math.max(1, volta));
	}
}
