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

	/** Some recipes that another part of the game brings, and when they are in the book: where that part is switched off they are not there (phase 29 [AR-26]). */
	private record Altre(String file, java.util.function.BooleanSupplier quando) {
	}

	private static final List<Altre> ALTRE = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final java.util.Map<String, List<Ricetta>> LETTE = new java.util.concurrent.ConcurrentHashMap<>();

	public static void aggiungi(String file, java.util.function.BooleanSupplier when) {
		ALTRE.add(new Altre(file, when));
	}

	/** The recipes, in the order of the book. */
	public static List<Ricetta> all() {
		List<Ricetta> out = new ArrayList<>(base());
		for (Altre a : ALTRE) {
			if (a.quando.getAsBoolean()) {
				out.addAll(LETTE.computeIfAbsent(a.file, Ricetta::leggi));
			}
		}
		return out;
	}

	private static synchronized List<Ricetta> base() {
		if (all == null) {
			all = leggi("ricette");
		}
		return all;
	}

	private static List<Ricetta> leggi(String file) {
		try (InputStream in = Ricetta.class.getResourceAsStream("/data/trapani_mafia/cucina/" + file + ".json")) {
			if (in == null) {
				throw new IllegalStateException("the recipes are missing: " + file);
			}
			List<Ricetta> out = new ArrayList<>();
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
				JsonObject r = e.getAsJsonObject();
				List<Serve> needs = new ArrayList<>();
				r.getAsJsonObject("needs").entrySet().forEach(n -> needs.add(new Serve(List.of(n.getKey().split("\\|")), n.getValue().getAsInt())));
				out.add(new Ricetta(r.get("id").getAsString(), r.get("station").getAsString(), r.get("seconds").getAsInt() * 20, List.copyOf(needs), r.get("gives").getAsString(), r.get("many").getAsInt()));
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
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
