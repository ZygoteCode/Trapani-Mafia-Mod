package it.trapanimafia.provincia.impresa;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The shape of an enterprise (phase 25 [IT-34]) with its numbers from {@code data/trapani_mafia/impresa/regole.json}: what it takes to open it, whether who owns it answers with their own money, how much the
 * bank trusts it. Pure.
 */
public enum Forma {
	INDIVIDUALE, SRLS, SRL, COOPERATIVA;

	/** The file with all the numbers, read once. */
	static final class Dati {
		static final JsonObject TUTTI;

		static {
			try (Reader r = new InputStreamReader(java.util.Objects.requireNonNull(Forma.class.getResourceAsStream("/data/trapani_mafia/impresa/regole.json"), "impresa/regole.json"), StandardCharsets.UTF_8)) {
				TUTTI = JsonParser.parseReader(r).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException("unreadable data: impresa/regole.json", e);
			}
		}
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Forma di(String id) {
		for (Forma f : values()) {
			if (f.id().equals(id)) {
				return f;
			}
		}
		return null;
	}

	private JsonObject dati() {
		return Dati.TUTTI.getAsJsonObject("forme").getAsJsonObject(id());
	}

	private double mio(String name) {
		return dati().getAsJsonObject(name).get("valore").getAsDouble();
	}

	/** In cents, as all the money below. */
	public long capitale() {
		return Math.round(mio("capitale") * 100);
	}

	public long apertura() {
		return Math.round(mio("apertura") * 100);
	}

	public long alGiorno() {
		return Math.round(mio("al_giorno") * 100);
	}

	public double credito() {
		return mio("credito");
	}

	public boolean limitata() {
		return dati().get("limitata").getAsBoolean();
	}

	public static double numero(String name) {
		return Dati.TUTTI.getAsJsonObject("conti").getAsJsonObject(name).get("valore").getAsDouble();
	}

	public static long cents(String name) {
		return Math.round(numero(name) * 100);
	}
}
