package it.trapanimafia.sanita;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The tables of the health service (phase 27), in {@code data/trapani_mafia/sanita}: each says where its numbers come from, and whether they have been checked. Read once and kept: nobody writes in them. */
final class Dati {
	private static final Map<String, JsonObject> LETTI = new ConcurrentHashMap<>();

	private Dati() {
	}

	static JsonObject leggi(String file) {
		return LETTI.computeIfAbsent(file, Dati::apri);
	}

	private static JsonObject apri(String file) {
		try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/sanita/" + file + ".json")) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
