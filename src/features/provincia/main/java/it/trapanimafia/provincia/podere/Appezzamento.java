package it.trapanimafia.provincia.podere;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A bare piece of land at the edge of a town, for who wants to plant (phase 25 [IT-9, IT-16]): twenty-four metres by eighteen, level or almost, with nothing on it and a way that goes by. Looked for once on
 * the map (FruttetoTest with TRAPANI_FRUTTETI=1) and kept as data. Also on the islands.
 *
 * @param x the corner to the north and west; {@code cx} where its board is, on the side of the road
 */
public record Appezzamento(String comune, int numero, int x, int z, int cx, int cz) {
	/** How many there are in a town, at the most. */
	public static final int QUANTI = 3;
	private static final List<Appezzamento> TUTTI = read();
	private static final Map<String, Appezzamento> PER_ID = TUTTI.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(Appezzamento::id, a -> a));

	public String id() {
		return comune + "/" + numero;
	}

	public static List<Appezzamento> tutti() {
		return TUTTI;
	}

	public static Appezzamento di(String id) {
		return PER_ID.get(id);
	}

	public static List<Appezzamento> del(String town) {
		return TUTTI.stream().filter(a -> a.comune.equals(town)).toList();
	}

	/** What it costs in the year of a day: as the citrus land of the town goes. */
	public long prezzo(long day) {
		return Math.round(Tabella.cents("frutteto.prezzo") * PrezzoTerra.indice(Coltura.AGRUMI, comune, day) / 1_000) * 1_000;
	}

	public boolean dentro(int bx, int bz) {
		return bx >= x && bx < x + Frutteto.LARGO && bz >= z && bz < z + Frutteto.LUNGO;
	}

	private static List<Appezzamento> read() {
		try (var in = Appezzamento.class.getResourceAsStream("/data/trapani_mafia/podere/appezzamenti.json")) {
			List<Appezzamento> out = new ArrayList<>();
			if (in == null) {
				return out;
			}
			try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				for (var town : JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
					int n = 0;
					for (JsonElement e : town.getValue().getAsJsonArray()) {
						JsonArray a = e.getAsJsonArray();
						out.add(new Appezzamento(town.getKey(), n++, a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()));
					}
				}
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: podere/appezzamenti.json", e);
		}
	}

	// ------------------------------------------------------------------ looking for them

	/** The pieces round the middle of a town, the nearest first, out of the houses and not on what others have. @param taken corners and sizes that are of others already: x, z, how far from them */
	static List<Appezzamento> trova(Comuni.Profilo c, int mx, int mz, List<int[]> taken) {
		List<Appezzamento> out = new ArrayList<>();
		for (int slope = 3; slope <= 9 && out.isEmpty(); slope += 3) { // a hill town has only steeper ones
			cerca(c, mx, mz, taken, slope, out);
		}
		return out;
	}

	private static void cerca(Comuni.Profilo c, int mx, int mz, List<int[]> taken, int slope, List<Appezzamento> out) {
		for (int r = 180; r <= 4_200 && out.size() < QUANTI; r += 22) {
			int steps = Math.max(12, r / 14);
			for (int k = 0; k < steps && out.size() < QUANTI; k++) {
				double a = k * Math.PI * 2 / steps;
				int x = mx + (int) Math.round(Math.cos(a) * r), z = mz + (int) Math.round(Math.sin(a) * r);
				Comuni.Profilo here = Comuni.at(x + 12, z + 9);
				if (here == null || !here.id().equals(c.id()) || taken.stream().anyMatch(t -> Math.hypot(t[0] - x - 12, t[1] - z - 9) < t[2]) || out.stream().anyMatch(o -> Math.hypot(o.x - x, o.z - z) < 60)) {
					continue;
				}
				int[] gate = buono(x, z, slope);
				if (gate != null) {
					out.add(new Appezzamento(c.id(), out.size(), x, z, gate[0], gate[1]));
				}
			}
		}
	}

	/** Whether a piece can be there. @return where its board goes, on the side of the nearest way; null when it cannot */
	private static int[] buono(int x, int z, int slope) {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data == null) {
			return null;
		}
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int dx = 0; dx <= Frutteto.LARGO; dx += 6) {
			for (int dz = 0; dz <= Frutteto.LUNGO; dz += 6) {
				int y = CityTerrain.groundY(x + dx, z + dz);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		if (high - low > slope) {
			return null;
		}
		var index = data.index();
		int x1 = x + Frutteto.LARGO, z1 = z + Frutteto.LUNGO;
		if (index.buildings(x - 3, z - 3, x1 + 3, z1 + 3).length > 0 || index.barriers(x - 1, z - 1, x1 + 1, z1 + 1).length > 0) {
			return null;
		}
		for (int k : index.areas(x - 1, z - 1, x1 + 1, z1 + 1)) { // nothing else grows there, nothing is paved, no water
			Area a = data.data().areas().get(k);
			AreaKind kind = a.kind();
			if (kind != AreaKind.GRASS && kind != AreaKind.MEADOW && kind != AreaKind.SCRUB && kind != AreaKind.FARMLAND && kind != AreaKind.RESIDENTIAL) {
				return null;
			}
		}
		double best = 90;
		int[] gate = null;
		for (int[] side : new int[][] {{x + Frutteto.LARGO / 2, z - 2}, {x + Frutteto.LARGO / 2, z1 + 1}, {x - 2, z + Frutteto.LUNGO / 2}, {x1 + 1, z + Frutteto.LUNGO / 2}}) {
			for (int k : index.roads(side[0] - 90, side[1] - 90, side[0] + 90, side[1] + 90)) {
				var road = data.data().roads().get(k);
				double off = road.line().distance(side[0] * 10, side[1] * 10) / 10 - road.widthDm() / 20.0;
				if (off < 2) { // a way goes through it, or along its edge
					return null;
				}
				if (off < best) {
					best = off;
					gate = side;
				}
			}
		}
		if (gate == null || !CityTerrain.land(data, x, z) || !CityTerrain.land(data, x1, z1)) {
			return null;
		}
		for (int k : index.roads(x - 2, z - 2, x1 + 2, z1 + 2)) {
			var road = data.data().roads().get(k);
			for (int dx = 0; dx <= Frutteto.LARGO; dx += 4) {
				for (int dz = 0; dz <= Frutteto.LUNGO; dz += 3) {
					if (road.line().distance((x + dx) * 10, (z + dz) * 10) < 25 + road.widthDm() / 2.0) {
						return null;
					}
				}
			}
		}
		return gate;
	}
}
