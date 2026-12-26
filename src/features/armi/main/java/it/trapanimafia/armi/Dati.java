package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The figures of the module, in {@code data/trapani_mafia/armi}: prices, days, hours, animals. Whoever wants other ones changes the files. Pure. */
final class Dati {
	private static final Map<String, JsonObject> LETTI = new HashMap<>();

	private Dati() {
	}

	/** A file, without its extension. */
	static synchronized JsonObject leggi(String name) {
		return LETTI.computeIfAbsent(name, n -> {
			try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/armi/" + n + ".json")) {
				if (in == null) {
					throw new IllegalStateException("armi/" + n + ".json is missing");
				}
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException(n, e);
			}
		});
	}

	/** A figure of the practices: "esame.prezzo". */
	static double numero(String path) {
		String[] p = path.split("\\.");
		return leggi("pratiche").getAsJsonObject(p[0]).get(p[1]).getAsDouble();
	}

	static long prezzo(String what) {
		return (long) numero(what + ".prezzo");
	}
}
