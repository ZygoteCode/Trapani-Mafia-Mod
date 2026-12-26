package it.trapanimafia.armi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The catalogue of the module (phase 29 [AR-2, AR-7]): two things to shoot at paper with, one with two barrels for the country and the clays, one that only stays in the holster of who is on duty; the boxes with their count, the magazine. Every
 * figure is of the game and is in {@code armi/catalogo.json}. Pure.
 */
public final class Catalogo {
	public enum Famiglia {
		TIRO, CACCIA, SERVIZIO
	}

	/** Where one may take aim with it. */
	public enum Dove {
		POLIGONO, PIATTELLI, CACCIA
	}

	/**
	 * One of them.
	 *
	 * @param colpi      how many it holds; {@code caricatore} whether by a magazine
	 * @param ricarica   how many ticks to load it, {@code pausa} between one shot and the next
	 * @param rinculo    how much the view jumps, in degrees; {@code respiro} how much the breath moves it, against the training piece of phase 28
	 * @param raggio     how far it reaches, in blocks; {@code rosa} how wide what comes out of it opens, in degrees, 0 a single hole
	 * @param danno      what it does to game, and to nothing else
	 * @param vista      what one sees from top to bottom when one aims, of what one would see without
	 * @param licenze    the documents one of which is needed to buy it
	 */
	public record Arma(String id, Famiglia famiglia, int colpi, boolean caricatore, int ricarica, int pausa, double rinculo, double raggio, double rosa, int danno, String scatola, float vista, double respiro, long prezzo, List<Documento> licenze, List<Dove> dove) {
		public boolean inVendita() {
			return prezzo > 0;
		}

		public String key() {
			return "item.trapani_mafia." + id;
		}
	}

	/** A box: how many are in it, its price, how many of them one may carry. */
	public record Scatola(String id, int colpi, long prezzo, int tetto) {
	}

	private static final Map<String, Arma> ARMI = new LinkedHashMap<>();
	private static final Map<String, Scatola> SCATOLE = new LinkedHashMap<>();
	/** How many a magazine holds, and its price. */
	public static final int CARICATORE;
	public static final long PREZZO_CARICATORE;

	static {
		JsonObject o;
		try (InputStream in = Catalogo.class.getResourceAsStream("/data/trapani_mafia/armi/catalogo.json")) {
			o = JsonParser.parseReader(new InputStreamReader(java.util.Objects.requireNonNull(in, "armi/catalogo.json"), StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		for (JsonElement e : o.getAsJsonArray("armi")) {
			JsonObject a = e.getAsJsonObject();
			List<Documento> papers = new ArrayList<>();
			nomi(a, "licenze").forEach(n -> papers.add(Documento.di(n)));
			List<Dove> where = new ArrayList<>();
			nomi(a, "dove").forEach(n -> where.add(Dove.valueOf(n.toUpperCase(java.util.Locale.ROOT))));
			Arma one = new Arma(a.get("id").getAsString(), Famiglia.valueOf(a.get("famiglia").getAsString().toUpperCase(java.util.Locale.ROOT)), a.get("colpi").getAsInt(), a.get("caricatore").getAsBoolean(), a.get("ricarica").getAsInt(), a.get("pausa").getAsInt(),
					a.get("rinculo").getAsDouble(), a.get("raggio").getAsDouble(), a.get("rosa").getAsDouble(), a.get("danno").getAsInt(), a.get("scatola").getAsString(), a.get("vista").getAsFloat(), a.get("respiro").getAsDouble(), a.get("prezzo").getAsLong(), List.copyOf(papers), List.copyOf(where));
			ARMI.put(one.id, one);
		}
		for (JsonElement e : o.getAsJsonArray("scatole")) {
			JsonObject b = e.getAsJsonObject();
			SCATOLE.put(b.get("id").getAsString(), new Scatola(b.get("id").getAsString(), b.get("colpi").getAsInt(), b.get("prezzo").getAsLong(), b.get("tetto").getAsInt()));
		}
		CARICATORE = o.getAsJsonObject("caricatore").get("colpi").getAsInt();
		PREZZO_CARICATORE = o.getAsJsonObject("caricatore").get("prezzo").getAsLong();
	}

	private Catalogo() {
	}

	private static List<String> nomi(JsonObject o, String key) {
		List<String> out = new ArrayList<>();
		JsonArray a = o.getAsJsonArray(key);
		a.forEach(n -> out.add(n.getAsString()));
		return out;
	}

	public static List<Arma> tutte() {
		return List.copyOf(ARMI.values());
	}

	public static Arma arma(String id) {
		return ARMI.get(id);
	}

	public static List<Scatola> scatole() {
		return List.copyOf(SCATOLE.values());
	}

	public static Scatola scatola(String id) {
		return SCATOLE.get(id);
	}
}
