package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * A post of the 118 (phase 27 [OS-4]): where an ambulance waits for its calls, two at most. Their list, with the streets, is that of the guidelines of the Region of September 2026; where the cabin stands, which ambulances have a doctor on
 * board and how often one is missing are guesses of the game ({@code sanita/postazioni.json}).
 *
 * @param sigle  the numbers of its ambulances; {@code medici} which of them are meant to have a doctor on board
 * @param x, z   the door of the cabin, and the way it looks: 0 north, 1 east, 2 south, 3 west
 * @param sosta  where the ambulance waits: x, z, yaw
 * @param asp    whether it is not in the list of the 118: the first aid of the health service on the islands
 */
public record Postazione(String id, String comune, String nome, String via, List<String> sigle, List<Boolean> medici, int x, int z, int way, double[] sosta, boolean asp) {
	private static List<Postazione> all;

	public static synchronized List<Postazione> tutte() {
		if (all == null) {
			List<Postazione> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("postazioni").getAsJsonArray("postazioni")) {
				JsonObject o = e.getAsJsonObject();
				List<String> numbers = new ArrayList<>();
				o.getAsJsonArray("sigle").forEach(s -> numbers.add(s.getAsString()));
				List<Boolean> doctors = new ArrayList<>();
				o.getAsJsonArray("medici").forEach(s -> doctors.add(s.getAsBoolean()));
				JsonArray c = o.getAsJsonArray("cabina"), s = o.getAsJsonArray("sosta");
				out.add(new Postazione(o.get("id").getAsString(), o.get("comune").getAsString(), o.get("nome").getAsString(), o.get("via").getAsString(), List.copyOf(numbers), List.copyOf(doctors), c.get(0).getAsInt(), c.get(1).getAsInt(),
						c.get(2).getAsInt(), new double[] {s.get(0).getAsDouble(), s.get(1).getAsDouble(), s.get(2).getAsDouble()}, o.get("asp").getAsBoolean()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	public static Postazione di(String id) {
		return tutte().stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	public double km(double px, double pz) {
		return Math.hypot(px - sosta[0], pz - sosta[1]) / 1000;
	}

	/** Whether the post is on an island: its ambulance goes nowhere else. */
	public boolean isola() {
		return comune.equals("favignana") || comune.equals("pantelleria");
	}

	/** Twelve hours a shift: that of the day begins at eight. */
	public static boolean notte(double hour) {
		return hour < 8 || hour >= 20;
	}

	/** The number of a shift, from the first of all. */
	static long turno(long day, double hour) {
		return day * 2 + (hour < 8 ? -1 : hour < 20 ? 0 : 1);
	}

	/** Whether an ambulance of this post that should have a doctor has none in a shift: more often in summer, when who is missing is on holiday and the towns by the sea are full. */
	public boolean declassata(int k, long day, double hour) {
		if (!medici.get(k)) {
			return false;
		}
		int month = Tempo.mese(day), often = month >= 6 && month <= 9 ? 34 : 16;
		return Math.floorMod(CityHash.mix(id.hashCode() * 131L + k * 17L + turno(day, hour) * 1_000_003L), 100) < often;
	}

	/** Whether there is a doctor on one of its ambulances now. */
	public boolean medico(int k, long day, double hour) {
		return medici.get(k) && !declassata(k, day, hour);
	}

	/** The name of one of its ambulances, for who keeps count of those that are out. */
	public String mezzo(int k) {
		return id + "/" + k;
	}
}
