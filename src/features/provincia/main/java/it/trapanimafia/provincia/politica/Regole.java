package it.trapanimafia.provincia.politica;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * The rules of the elections (phase 24 [PE-1]), from {@code data/trapani_mafia/politica/regole.json}: the law of Sicily changes often and its sources do not agree, so that no number of it is written in
 * the code. Pure.
 */
public record Regole(int soglia, int deposito, int campagna, int silenzio, int[][] firme, int[][] tetto, int visite, int comizi, int promesse, long multa, int mandati, long affissione) {
	private static final Regole NOW = read();

	public static Regole get() {
		return NOW;
	}

	private static Regole read() {
		try (InputStream in = Regole.class.getResourceAsStream("/data/trapani_mafia/politica/regole.json"); Reader r = new InputStreamReader(java.util.Objects.requireNonNull(in, "politica/regole.json"), StandardCharsets.UTF_8)) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject(), days = o.getAsJsonObject("giorni");
			return new Regole(o.getAsJsonObject("soglia_primo_turno").get("millesimi").getAsInt(), days.get("deposito").getAsInt(), days.get("campagna").getAsInt(), days.get("silenzio").getAsInt(),
					steps(o.getAsJsonObject("firme")), steps(o.getAsJsonObject("tetto_di_spesa_euro")), o.get("visite_al_giorno").getAsInt(), o.get("comizi_al_massimo").getAsInt(), o.get("promesse").getAsInt(),
					o.get("multa_silenzio_euro").getAsLong() * 100, o.getAsJsonObject("mandati_di_fila").get("numero").getAsInt(),
					o.getAsJsonObject("multa_affissione").get("euro").getAsLong() * 100);
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: politica/regole.json", e);
		}
	}

	private static int[][] steps(JsonObject o) {
		JsonArray a = o.getAsJsonArray("per_abitanti");
		int[][] out = new int[a.size()][];
		for (int i = 0; i < out.length; i++) {
			out[i] = new int[] {a.get(i).getAsJsonArray().get(0).getAsInt(), a.get(i).getAsJsonArray().get(1).getAsInt()};
		}
		return out;
	}

	private static int step(int[][] steps, Comuni.Profilo c) {
		for (int[] s : steps) {
			if (c.abitanti() <= s[0]) {
				return s[1];
			}
		}
		return steps[steps.length - 1][1];
	}

	/** How many signatures a list needs in a comune. */
	public int firme(Comuni.Profilo c) {
		return step(firme, c);
	}

	/** How much a candidate may spend there, in cents. */
	public long tetto(Comuni.Profilo c) {
		return step(tetto, c) * 100L;
	}
}
