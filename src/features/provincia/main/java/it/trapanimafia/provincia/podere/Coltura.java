package it.trapanimafia.provincia.podere;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityEnums.AreaKind;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * What grows on a farm (phase 25 [IT-9, IT-16 to IT-19]), with its numbers from {@code data/trapani_mafia/podere/terre.json}: what the land is worth, how much it gives, when it is pruned, how thirsty it
 * is. They are numbers of the game, each with its {@code verificato}. Pure.
 */
public enum Coltura {
	VITE(AreaKind.VINEYARD, "vino", "cantina"), OLIVO(AreaKind.OLIVE_GROVE, "olio", "frantoio"), AGRUMI(AreaKind.CITRUS_GROVE, "agrumi", "");

	public final AreaKind area;
	/** The chain it belongs to, and where it is taken: nowhere means that a wholesaler comes for it. */
	public final String filiera, opificio;
	/** What a hectare is worth, in cents; how many kilos it gives in a good year; the first and the last month of the pruning; how much water it drinks in a day, of a hundred; how many kilos one picks in a day. */
	public final long ettaro;
	public final int resa, potaDa, potaA, sete, aPersona;

	private static final JsonObject DATI = read();

	Coltura(AreaKind area, String chain, String works) {
		this.area = area;
		this.filiera = chain;
		this.opificio = works;
		JsonObject o = Dati.TUTTI.getAsJsonObject("colture").getAsJsonObject(name().toLowerCase(java.util.Locale.ROOT));
		ettaro = o.getAsJsonObject("ettaro_euro").get("valore").getAsLong() * 100;
		resa = o.getAsJsonObject("resa_kg_ettaro").get("valore").getAsInt();
		JsonArray p = o.getAsJsonObject("potatura_mesi").getAsJsonArray("valore");
		potaDa = p.get(0).getAsInt();
		potaA = p.get(1).getAsInt();
		sete = o.getAsJsonObject("sete").get("valore").getAsInt();
		aPersona = o.getAsJsonObject("kg_a_persona").get("valore").getAsInt();
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public static Coltura di(String id) {
		return valueOf(id.toUpperCase(java.util.Locale.ROOT));
	}

	public boolean pota(int month) {
		return month >= potaDa && month <= potaA;
	}

	/** One of the numbers that are the same for all. */
	public static double numero(String name) {
		return DATI.getAsJsonObject("conti").getAsJsonObject(name).get("valore").getAsDouble();
	}

	private static JsonObject read() {
		return Dati.TUTTI;
	}

	/** Read before the first of them is made. */
	private static final class Dati {
		static final JsonObject TUTTI;

		static {
			try (Reader r = new InputStreamReader(java.util.Objects.requireNonNull(Coltura.class.getResourceAsStream("/data/trapani_mafia/podere/terre.json"), "podere/terre.json"), StandardCharsets.UTF_8)) {
				TUTTI = JsonParser.parseReader(r).getAsJsonObject();
			} catch (IOException e) {
				throw new IllegalStateException("unreadable data: podere/terre.json", e);
			}
		}
	}
}
