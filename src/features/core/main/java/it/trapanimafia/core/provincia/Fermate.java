package it.trapanimafia.core.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where one gets off in the towns of the province (phase 20 [PV-6, PV-8, PV-9]): the stop of the coaches, the station, the quay, on the real streets
 * (data/trapani_mafia/comuni/fermate.json, tools/gen_fermate.py). With the stop of the coaches the ways of every line that touches it: how it comes in from Trapani and goes on,
 * how it comes back and goes home. Pure.
 */
public final class Fermate {
	/** With what one gets there. */
	public enum Mezzo {
		CORRIERA, TRENO, NAVE
	}

	/** The streets a coach takes in a town, as {x, z} points: {@code arriva} then {@code prosegue} on the way out from Trapani, {@code torna} then {@code rientra} on the way back. */
	public record Giri(List<double[]> arriva, List<double[]> prosegue, List<double[]> torna, List<double[]> rientra) {
	}

	/**
	 * A stop.
	 *
	 * @param comune the comune, or the island (levanzo, marettimo)
	 * @param x      where one stands
	 * @param yaw    the way to the street
	 * @param ferma  where the coach stands: {x, z, ux, uz, width of the street}; null for the trains and the boats
	 * @param giri   by the code of the line
	 */
	public record Fermata(String comune, Mezzo mezzo, String nome, int x, int z, int yaw, double[] ferma, Map<String, Giri> giri) {
	}

	private static final List<Fermata> ALL;

	static {
		List<Fermata> out = new ArrayList<>();
		for (JsonElement e : Comuni.json("fermate").getAsJsonArray("fermate")) {
			JsonObject o = e.getAsJsonObject();
			Map<String, Giri> runs = new HashMap<>();
			if (o.has("corse")) {
				for (Map.Entry<String, JsonElement> r : o.getAsJsonObject("corse").entrySet()) {
					JsonObject g = r.getValue().getAsJsonObject();
					runs.put(r.getKey(), new Giri(points(g, "arriva"), points(g, "prosegue"), points(g, "torna"), points(g, "rientra")));
				}
			}
			double[] stands = null;
			if (o.has("ferma")) {
				JsonArray a = o.getAsJsonArray("ferma");
				stands = new double[a.size()];
				for (int i = 0; i < stands.length; i++) {
					stands[i] = a.get(i).getAsDouble();
				}
			}
			out.add(new Fermata(o.get("comune").getAsString(), Mezzo.valueOf(o.get("mezzo").getAsString().toUpperCase(java.util.Locale.ROOT)), o.get("nome").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(),
					o.get("yaw").getAsInt(), stands, Map.copyOf(runs)));
		}
		ALL = List.copyOf(out);
	}

	private Fermate() {
	}

	private static List<double[]> points(JsonObject o, String key) {
		JsonArray a = o.getAsJsonArray(key);
		List<double[]> out = new ArrayList<>();
		for (int i = 0; i + 1 < a.size(); i += 2) {
			out.add(new double[] {a.get(i).getAsDouble(), a.get(i + 1).getAsDouble()});
		}
		return List.copyOf(out);
	}

	public static List<Fermata> all() {
		return ALL;
	}

	/** Where one gets off in a comune with a means of transport, or null. */
	public static Fermata of(String comune, Mezzo mezzo) {
		for (Fermata f : ALL) {
			if (f.mezzo == mezzo && f.comune.equals(comune)) {
				return f;
			}
		}
		return null;
	}

	/** The nearest stop to a place, not farther than so much; null when there is none. */
	public static Fermata near(double x, double z, double within) {
		Fermata best = null;
		double least = within;
		for (Fermata f : ALL) {
			double d = Math.hypot(f.x + 0.5 - x, f.z + 0.5 - z);
			if (d < least) {
				least = d;
				best = f;
			}
		}
		return best;
	}
}
