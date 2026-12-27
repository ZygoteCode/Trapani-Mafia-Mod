package it.trapanimafia.silvestro;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** The squares where a town waits for midnight together (phase 31 [CB-17, CB-42]): which town, how the square is called, from which hour there is music, and whether the show comes from the sea. Pure. */
record Piazza(String comune, String nome, double dalle, boolean mare, int[] scelta, int[] palco) {
	static final List<Piazza> TUTTE = leggi();

	private static List<Piazza> leggi() {
		List<Piazza> out = new ArrayList<>();
		for (JsonElement e : Dati.leggi("piazze").getAsJsonArray("piazze")) {
			JsonObject o = e.getAsJsonObject();
			out.add(new Piazza(o.get("comune").getAsString(), o.get("nome").getAsString(), o.get("dalle").getAsDouble(), o.get("fuochi").getAsString().equals("mare"), o.has("x") ? new int[] {o.get("x").getAsInt(), o.get("z").getAsInt()} : null, o.has("palco") ? new int[] {o.getAsJsonArray("palco").get(0).getAsInt(), o.getAsJsonArray("palco").get(1).getAsInt(), o.getAsJsonArray("palco").get(2).getAsInt()} : null));
		}
		return List.copyOf(out);
	}

	static Piazza di(String comune) {
		return TUTTE.stream().filter(p -> p.comune.equals(comune)).findFirst().orElse(null);
	}

	/** Until which hour of the first of January they play. */
	static final double FINE = 2;

	/** Whether there is music there, {@code h} hours from midnight. */
	boolean suona(double h) {
		return h >= dalle - 24 && h < FINE && !(h > -0.21 && h < 0.02); // while one counts, and for a moment afterwards, nobody plays
	}
}
