package it.trapanimafia.realestate.compra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The areas of Trapani by the averages of the Revenue Agency (phase 21 [CI-48]): the old town and the new one to the south are the dearest, the hamlets the cheapest. The proportions between the
 * areas are the official ones, the sums are of the game. Pure.
 */
public final class Quotazioni {
	/** An area: its official letter and number, euro for a square metre, the rectangle of the mod. */
	public record Zona(String id, int euro, int x0, int z0, int x1, int z1) {
		boolean ha(double x, double z) {
			return x >= x0 && x < x1 && z >= z0 && z < z1;
		}
	}

	/** How much dearer the rents of the mod already are in the old town: it is taken off, so that the price is what the official averages say. */
	static final double STORICO = 1.4;
	private static final JsonObject DATI = leggi();
	private static final List<Zona> ZONE = zone();
	public static final int CITTA = DATI.get("citta").getAsInt(), ANNO = DATI.get("anno").getAsInt();

	private Quotazioni() {
	}

	private static JsonObject leggi() {
		try (var in = new InputStreamReader(Quotazioni.class.getResourceAsStream("/data/trapani_mafia/casa/quotazioni.json"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<Zona> zone() {
		List<Zona> out = new ArrayList<>();
		for (JsonElement e : DATI.getAsJsonArray("zone")) {
			JsonObject o = e.getAsJsonObject();
			JsonArray r = o.getAsJsonArray("dove");
			out.add(new Zona(o.get("id").getAsString(), o.get("euro").getAsInt(), r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsInt(), r.get(3).getAsInt()));
		}
		return List.copyOf(out);
	}

	/** The area of a place of the comune of Trapani. */
	public static Zona zona(double x, double z) {
		return ZONE.stream().filter(q -> q.ha(x, z)).findFirst().orElse(ZONE.getLast());
	}

	/** What a home costs there against the average of the city. */
	public static double prezzo(double x, double z) {
		Zona q = zona(x, z);
		return q.euro / (double) CITTA / (q.id.equals("B1") ? STORICO : 1);
	}

	/** The average of a part of the province against that of the city, or 0 where it has none. */
	public static double macroarea(String id) {
		JsonObject all = DATI.getAsJsonObject("macroaree");
		return all.has(id) ? all.get(id).getAsInt() / (double) all.get("trapani").getAsInt() : 0;
	}
}
