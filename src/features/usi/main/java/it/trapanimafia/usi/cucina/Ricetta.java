package it.trapanimafia.usi.cucina;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A dish of the house, from {@code data/trapani_mafia/cucina/ricette.json}: what goes in and what comes out, by the names of the things.
 *
 * @param station "fornelli" or "cuscusiera"
 * @param ticks   how long it stays on the fire
 * @param gives   what one gets
 * @param many    how many
 */
public record Ricetta(String id, String station, int ticks, List<Serve> needs, String gives, int many) {
	/** What a dish takes: one of some things (any fish is good for the broth), and how many. */
	public record Serve(List<String> things, int many) {
	}

	private static List<Ricetta> all;

	/** The recipes, in the order of the book. */
	public static synchronized List<Ricetta> all() {
		if (all == null) {
			try (InputStream in = Ricetta.class.getResourceAsStream("/data/trapani_mafia/cucina/ricette.json")) {
				if (in == null) {
					throw new IllegalStateException("the recipes are missing");
				}
				List<Ricetta> out = new ArrayList<>();
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
					JsonObject r = e.getAsJsonObject();
					List<Serve> needs = new ArrayList<>();
					r.getAsJsonObject("needs").entrySet().forEach(n -> needs.add(new Serve(List.of(n.getKey().split("\\|")), n.getValue().getAsInt())));
					out.add(new Ricetta(r.get("id").getAsString(), r.get("station").getAsString(), r.get("seconds").getAsInt() * 20, List.copyOf(needs), r.get("gives").getAsString(), r.get("many").getAsInt()));
				}
				all = List.copyOf(out);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return all;
	}

	public static List<Ricetta> at(String station) {
		return all().stream().filter(r -> r.station.equals(station)).toList();
	}

	/** The recipe of that name, or null. */
	public static Ricetta of(String id) {
		return all().stream().filter(r -> r.id.equals(id)).findFirst().orElse(null);
	}

	/** Its name is that of what it gives; how it is made has a text of its own. */
	public String storyKey() {
		return "trapani_mafia.cucina." + id;
	}
}
