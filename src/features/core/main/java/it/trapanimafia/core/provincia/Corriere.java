package it.trapanimafia.core.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The coaches between Trapani and the towns of the province (phase 20 [PV-6]): ten lines of an invented firm, with their towns, their departures from the
 * Terminal on working days, in summer and on Sundays, their fares (data/trapani_mafia/comuni/corriere.json, tools/gen_orari_corriere.py). Inside the city they
 * are lines of the buses as the others (Linee of the world): the coach one sees come in at the Terminal is the one of this timetable. Pure.
 */
public final class Corriere {
	/** A town a line touches: in how many minutes from Trapani, how far, the fare in cents. */
	public record Tappa(String comune, int minuti, int km, int prezzo) {
	}

	/**
	 * A line.
	 *
	 * @param giro the minutes from the Terminal to the edge of the map and back: the coach that leaves at seven is the one that comes in from the towns so much later
	 */
	public record Linea(String codice, String capolinea, List<Tappa> tappe, int giro, int[] inverno, int[] estate, int[] festivo) {
		public Tappa tappa(String comune) {
			return tappe.stream().filter(t -> t.comune().equals(comune)).findFirst().orElse(null);
		}

		/** The departures from the Terminal on a day, in minutes from midnight. */
		public int[] partenze(long day) {
			return switch (tabella(day)) {
				case FESTIVO -> festivo;
				case ESTATE -> estate;
				case INVERNO -> inverno;
			};
		}
	}

	/** Which timetable is in force. */
	public enum Tabella {
		INVERNO, ESTATE, FESTIVO
	}

	/** A run between Trapani and a town: when it leaves and when it gets there, in minutes from midnight. */
	public record Corsa(Linea linea, Tappa tappa, int parte, int arriva) {
	}

	/** The name of the firm. */
	public static final String AZIENDA;
	private static final List<Linea> ALL;

	static {
		JsonObject o = Comuni.json("corriere");
		AZIENDA = o.get("azienda").getAsString();
		List<Linea> out = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("linee")) {
			JsonObject l = e.getAsJsonObject(), p = l.getAsJsonObject("partenze");
			List<Tappa> stops = new ArrayList<>();
			for (JsonElement t : l.getAsJsonArray("tappe")) {
				JsonObject s = t.getAsJsonObject();
				stops.add(new Tappa(s.get("comune").getAsString(), s.get("minuti").getAsInt(), s.get("km").getAsInt(), s.get("prezzo").getAsInt()));
			}
			out.add(new Linea(l.get("codice").getAsString(), l.get("capolinea").getAsString(), List.copyOf(stops), l.get("giro").getAsInt(), ints(p, "inverno"), ints(p, "estate"), ints(p, "festivo")));
		}
		ALL = List.copyOf(out);
	}

	private Corriere() {
	}

	private static int[] ints(JsonObject o, String key) {
		JsonArray a = o.getAsJsonArray(key);
		int[] out = new int[a.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = a.get(i).getAsInt();
		}
		return out;
	}

	public static List<Linea> all() {
		return ALL;
	}

	public static Tabella tabella(long day) {
		if (CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day)) {
			return Tabella.FESTIVO;
		}
		int doy = NameDays.dayOfYear(CityCalendar.cycleDay(day));
		return doy >= 165 && doy < 255 ? Tabella.ESTATE : Tabella.INVERNO;
	}

	/** Whether some line goes to a comune. */
	public static boolean serve(String comune) {
		return ALL.stream().anyMatch(l -> l.tappa(comune) != null);
	}

	/** The runs of a day from Trapani to a comune, the first to leave first. */
	public static List<Corsa> andata(String comune, long day) {
		List<Corsa> out = new ArrayList<>();
		for (Linea l : ALL) {
			Tappa t = l.tappa(comune);
			if (t != null) {
				for (int leaves : l.partenze(day)) {
					out.add(new Corsa(l, t, leaves, leaves + t.minuti()));
				}
			}
		}
		out.sort(Comparator.comparingInt(Corsa::parte));
		return out;
	}

	/** The runs of a day from a comune to Trapani: each gets to the Terminal with the coach of the line that comes in then. */
	public static List<Corsa> ritorno(String comune, long day) {
		List<Corsa> out = new ArrayList<>();
		for (Linea l : ALL) {
			Tappa t = l.tappa(comune);
			if (t != null) {
				for (int leaves : l.partenze(day)) {
					int in = leaves + l.giro();
					out.add(new Corsa(l, t, in - t.minuti(), in));
				}
			}
		}
		out.sort(Comparator.comparingInt(Corsa::parte));
		return out;
	}

	/** The runs of a day between two places of the same line, Trapani among them, the first to leave first; from town to town the fare goes by the kilometres between them. */
	public static List<Corsa> tra(String da, String a, long day) {
		if (da.equals("trapani") || a.equals("trapani")) {
			return da.equals(a) ? List.of() : da.equals("trapani") ? andata(a, day) : ritorno(da, day);
		}
		List<Corsa> out = new ArrayList<>();
		for (Linea l : ALL) {
			Tappa from = l.tappa(da), to = l.tappa(a);
			if (from == null || to == null || from == to) {
				continue;
			}
			boolean outward = to.minuti() > from.minuti();
			int minutes = Math.abs(to.minuti() - from.minuti()), km = Math.abs(to.km() - from.km());
			Tappa stop = new Tappa(a, minutes, km, Math.max(130, Math.round((130 + km * 8.5f) / 10) * 10));
			for (int leaves : l.partenze(day)) {
				int at = outward ? leaves + from.minuti() : leaves + l.giro() - from.minuti();
				out.add(new Corsa(l, stop, at, at + minutes));
			}
		}
		out.sort(Comparator.comparingInt(Corsa::parte));
		return out;
	}

	/** «7:05» from minutes. */
	public static String ora(int minutes) {
		int m = Math.floorMod(minutes, 24 * 60);
		return String.format(java.util.Locale.ROOT, "%d:%02d", m / 60, m % 60);
	}
}
