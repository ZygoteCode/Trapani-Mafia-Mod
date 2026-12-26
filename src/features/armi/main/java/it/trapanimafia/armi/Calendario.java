package it.trapanimafia.armi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The hunting calendar (phase 29 [AR-22, AR-24]): from which day of the cycle to which each species is open, how many a day and in a season, by district. The structure is that of the Region, the days are those of the game, and all of it is in
 * {@code armi/calendario.json}. Pure.
 */
final class Calendario {
	/** When a species is open and how many of it one may take: {@code stagione} 0 when nobody counts them over the season. */
	record Apertura(int dal, int al, int giorno, int stagione, double dopoAlba, double primaTramonto) {
		/** Whether a day of the cycle is inside; the season goes over the end of the year. */
		boolean dentro(int cycleDay) {
			return dal <= al ? cycleDay >= dal && cycleDay <= al : cycleDay >= dal || cycleDay <= al;
		}
	}

	private static final Map<String, Apertura> SPECIE = new LinkedHashMap<>();
	private static final Map<String, Map<String, Apertura>> PER_AMBITO = new HashMap<>();
	/** The whole season, as days of the cycle; how many in all in a day. */
	static final int DAL, AL, CAPI;

	static {
		JsonObject c = Dati.leggi("calendario");
		DAL = c.get("dal").getAsInt();
		AL = c.get("al").getAsInt();
		CAPI = c.get("capi_al_giorno").getAsInt();
		for (JsonElement e : c.getAsJsonArray("specie")) {
			JsonObject o = e.getAsJsonObject();
			String id = o.get("id").getAsString();
			Apertura all = apertura(o);
			SPECIE.put(id, all);
			if (o.has("atc")) {
				o.getAsJsonObject("atc").entrySet().forEach(a -> PER_AMBITO.computeIfAbsent(a.getKey(), k -> new HashMap<>()).put(id, apertura(a.getValue().getAsJsonObject())));
			}
		}
	}

	private Calendario() {
	}

	private static Apertura apertura(JsonObject o) {
		return new Apertura(o.get("dal").getAsInt(), o.get("al").getAsInt(), o.get("giorno").getAsInt(), o.get("stagione").getAsInt(), o.has("dopo_l_alba") ? o.get("dopo_l_alba").getAsDouble() : -1, o.has("prima_del_tramonto") ? o.get("prima_del_tramonto").getAsDouble() : 0);
	}

	/** The species that may be hunted, in the order of the file. */
	static List<String> specie() {
		return List.copyOf(SPECIE.keySet());
	}

	/** When a species is open in the province at large; null when it never is. */
	static Apertura di(String species) {
		return SPECIE.get(species);
	}

	/** The same in a district. */
	static Apertura di(String species, String district) {
		return PER_AMBITO.getOrDefault(district, Map.of()).getOrDefault(species, SPECIE.get(species));
	}

	/** Whether a day is inside the season. */
	static boolean stagione(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= DAL || c <= AL;
	}

	/** The month a day of the cycle stands for, from 1. */
	static int mese(int cycleDay) {
		return Tempo.mese(cycleDay);
	}
}
