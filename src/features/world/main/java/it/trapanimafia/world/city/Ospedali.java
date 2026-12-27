package it.trapanimafia.world.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The hospitals of the province (phase 27 [OS-14, OS-15, OS-16]): the map cuts them in lots, takes them for blocks of flats and knows little of their storeys; here each main body is one house again,
 * with its door, that of its emergency room, its storeys and what is on each of them. The outlines are those of the map, the plans inside are invented. Pure.
 */
public final class Ospedali {
	/**
	 * One building of a hospital.
	 *
	 * @param presidio the hospital it belongs to
	 * @param porta    the column of the main door {x, z}
	 * @param pronto   that of the emergency room, null where it is in another building
	 * @param piani    from the ground up, what is on each storey
	 * @param senza    the rooms its wards do without, though the same wards have them elsewhere: a stroke unit, a delivery room
	 * @param diurni   the wards one goes to by day and where nobody sleeps
	 */
	public record Corpo(long ref, String presidio, int livelli, int altezza, int[] porta, int[] pronto, List<List<String>> piani, Set<String> senza, Set<String> diurni) {
		/** What is on a storey. */
		public List<String> piano(int k) {
			return k >= 0 && k < piani.size() ? piani.get(k) : List.of("ambulatori");
		}

		/** The wards of a storey: on the ground those there are beside the emergency room and the services. */
		public List<String> reparti(int k) {
			return piano(k).stream().filter(w -> !w.equals("pronto") && !w.equals("servizi")).toList();
		}

		/** The storey a ward is on, or -1. */
		public int dove(String reparto) {
			for (int k = 0; k < piani.size(); k++) {
				if (piani.get(k).contains(reparto)) {
					return k;
				}
			}
			return -1;
		}
	}

	private static volatile Map<Long, Corpo> corpi;

	private Ospedali() {
	}

	private static Map<Long, Corpo> tutti() {
		Map<Long, Corpo> known = corpi;
		if (known != null) {
			return known;
		}
		Map<Long, Corpo> out = new LinkedHashMap<>();
		try (InputStream in = Ospedali.class.getResourceAsStream("/data/trapani_mafia/city/ospedali.json")) {
			if (in != null) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("corpi")) {
					JsonObject o = e.getAsJsonObject();
					List<List<String>> floors = new ArrayList<>();
					for (JsonElement floor : o.getAsJsonArray("piani")) {
						List<String> wards = new ArrayList<>();
						floor.getAsJsonArray().forEach(w -> wards.add(w.getAsString()));
						floors.add(List.copyOf(wards));
					}
					Corpo c = new Corpo(o.get("ref").getAsLong(), o.get("presidio").getAsString(), o.get("livelli").getAsInt(), o.get("altezza").getAsInt(), punto(o, "porta"), punto(o, "pronto"), List.copyOf(floors), nomi(o, "senza"), nomi(o, "diurni"));
					out.put(c.ref, c);
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return corpi = Map.copyOf(out);
	}

	private static Set<String> nomi(JsonObject o, String key) {
		Set<String> out = new HashSet<>();
		if (o.has(key)) {
			o.getAsJsonArray(key).forEach(e -> out.add(e.getAsString()));
		}
		return Set.copyOf(out);
	}

	private static int[] punto(JsonObject o, String key) {
		JsonArray a = o.has(key) ? o.getAsJsonArray(key) : null;
		return a == null ? null : new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
	}

	/** The body a building of the map is, or null. */
	public static Corpo di(long osmRef) {
		return tutti().get(osmRef);
	}

	/** The main body of a hospital, or null. */
	public static Corpo del(String presidio) {
		for (Corpo c : tutti().values()) {
			if (c.presidio.equals(presidio)) {
				return c;
			}
		}
		return null;
	}

	public static Collection<Corpo> corpi() {
		return tutti().values();
	}

	/** Whether the door of an emergency room opens at a column. */
	public static boolean pronto(long osmRef, int x, int z) {
		Corpo c = di(osmRef);
		return c != null && c.pronto != null && c.pronto[0] == x && c.pronto[1] == z;
	}

	/** A building as it is read from the data: the main body of a hospital is one house, with its door and its storeys. */
	public static Building corregge(Building b) {
		Corpo c = di(b.osmRef());
		if (c == null) {
			return b;
		}
		Lot first = b.lots().isEmpty() ? null : b.lots().getFirst();
		Lot one = new Lot(c.porta[0] * 10 + 5, c.porta[1] * 10 + 5, c.porta[0], c.porta[1], first == null ? b.street() : first.street(), first == null ? b.houseNumber() : first.houseNumber(), 0, 1, false, c.altezza * 10);
		Epoch epoch = b.epoch() == Epoch.TWENTIETH || b.epoch() == Epoch.NINETEENTH ? b.epoch() : Epoch.POSTWAR;
		return new Building(b.osmRef(), BuildingKind.HOSPITAL, b.shape(), c.altezza, c.livelli, RoofShape.FLAT, b.heightSource(), b.name(), b.street(), b.houseNumber(), b.landmark(), b.flags(), List.of(one), epoch);
	}
}
