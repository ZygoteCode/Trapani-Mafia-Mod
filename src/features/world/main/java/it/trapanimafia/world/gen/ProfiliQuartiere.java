package it.trapanimafia.world.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityFeatures.Building;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The looks of four quarters (phase 19 [UL-37]), on top of the epochs of phase 14: the porticoes of Cappuccinelli, the verandas of Fontanelle Sud, the
 * continuous balconies of Casa Santa, the houses of Villa Rosina grown a storey at a time. Choices of architecture and of town planning, not judgements on
 * whoever lives there. From {@code data/trapani_mafia/quartieri/profili.json}: the bounds in blocks, how many fronts or lots have each trait; to be checked
 * on the photographs. Pure.
 */
public final class ProfiliQuartiere {
	static final String FILE = "/data/trapani_mafia/quartieri/profili.json";

	public enum Tratto {
		PORTICI, VERANDE, BALCONI_CONTINUI, NON_FINITO
	}

	public record Profilo(String id, String name, int x0, int z0, int x1, int z1, Map<Tratto, Double> traits, Map<String, Integer> measures, String historyIt,
						  String historyEn, String source) {
		public boolean contains(double x, double z) {
			return x >= x0 && x < x1 && z >= z0 && z < z1;
		}

		public double share(Tratto t) {
			return traits.getOrDefault(t, 0.0);
		}
	}

	public static final List<Profilo> PROFILI;

	static {
		List<Profilo> out = new ArrayList<>();
		try (var in = ProfiliQuartiere.class.getResourceAsStream(FILE)) {
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : root.getAsJsonArray("profili")) {
				JsonObject p = e.getAsJsonObject();
				var box = p.getAsJsonArray("box");
				Map<Tratto, Double> traits = new EnumMap<>(Tratto.class);
				for (var t : p.getAsJsonObject("tratti").entrySet()) {
					traits.put(Tratto.valueOf(t.getKey().toUpperCase(java.util.Locale.ROOT)), t.getValue().getAsDouble());
				}
				Map<String, Integer> measures = new java.util.HashMap<>();
				for (var m : p.getAsJsonObject("misure").entrySet()) {
					measures.put(m.getKey(), m.getValue().getAsInt());
				}
				out.add(new Profilo(p.get("id").getAsString(), p.get("nome").getAsString(), box.get(0).getAsInt(), box.get(1).getAsInt(), box.get(2).getAsInt(),
						box.get(3).getAsInt(), Map.copyOf(traits), Map.copyOf(measures), p.get("storia_it").getAsString(), p.get("storia_en").getAsString(),
						p.get("fonte").getAsString()));
			}
		} catch (Exception e) {
			throw new IllegalStateException(FILE, e);
		}
		PROFILI = List.copyOf(out);
	}

	private ProfiliQuartiere() {
	}

	/** The profile of the quarter a point is in, null where none has one. */
	public static Profilo at(double x, double z) {
		for (Profilo p : PROFILI) {
			if (p.contains(x, z)) {
				return p;
			}
		}
		return null;
	}

	/** The profile of the quarter a building stands in, by its middle. */
	public static Profilo of(Building b) {
		return at((b.shape().minX + b.shape().maxX) / 20.0, (b.shape().minZ + b.shape().maxZ) / 20.0);
	}

	/**
	 * Whether a lot waits for another storey: the top floor of bare bricks, the bars of the pillars on the terrace. One village house in nine; at Villa Rosina,
	 * grown a storey at a time, the share of its profile.
	 */
	public static boolean unfinished(Building b, int lot) {
		it.trapanimafia.world.city.CityEnums.Epoch epoch = b.lotEpoch(lot);
		if ((b.flags() & it.trapanimafia.world.city.CityEnums.FLAG_HISTORIC_CENTRE) != 0 || b.lotLevels(lot) < 2 || !Facades.grammar(b.kind())
				|| b.roof() != it.trapanimafia.world.city.CityEnums.RoofShape.FLAT) {
			return false;
		}
		boolean village = epoch == it.trapanimafia.world.city.CityEnums.Epoch.VILLAGE;
		return village && Math.floorMod(CityHash.mix(b.osmRef() * 131 + lot), 9) == 0
				|| (village || epoch == it.trapanimafia.world.city.CityEnums.Epoch.POSTWAR) && has(b, Tratto.NON_FINITO, 131L + lot);
	}

	/** Whether a building (a lot of it, a front, by the salt) has a trait of its quarter: its share of them, by the hash of the building. */
	public static boolean has(Building b, Tratto t, long salt) {
		Profilo p = of(b);
		return p != null && p.share(t) > 0 && Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(b.osmRef() * 977 + salt), 1000) < p.share(t) * 1000;
	}
}
