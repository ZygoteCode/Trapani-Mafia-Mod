package it.trapanimafia.civic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The limited traffic zone of the old town (phase 19 [UL-26]), from {@code data/trapani_mafia/servizi/ztl.json}; pure. Inside are the streets of the old
 * town of the map but those of its border and of the harbour; it holds every day by day and on summer evenings; buses and minibuses always pass, the
 * work vehicles in the hours of loading, whoever lives inside with the residents' pass; the others get the ticket at home. The gates are where a street of
 * the zone meets one outside it.
 */
final class ZTL {
	static final String FILE = "/data/trapani_mafia/servizi/ztl.json";
	static final Set<String> OUTSIDE = new HashSet<>();
	static final List<double[]> HOURS = new ArrayList<>(), SUMMER = new ArrayList<>();
	static final Set<String> ALWAYS = new HashSet<>(), LOADING = new HashSet<>();
	static final double LOAD_FROM, LOAD_TO;
	static final long FINE;

	static {
		JsonObject root;
		try (var in = ZTL.class.getResourceAsStream(FILE)) {
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException("ztl.json", e);
		}
		root.getAsJsonArray("fuori").forEach(s -> OUTSIDE.add(s.getAsString()));
		for (JsonElement e : root.getAsJsonArray("orari")) {
			HOURS.add(new double[] {e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble()});
		}
		for (JsonElement e : root.getAsJsonArray("estate")) {
			SUMMER.add(new double[] {e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble()});
		}
		root.getAsJsonArray("sempre").forEach(s -> ALWAYS.add(s.getAsString()));
		JsonObject load = root.getAsJsonObject("scarico");
		load.getAsJsonArray("veicoli").forEach(s -> LOADING.add(s.getAsString()));
		LOAD_FROM = load.get("dalle").getAsDouble();
		LOAD_TO = load.get("alle").getAsDouble();
		FINE = root.get("multa").getAsLong();
	}

	private ZTL() {
	}

	/** Whether a street (its flags and name) is inside the zone. */
	static boolean inside(int flags, String name) {
		return (flags & CityEnums.FLAG_HISTORIC_CENTRE) != 0 && (name == null || !OUTSIDE.contains(name));
	}

	/** Whether the zone holds at an hour of a day: by day always, on summer evenings too. */
	static boolean active(long day, double hour) {
		for (double[] h : HOURS) {
			if (hour >= h[0] && hour < h[1]) {
				return true;
			}
		}
		// the evening hours of the summer hold all the year with the traffic plan that wants it (phase 19 [UL-46])
		if (DailyEvents.bathing(day) || PianoComune.has(PianoTraffico.Misura.ZTL_SERA)) {
			for (double[] h : SUMMER) {
				if (hour >= h[0] && hour < h[1]) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether a kind of vehicle may enter at an hour, for who lives inside or not. */
	static boolean allowed(String kind, boolean resident, double hour) {
		return resident || ALWAYS.contains(kind) || LOADING.contains(kind) && hour >= LOAD_FROM && hour < LOAD_TO;
	}

	/** The gates of the zone: where a street of it meets a street outside it, one point each, in blocks. */
	static List<int[]> gates(CityData data) {
		Map<Long, int[]> ends = new HashMap<>(); // for each end of a street: how many streets inside, how many outside
		for (Road r : data.roads()) {
			if (!r.kind().carriesCars()) {
				continue;
			}
			String name = r.name() < 0 ? null : data.string(r.name());
			boolean in = inside(r.flags(), name);
			Polyline2 l = r.line();
			for (int i : new int[] {0, l.size() - 1}) {
				long key = (long) Math.round(l.x(i) / 10.0) << 32 | (Math.round(l.z(i) / 10.0) & 0xFFFFFFFFL);
				ends.computeIfAbsent(key, k -> new int[2])[in ? 0 : 1]++;
			}
		}
		List<int[]> out = new ArrayList<>();
		ends.forEach((k, n) -> {
			if (n[0] > 0 && n[1] > 0) {
				out.add(new int[] {(int) (k >> 32), (int) (long) k.intValue()});
			}
		});
		out.sort(java.util.Comparator.<int[]>comparingInt(g -> g[0]).thenComparingInt(g -> g[1]));
		return out;
	}
}
