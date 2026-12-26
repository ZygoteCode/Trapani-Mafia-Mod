package it.trapanimafia.sanita;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** The tables of the health service (phase 27), in {@code data/trapani_mafia/sanita}: each says where its numbers come from, and whether they have been checked. */
final class Dati {
	private Dati() {
	}

	static JsonObject leggi(String file) {
		try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/sanita/" + file + ".json")) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
