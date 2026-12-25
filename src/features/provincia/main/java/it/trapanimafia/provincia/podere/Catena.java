package it.trapanimafia.provincia.podere;

import com.google.gson.JsonObject;
import it.trapanimafia.provincia.Tabella;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * What one makes at home of what the land has given (phase 25 [IT-25]): the almonds out of their shells, the spines off the prickly pears, jam, figs in the sun, capers in salt, the nougat of Christmas. What
 * goes in, what comes out, in which months, how many days it takes; from {@code terra/regole.json}. A rite told as a rite: no instructions. Pure.
 */
public record Catena(String id, Map<String, Integer> da, Map<String, Integer> a, int[] mesi, int giorni, String serve) {
	private static final List<Catena> TUTTE = read();

	public static List<Catena> tutte() {
		return TUTTE;
	}

	public static Catena di(String id) {
		return TUTTE.stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
	}

	private static Map<String, Integer> cose(JsonObject o) {
		Map<String, Integer> out = new LinkedHashMap<>();
		o.getAsJsonObject("valore").entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsInt()));
		return java.util.Collections.unmodifiableMap(out);
	}

	private static List<Catena> read() {
		List<Catena> out = new ArrayList<>();
		for (var e : Tabella.ramo("catena").entrySet()) {
			JsonObject o = e.getValue().getAsJsonObject();
			String k = "catena." + e.getKey();
			out.add(new Catena(e.getKey(), cose(o.getAsJsonObject("da")), cose(o.getAsJsonObject("a")), Tabella.interi(k + ".mesi"), Tabella.intero(k + ".giorni"), Tabella.testo(k + ".serve")));
		}
		return List.copyOf(out);
	}

	/** Whether it is the time of the year for it. */
	public boolean tempo(int month) {
		return mesi[0] <= mesi[1] ? month >= mesi[0] && month <= mesi[1] : month >= mesi[0] || month <= mesi[1];
	}

	/** How many times it can be done with what there is. @param has how many one has of a thing */
	public int volte(ToIntFunction<String> has) {
		return da.entrySet().stream().mapToInt(e -> has.applyAsInt(e.getKey()) / e.getValue()).min().orElse(0);
	}
}
