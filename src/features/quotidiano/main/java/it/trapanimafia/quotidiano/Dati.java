package it.trapanimafia.quotidiano;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The figures of the everyday life of the town, in {@code data/trapani_mafia/quotidiano}: each file says when it was looked at and what of it is true and what is of the game. Pure. */
public final class Dati {
	private static final Map<String, JsonObject> LETTI = new HashMap<>();

	private Dati() {
	}

	/** A file, without its extension. */
	public static synchronized JsonObject leggi(String name) {
		return LETTI.computeIfAbsent(name, n -> {
			try (InputStream in = Dati.class.getResourceAsStream("/data/trapani_mafia/quotidiano/" + n + ".json")) {
				if (in == null) {
					throw new IllegalStateException("quotidiano/" + n + ".json is missing");
				}
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException(n, e);
			}
		});
	}

	/** Something inside a file, by the names that lead to it. */
	public static JsonElement di(String name, String... path) {
		JsonElement e = leggi(name);
		for (String p : path) {
			e = e.getAsJsonObject().get(p);
			if (e == null) {
				throw new IllegalStateException(name + ": there is no " + String.join("/", path));
			}
		}
		return e;
	}

	public static double numero(String name, String... path) {
		return di(name, path).getAsDouble();
	}

	/** A row of figures. */
	public static double[] numeri(String name, String... path) {
		JsonArray a = di(name, path).getAsJsonArray();
		double[] out = new double[a.size()];
		for (int k = 0; k < out.length; k++) {
			out[k] = a.get(k).getAsDouble();
		}
		return out;
	}

	/** The figure of a table of pairs: the second of the first pair whose first is over a number. */
	public static double fascia(double below, String name, String... path) {
		JsonArray a = di(name, path).getAsJsonArray();
		for (JsonElement e : a) {
			if (below < e.getAsJsonArray().get(0).getAsDouble()) {
				return e.getAsJsonArray().get(1).getAsDouble();
			}
		}
		return a.get(a.size() - 1).getAsJsonArray().get(1).getAsDouble();
	}

	public static int intero(String name, String... path) {
		return di(name, path).getAsInt();
	}
}
