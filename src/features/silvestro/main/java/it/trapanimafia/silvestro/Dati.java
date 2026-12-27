package it.trapanimafia.silvestro;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The figures of the last night of the year, in {@code data/trapani_mafia/silvestro}. Pure. */
final class Dati {
	private static final Map<String, JsonObject> LETTI = new HashMap<>();

	private Dati() {
	}

	/** A file, without its extension. */
	static synchronized JsonObject leggi(String name) {
		return LETTI.computeIfAbsent(name, n -> {
			try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/silvestro/" + n + ".json")) {
				if (in == null) {
					throw new IllegalStateException("silvestro/" + n + ".json is missing");
				}
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException(n, e);
			}
		});
	}
}
