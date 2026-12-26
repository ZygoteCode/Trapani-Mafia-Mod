package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the helicopter of the rescues comes down (phase 27 [OS-25], [NC3-233]): behind the great hospital of the city, near the others, on every island; and the quays of the sea ambulance [OS-26]. Kept in
 * {@code sanita/piazzole.json}. Pure.
 *
 * @param way      which way the helicopter looks when it stands there: 0 north, 1 east, 2 south, 3 west
 * @param presidio the hospital it belongs to, or nothing; {@code isola} the island it is on, or nothing
 * @param notte    whether it has its lamps
 */
public record Piazzola(String id, String nome, int x, int z, int way, String presidio, String isola, boolean notte) {
	/** Half its side. */
	public static final int META = 6;

	/** A quay: where one stands, where the boat lies, a point offshore from which one sees the harbour. */
	public record Molo(String id, String nome, String isola, int[] molo, int[] mare, int[] largo) {
	}

	private static List<Piazzola> all;
	private static List<Molo> moli;

	private static int[] due(JsonArray a) {
		return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
	}

	public static synchronized List<Piazzola> tutte() {
		if (all == null) {
			List<Piazzola> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("piazzole").getAsJsonArray("piazzole")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Piazzola(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("way").getAsInt(), o.get("presidio").getAsString(), o.get("isola").getAsString(), o.get("notte").getAsBoolean()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	public static synchronized List<Molo> moli() {
		if (moli == null) {
			List<Molo> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("piazzole").getAsJsonArray("moli")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Molo(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("isola").getAsString(), due(o.getAsJsonArray("molo")), due(o.getAsJsonArray("mare")), due(o.getAsJsonArray("largo"))));
			}
			moli = List.copyOf(out);
		}
		return moli;
	}

	public static Piazzola di(String id) {
		return tutte().stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	static Molo molo(String id) {
		return moli().stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	/** That of a hospital, or null. */
	public static Piazzola del(Presidio p) {
		return tutte().stream().filter(o -> o.presidio.equals(p.id())).findFirst().orElse(null);
	}

	public double km(double px, double pz) {
		return Math.hypot(px - x, pz - z) / 1000;
	}

	/** The nearest one to a place: of the same island for who is on one. */
	public static Piazzola vicina(double x, double z, double within) {
		Piazzola best = null;
		for (Piazzola p : tutte()) {
			if (p.km(x, z) < within && (best == null || p.km(x, z) < best.km(x, z))) {
				best = p;
			}
		}
		return best;
	}

	/** On which of the small islands a place is, or nothing. */
	public static String isola(double x, double z) {
		return tutte().stream().filter(p -> !p.isola.isEmpty() && p.km(x, z) < (p.isola.equals("pantelleria") ? 14 : 6.5)).min(java.util.Comparator.comparingDouble(p -> p.km(x, z))).map(Piazzola::isola).orElse("");
	}
}
