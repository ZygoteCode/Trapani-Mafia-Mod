package it.trapanimafia.provincia.orto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * A vegetable of the garden (phase 25 [IT-2]), from {@code data/trapani_mafia/orto/ortaggi.json}: in which months it is sown and in which it grows, how many days it takes, how much water it drinks in a
 * day, how many pieces it gives. Pure.
 *
 * @param seme what the seeds of a bed cost, in cents
 */
public record Ortaggio(String id, String oggetto, Set<Integer> semina, Set<Integer> cresce, int giorni, int acqua, int resa, long seme) {
	private static final List<Ortaggio> TUTTI = read();

	public static List<Ortaggio> tutti() {
		return TUTTI;
	}

	public static Ortaggio di(String id) {
		return TUTTI.stream().filter(o -> o.id.equals(id)).findFirst().orElse(null);
	}

	/** What one can sow in a month. */
	public static List<Ortaggio> semine(int month) {
		return TUTTI.stream().filter(o -> o.semina.contains(month)).toList();
	}

	private static List<Ortaggio> read() {
		try (InputStream in = Ortaggio.class.getResourceAsStream("/data/trapani_mafia/orto/ortaggi.json"); Reader r = new InputStreamReader(java.util.Objects.requireNonNull(in, "orto/ortaggi.json"), StandardCharsets.UTF_8)) {
			List<Ortaggio> out = new ArrayList<>();
			for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("ortaggi")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Ortaggio(o.get("id").getAsString(), o.get("oggetto").getAsString(), months(o.getAsJsonArray("semina")), months(o.getAsJsonArray("cresce")), o.get("giorni").getAsInt(), o.get("acqua").getAsInt(), o.get("resa").getAsInt(),
						o.get("seme_centesimi").getAsLong()));
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: orto/ortaggi.json", e);
		}
	}

	private static Set<Integer> months(JsonArray a) {
		Set<Integer> out = new TreeSet<>();
		a.forEach(m -> out.add(m.getAsInt()));
		return Set.copyOf(out);
	}
}
