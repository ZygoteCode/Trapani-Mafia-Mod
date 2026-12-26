package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.List;

/**
 * The care near home (phase 27 [OS-34…OS-38]): the hours of the family doctor, the points of the out-of-hours doctor and when they are open, where the services of the town are. Kept in
 * {@code sanita/territorio.json}. Pure.
 */
public final class Territorio {
	/** A point of the out-of-hours doctor: in a hospital, or in the cabin of a post of the 118; {@code estiva} those for the holidaymakers. */
	public record Punto(String id, String nome, String presidio, String cabina, boolean estiva) {
		/** Where it is, {x, z}: the door one looks for. */
		public int[] porta() {
			if (!presidio.isEmpty()) {
				return Presidio.di(presidio).ps();
			}
			Postazione p = Postazione.di(cabina);
			return new int[] {p.x(), p.z()};
		}

		public double km(double x, double z) {
			int[] at = porta();
			return Math.hypot(x - at[0], z - at[1]) / 1000;
		}
	}

	private static JsonObject dati;
	private static List<Punto> punti;

	private Territorio() {
	}

	static synchronized JsonObject di(String part) {
		if (dati == null) {
			dati = Dati.leggi("territorio");
		}
		return dati.getAsJsonObject(part);
	}

	static double zero(JsonObject of, String name) {
		return of.get(name).getAsDouble();
	}

	static double numero(String part, String name) {
		return di(part).get(name).getAsDouble();
	}

	/** Whether an hour is in one of the spans of a list: [[from, to], …]. */
	static boolean dentro(JsonArray spans, double hour) {
		for (JsonElement e : spans) {
			if (hour >= e.getAsJsonArray().get(0).getAsDouble() && hour < e.getAsJsonArray().get(1).getAsDouble()) {
				return true;
			}
		}
		return false;
	}

	/** From when to when, in words: "8:30-12:30, 16:00-19:00". */
	static String orari(JsonArray spans) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : spans) {
			out.add(Degenza.orologio(e.getAsJsonArray().get(0).getAsDouble()) + "-" + Degenza.orologio(e.getAsJsonArray().get(1).getAsDouble()));
		}
		return String.join(", ", out);
	}

	/** A day on which the offices are open. */
	public static boolean feriale(long day) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day);
	}

	/** Whether the family doctors receive: on the eve of a holiday only until the others take over. */
	public static boolean medicoRiceve(long day, double hour) {
		return feriale(day) && dentro(di("medico").getAsJsonArray("ore"), hour) && !guardiaAperta(day, hour);
	}

	/** Whether it is the season of the vaccine against the influenza. */
	public static boolean stagioneVaccino(long day) {
		int month = Tempo.mese(day);
		for (JsonElement e : di("medico").getAsJsonArray("vaccino_mesi")) {
			if (e.getAsInt() == month) {
				return true;
			}
		}
		return false;
	}

	public static synchronized List<Punto> punti() {
		if (punti == null) {
			List<Punto> out = new ArrayList<>();
			for (JsonElement e : di("guardia").getAsJsonArray("punti")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Punto(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("presidio").getAsString(), o.get("cabina").getAsString(), o.get("estiva").getAsBoolean()));
			}
			punti = List.copyOf(out);
		}
		return punti;
	}

	/** Whether the out-of-hours doctors are there: at night on working days, from the morning on the day before a holiday and on holidays, until eight of the day after. */
	public static boolean guardiaAperta(long day, double hour) {
		double until = numero("guardia", "fino");
		if (hour < until) {
			return true; // the night that began yesterday
		}
		boolean before = CityCalendar.weekday(day) == 5 || CityCalendar.holiday(day + 1);
		return hour >= numero("guardia", feriale(day) && !before ? "dalle_feriali" : "dalle_festivi");
	}

	private static boolean estate(long day) {
		int month = Tempo.mese(day);
		return month >= di("guardia").getAsJsonArray("estate").get(0).getAsInt() && month <= di("guardia").getAsJsonArray("estate").get(1).getAsInt();
	}

	/** Whether one of its points has a doctor now: those for the holidaymakers only in summer, but then also by day. */
	public static boolean aperto(Punto p, long day, double hour) {
		return p.estiva ? estate(day) && (guardiaAperta(day, hour) || hour >= 8 && hour < 20) : guardiaAperta(day, hour);
	}

	/** The nearest point with a doctor in it, or null when there is none so near. */
	public static Punto vicino(double x, double z, long day, double hour) {
		Punto best = null;
		for (Punto p : punti()) {
			if (aperto(p, day, hour) && (best == null || p.km(x, z) < best.km(x, z)) && Piazzola.isola(x, z).equals(Piazzola.isola(p.porta()[0], p.porta()[1]))) {
				best = p;
			}
		}
		return best;
	}
}
