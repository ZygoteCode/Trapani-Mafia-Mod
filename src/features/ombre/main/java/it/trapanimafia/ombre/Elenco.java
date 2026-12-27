package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Whom one can call (phase 30 [DD-19]), in {@code ombre/servizi.json}. A real number is shown only when somebody has looked it up on the page of who answers it, and the day on which they did is written beside it: one that
 * has not been is not here at all. Pure.
 */
final class Elenco {
	/**
	 * @param dalle from when somebody answers and {@code alle} until when, Monday to Friday; empty for one that always does
	 * @param linea whether it is one of the direct lines the national number leads to; {@code data} the day on which it was looked up, year-month-day
	 */
	record Numero(String id, String numero, String dalle, String alle, boolean linea, String data) {
		/** «27/12/2026». */
		String visto() {
			String[] d = data.split("-");
			return d[2] + "/" + d[1] + "/" + d[0];
		}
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
				var hours = o.getAsJsonArray("ore");
				out.add(new Numero(o.get("id").getAsString(), o.get("numero").getAsString(), hours == null ? "" : hours.get(0).getAsString(), hours == null ? "" : hours.get(1).getAsString(), o.has("linea") && o.get("linea").getAsBoolean(),
						o.get("data").getAsString()));
			}
		}
		return List.copyOf(out);
	}
}
