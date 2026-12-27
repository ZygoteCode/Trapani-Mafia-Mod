package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A hospital of the province (phase 27 [OS-6, OS-14, OS-15, OS-16]): its name as the Region writes it, the buildings the map has, its doors. The wards are those the health
 * service of Trapani writes on its pages; which trouble is taken where is of the game, built upon them ({@code sanita/presidi.json}).
 *
 * @param edifici  the outlines of the map, by their numbers
 * @param x, z     about its middle
 * @param ps       the door of the emergency department: its column, the way out (0 north, 1 east, 2 south, 3 west), how deep a canopy may be before it; {@code ingresso} that of who comes to visit
 * @param reti     what can be looked after there; {@code reparti} the wards one may lie in
 * @param pte      whether the emergencies are for a territorial post and not for an emergency department: whoever is in danger is taken elsewhere
 */
public record Presidio(String id, String comune, String nome, String breve, List<Long> edifici, int x, int z, int[] ps, int[] ingresso, Set<String> reti, List<String> reparti, boolean isola, boolean pte) {
	/** The greatest of the province, that of the city. */
	public static final String TRAPANI = "sant_antonio_abate", MARSALA = "paolo_borsellino";

	private static List<Presidio> all;

	private static int[] porta(JsonArray a) {
		return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()};
	}

	public static synchronized List<Presidio> tutti() {
		if (all == null) {
			List<Presidio> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("presidi").getAsJsonArray("presidi")) {
				JsonObject o = e.getAsJsonObject();
				List<Long> buildings = new ArrayList<>();
				o.getAsJsonArray("edifici").forEach(b -> buildings.add(b.getAsLong()));
				Set<String> nets = new HashSet<>();
				o.getAsJsonArray("reti").forEach(n -> nets.add(n.getAsString()));
				List<String> wards = new ArrayList<>();
				o.getAsJsonArray("reparti").forEach(n -> wards.add(n.getAsString()));
				out.add(new Presidio(o.get("id").getAsString(), o.get("comune").getAsString(), o.get("nome").getAsString(), o.get("breve").getAsString(), List.copyOf(buildings), o.get("x").getAsInt(), o.get("z").getAsInt(),
						porta(o.getAsJsonArray("ps")), porta(o.getAsJsonArray("ingresso")), Set.copyOf(nets), List.copyOf(wards), o.get("isola").getAsBoolean(), o.has("pte") && o.get("pte").getAsBoolean()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	/** The one with a name, or null. */
	public static Presidio di(String id) {
		return tutti().stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	/** The day on which somebody has last read the wards on the pages of the health service: «27/12/2026». */
	public static String visto() {
		String[] d = Dati.leggi("presidi").get("reparti_visti").getAsString().split("-");
		return d[2] + "/" + d[1] + "/" + d[0];
	}

	/** The words for a ward as it is called here. */
	public String chiave(String ward) {
		return "trapani_mafia.reparto." + (pte && ward.equals("pronto") ? "pte" : ward);
	}

	public double km(double px, double pz) {
		return Math.hypot(px - x, pz - z) / 1000;
	}

	/** The nearest one with something, as the crow flies; the others of the same island first. */
	public static Presidio vicino(double x, double z, String rete) {
		Presidio best = tutti().stream().filter(p -> p.isola && p.km(x, z) < 20).findFirst().orElse(null);
		if (best != null) {
			return best;
		}
		for (Presidio p : tutti()) {
			if (p.reti.contains(rete) && !p.isola && (best == null || p.km(x, z) < best.km(x, z))) {
				best = p;
			}
		}
		return best;
	}

	/** The one a place is at, within so many blocks of its buildings; or null. */
	public static Presidio presso(double x, double z, double within) {
		for (Presidio p : tutti()) {
			if (Math.hypot(p.x - x, p.z - z) < within + 70) {
				return p;
			}
		}
		return null;
	}
}
