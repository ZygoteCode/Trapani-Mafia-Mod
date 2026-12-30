package it.trapanimafia.justice;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Orari;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.util.Util;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The real seats of the institutions in Trapani (phase 13 [9, 10]), from {@code data/trapani_mafia/istituzioni/sedi.json}: the name, the address the offices
 * publish, the point or the building of the map, the offices inside, the roles that work there, the sources. Who holds a role goes to its seat in the hours
 * of the office or of the shift, always the same corner of it; the summons name the address. The section of the DIA has no seat on the map: its present
 * address is not confirmed, and the game does not make one up.
 */
final class Sedi {
	static final String FILE = "/data/trapani_mafia/istituzioni/sedi.json";
	/** The hours of a shift: every day. Those of an office are the ones of the courthouse in the guide (Orari). */
	static final double SHIFT_FROM = 7, SHIFT_TO = 19;

	/**
	 * A seat: where the map has it (a point or a building of OpenStreetMap, negative for a relation; or a door), its branch office if it has one (the
	 * Prefettura in via Salvo), and who works there.
	 */
	record Sede(String id, String name, String address, long osm, int[] door, long branch, String branchAddress, String reportsTo, List<String> offices,
				List<String> roles, boolean shift, List<String> sources) {
		/** Whether the map has the seat. */
		boolean mapped() {
			return osm != 0 || door != null;
		}
	}

	private static final List<Sede> ALL = load();

	private Sedi() {
	}

	private static List<Sede> load() {
		List<Sede> out = new ArrayList<>();
		try (var in = Sedi.class.getResourceAsStream(FILE)) {
			if (in == null) {
				return out;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : root.getAsJsonArray("sedi")) {
				JsonObject s = e.getAsJsonObject();
				int[] door = null;
				if (s.has("porta")) {
					door = new int[] {s.getAsJsonArray("porta").get(0).getAsInt(), s.getAsJsonArray("porta").get(1).getAsInt()};
				}
				JsonObject branch = s.has("distaccata") ? s.getAsJsonObject("distaccata") : null;
				out.add(new Sede(s.get("id").getAsString(), s.get("nome").getAsString(), s.get("indirizzo").getAsString(), s.get("osm").getAsLong(), door,
						branch == null ? 0 : branch.get("osm").getAsLong(), branch == null ? "" : branch.get("indirizzo").getAsString(),
						s.has("dipende") ? s.get("dipende").getAsString() : "", strings(s, "uffici"), strings(s, "ruoli"), "turno".equals(s.get("orario").getAsString()),
						strings(s, "fonti")));
			}
		} catch (Exception e) {
			return List.of();
		}
		return List.copyOf(out);
	}

	private static List<String> strings(JsonObject o, String key) {
		List<String> out = new ArrayList<>();
		if (o.has(key)) {
			o.getAsJsonArray(key).forEach(v -> out.add(v.getAsString()));
		}
		return List.copyOf(out);
	}

	static List<Sede> all() {
		return ALL;
	}

	static Sede of(String id) {
		for (Sede s : ALL) {
			if (s.id().equals(id)) {
				return s;
			}
		}
		return null;
	}

	/** The seat where a role works, or null. */
	static Sede ofRole(String role) {
		for (Sede s : ALL) {
			if (role != null && s.roles().contains(role)) {
				return s;
			}
		}
		return null;
	}

	/** Whether a seat is at work at an hour of a day: a shift from seven to seven every day, an office in the hours of the courthouse. Pure. */
	static boolean open(Sede s, long day, double hour) {
		if (s.shift()) {
			return hour >= SHIFT_FROM && hour < SHIFT_TO;
		}
		double[] h = Orari.of(PoiKind.COURTHOUSE, day);
		for (int k = 0; k + 1 < h.length; k += 2) {
			if (hour >= h[k] && hour < h[k + 1]) {
				return true;
			}
		}
		return false;
	}

	/** Where a seat is on the map: its point, else the first door of its building, else the door of the data; null when the map does not have it. */
	static int[] where(CityRepository.Loaded city, Sede s) {
		if (s.door() != null) {
			return s.door().clone();
		}
		if (city == null || s.osm() == 0) {
			return null;
		}
		for (Poi p : city.data().pois()) {
			if (p.osmRef() == s.osm()) {
				return new int[] {p.blockX(), p.blockZ()};
			}
		}
		for (Building b : city.data().buildings()) {
			if (b.osmRef() == s.osm() && b.ingresso() != null) {
				return new int[] {b.ingresso().doorX(), b.ingresso().doorZ()};
			}
		}
		return null;
	}

	/** The name and the address together, as a summons writes them: «Palazzo di Giustizia, Via XXX Gennaio». */
	static String address(String place, Sede s) {
		if (s == null || s.address().isEmpty()) {
			return place;
		}
		String street = s.address().contains(",") ? s.address().substring(0, s.address().indexOf(',')) : s.address();
		return place == null || place.isEmpty() ? s.address() : place + ", " + street;
	}

	/** Who holds a role goes to its seat while it is at work: the first ones to the places there are inside, the bench of the courtroom, the desks; the others each to a corner of their own a few blocks from its point. */
	static Programme.Duty duty(Resident r, String role, long day, double hour) {
		Sede s = ofRole(role);
		if (s == null || !s.mapped() || !open(s, day, hour) || s.branch() != 0 && r.work().poiRef() == s.branch()) {
			return null; // who works at the branch office is at work there already
		}
		int[] at = where(CityRepository.get(), s);
		if (at == null) {
			return null;
		}
		Premises.Place inside = Premises.at(at[0], at[1], Util.backgroundExecutor());
		if (inside == null || Ruoli.prima(r.id(), role, s) < inside.posts().size()) {
			return new Programme.Duty(Activity.WORK, at[0], at[1]); // the people of a place are known by its point (phase 33): beside it the judges stood among the benches of the public
		}
		long h = r.id().getLeastSignificantBits();
		return new Programme.Duty(Activity.WORK, at[0] + (int) Math.floorMod(h, 5L) - 2, at[1] + (int) Math.floorMod(h >>> 8, 3L) + 1);
	}
}
