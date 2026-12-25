package it.trapanimafia.provincia;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * The numbers of the land and of who lives on it (phase 25): all in one file, {@code data/trapani_mafia/terra/regole.json}, each with its {@code verificato}, called by their path, as
 * {@code attrezzi.vanga.prezzo}. Pure.
 */
public final class Tabella {
	private static final JsonObject TUTTA = read();

	private Tabella() {
	}

	private static JsonObject read() {
		try (Reader r = new InputStreamReader(java.util.Objects.requireNonNull(Tabella.class.getResourceAsStream("/data/trapani_mafia/terra/regole.json"), "terra/regole.json"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: terra/regole.json", e);
		}
	}

	/** A branch of it, whole. */
	public static JsonObject ramo(String path) {
		JsonObject o = TUTTA;
		for (String step : path.split("\\.")) {
			o = o.getAsJsonObject(step);
			if (o == null) {
				throw new IllegalArgumentException("terra/regole.json: no " + path);
			}
		}
		return o;
	}

	private static JsonElement valore(String path) {
		return ramo(path).get("valore");
	}

	public static double numero(String path) {
		return valore(path).getAsDouble();
	}

	public static int intero(String path) {
		return valore(path).getAsInt();
	}

	/** A sum written in euro, in cents. */
	public static long cents(String path) {
		return Math.round(numero(path) * 100);
	}

	public static String testo(String path) {
		return valore(path).getAsString();
	}

	public static int[] interi(String path) {
		var all = valore(path).getAsJsonArray();
		int[] out = new int[all.size()];
		for (int k = 0; k < out.length; k++) {
			out[k] = all.get(k).getAsInt();
		}
		return out;
	}
}
