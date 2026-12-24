package it.trapanimafia.provincia.fuoco;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The woods and the reserves of the province where a great fire can break out (phase 26 [VF-12]): their names are true, what happens there is not. {@code data/trapani_mafia/pompieri/boschi.json}. Pure. */
public record Bosco(String id, String nome, String comune, int x, int z) {
	private static List<Bosco> all;

	public static synchronized List<Bosco> tutti() {
		if (all == null) {
			List<Bosco> found = new ArrayList<>();
			try (InputStream in = Bosco.class.getResourceAsStream("/data/trapani_mafia/pompieri/boschi.json")) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
					JsonArray v = e.getAsJsonArray();
					found.add(new Bosco(v.get(0).getAsString(), v.get(1).getAsString(), v.get(2).getAsString(), v.get(3).getAsInt(), v.get(4).getAsInt()));
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			all = List.copyOf(found);
		}
		return all;
	}

	public static Bosco di(String id) {
		return tutti().stream().filter(b -> b.id.equals(id)).findFirst().orElse(null);
	}
}
