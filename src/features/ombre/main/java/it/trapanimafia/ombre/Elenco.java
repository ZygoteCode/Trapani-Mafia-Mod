package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Whom one can call and where one can go (phase 30 [DD-19]), in {@code ombre/servizi.json}. A real number is shown only when somebody has looked it up on the page of who answers it, and the day on which they did is written beside it: one that
 * has not been is not here at all. Pure.
 */
final class Elenco {
	/** @param quando the hours, as they are written on the page of who answers; {@code data} the day on which it was looked up, year-month-day */
	record Numero(String id, String numero, String data) {
		/** «27/12/2026». */
		String visto() {
			String[] d = data.split("-");
			return d[2] + "/" + d[1] + "/" + d[0];
		}
	}

	/** One of the places of the public service: the town; whether its street is known, or only guessed. */
	record Sede(String comune, String nome, int x, int z, int way, boolean verificata) {
	}

	private Elenco() {
	}

	/** Only what has been looked up. */
	static List<Numero> numeri() {
		return numeri(Dati.leggi("servizi"));
	}

	static List<Numero> numeri(JsonObject file) {
		List<Numero> out = new ArrayList<>();
		for (JsonElement e : file.getAsJsonArray("numeri")) {
			JsonObject o = e.getAsJsonObject();
			if (o.get("verificato").getAsBoolean() && o.has("data")) {
				out.add(new Numero(o.get("id").getAsString(), o.get("numero").getAsString(), o.get("data").getAsString()));
			}
		}
		return List.copyOf(out);
	}

	static List<Sede> sedi() {
		List<Sede> out = new ArrayList<>();
		for (JsonElement e : Dati.leggi("servizi").getAsJsonArray("sedi")) {
			JsonObject o = e.getAsJsonObject();
			out.add(new Sede(o.get("comune").getAsString(), o.get("nome").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("way").getAsInt(), o.get("verificato").getAsBoolean()));
		}
		return List.copyOf(out);
	}
}
