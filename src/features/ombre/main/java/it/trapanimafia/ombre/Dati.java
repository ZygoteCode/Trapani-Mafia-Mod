package it.trapanimafia.ombre;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The figures of the module, in {@code data/trapani_mafia/ombre}; what is under {@code modulo/} comes with the second file of the mod and may not be there. Pure. */
final class Dati {
	private static final Map<String, JsonObject> LETTI = new HashMap<>();

	private Dati() {
	}

	/** A file, without its extension; null when it is not there. */
	static synchronized JsonObject cerca(String name) {
		if (!LETTI.containsKey(name)) {
			try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/ombre/" + name + ".json")) {
				LETTI.put(name, in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
			} catch (IOException e) {
				throw new IllegalStateException(name, e);
			}
		}
		return LETTI.get(name);
	}

	static JsonObject leggi(String name) {
		JsonObject o = cerca(name);
		if (o == null) {
			throw new IllegalStateException("ombre/" + name + ".json is missing");
		}
		return o;
	}
}
