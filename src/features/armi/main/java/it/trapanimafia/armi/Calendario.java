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

	/** A district: its towns, whether only who lives there hunts, whether nobody does, what is shut there. */
	record Ambito(String id, List<String> comuni, int cacciatori, boolean soloResidenti, boolean chiuso, List<String> vietate) {
		String key() {
			return "trapani_mafia.armi.atc." + id;
		}
	}

	/** What there is to say of a species, on a day, at an hour, in a district: yes, or the first thing that is wrong. */
	enum Perche {
		SI, TUTELATA, SOSPESA, STAGIONE, AMBITO, SPECIE, GIORNO, ORA;

		boolean si() {
			return this == SI;
		}

		String key() {
			return "trapani_mafia.armi.caccia.perche." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The days of the week one may choose among, and how many; from how long before the sun is up to how long after it is down. */
	static final List<Integer> GIORNATE;
	static final int A_SETTIMANA;
	static final double PRIMA, DOPO;
	/** How far from houses, from roads, and how far one may not aim towards a house from. */
	static final int CASE, STRADE, VERSO_CASE;
	private static final List<Ambito> AMBITI = new java.util.ArrayList<>();
	private static final Map<String, Apertura> SPECIE = new LinkedHashMap<>();
	private static final Map<String, Map<String, Apertura>> PER_AMBITO = new HashMap<>();
	/** The whole season, as days of the cycle; how many in all in a day. */
	static final int DAL, AL, CAPI;

	static {
		JsonObject c = Dati.leggi("calendario");
		DAL = c.get("dal").getAsInt();
		AL = c.get("al").getAsInt();
		CAPI = c.get("capi_al_giorno").getAsInt();
		GIORNATE = c.getAsJsonArray("giornate").asList().stream().map(JsonElement::getAsInt).toList();
		A_SETTIMANA = c.get("a_settimana").getAsInt();
		PRIMA = c.get("ore_prima_dell_alba").getAsDouble();
		DOPO = c.get("ore_dopo_il_tramonto").getAsDouble();
		CASE = c.getAsJsonObject("distanze").get("case").getAsInt();
		STRADE = c.getAsJsonObject("distanze").get("strade").getAsInt();
		VERSO_CASE = c.getAsJsonObject("distanze").get("verso_case").getAsInt();
		for (JsonElement e : c.getAsJsonArray("atc")) {
			JsonObject o = e.getAsJsonObject();
			AMBITI.add(new Ambito(o.get("id").getAsString(), o.getAsJsonArray("comuni").asList().stream().map(JsonElement::getAsString).toList(), o.get("cacciatori").getAsInt(), o.has("solo_residenti") && o.get("solo_residenti").getAsBoolean(),
					o.has("chiuso") && o.get("chiuso").getAsBoolean(), o.has("vietate") ? o.getAsJsonArray("vietate").asList().stream().map(JsonElement::getAsString).toList() : List.of()));
		}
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

	static List<Ambito> ambiti() {
		return List.copyOf(AMBITI);
	}

	/** The district of a town, or null. */
	static Ambito ambito(String town) {
		return AMBITI.stream().filter(a -> a.comuni.contains(town)).findFirst().orElse(null);
	}

	/** When the sun is up, by month; when it is down is what the barracks go by. */
	private static final double[] ALBA = {6.9, 6.7, 6.4, 6.0, 5.8, 5.6, 5.7, 5.9, 6.2, 6.4, 6.6, 6.8};

	static double alba(long day) {
		return ALBA[Tempo.mese(day) - 1];
	}

	static double tramonto(long day) {
		return it.trapanimafia.forze.Orario.tramonto(day);
	}

	/** The hours of a day: from when to when; of a species that has its own, those. */
	static double[] ore(Apertura a, long day) {
		boolean own = a != null && a.dopoAlba >= 0;
		return new double[] {alba(day) + (own ? a.dopoAlba : -PRIMA), tramonto(day) + (own ? -a.primaTramonto : DOPO)};
	}

	/** Whether one may go hunting on a day at all: the season, the days of the week, nothing suspended. */
	static Perche giornata(long day, boolean suspended) {
		return !stagione(day) ? Perche.STAGIONE : suspended ? Perche.SOSPESA : !GIORNATE.contains(CityCalendar.weekday(day)) || CityCalendar.quiet(day) ? Perche.GIORNO : Perche.SI;
	}

	/** Whether a species may be taken there and then; {@code suspended} when a court has stopped everything. Pure. */
	static Perche consentito(String species, Ambito where, long day, double hour, boolean suspended) {
		Apertura a = where == null ? di(species) : di(species, where.id);
		if (a == null) {
			return Perche.TUTELATA;
		}
		Perche today = giornata(day, suspended);
		if (today == Perche.STAGIONE || today == Perche.SOSPESA) {
			return today;
		}
		if (where != null && where.chiuso) {
			return Perche.AMBITO;
		}
		if (where != null && where.vietate.contains(species) || !a.dentro(CityCalendar.cycleDay(day))) {
			return Perche.SPECIE;
		}
		double[] h = ore(a, day);
		return today != Perche.SI ? today : hour < h[0] || hour > h[1] ? Perche.ORA : Perche.SI;
	}

	/** The month a day of the cycle stands for, from 1. */
	static int mese(int cycleDay) {
		return Tempo.mese(cycleDay);
	}
}
