package it.trapanimafia.core.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The twenty-five comuni of the Libero Consorzio of Trapani (phase 20 [PV-1]), read from {@code data/trapani_mafia/comuni/<id>.json} (tools/gen_comuni.py): every
 * feature that has to do with a town of the province reads its profile from here. Pure: no registry, no game.
 */
public final class Comuni {
	/** The real problems a town may have, each from 0, none, to 3, heavy: the weights are choices of the game. */
	public enum Problema {
		ACQUA, INCENDI, STRADE, SPOPOLAMENTO, TURISMO
	}

	/** The patron saint: the day of its feast and the day of the cycle of the game it falls on. */
	public record Patrono(String nome, int giorno, int mese, int ciclo, String nota) {
	}

	/**
	 * A comune.
	 *
	 * @param taglia  how large an area there will be to walk in: "citta" for Trapani, then A, B, C
	 * @param zona    the part of the province: citta, costa_nord, golfo, belice, mazarese, marsalese, isole
	 * @param stile   what it looks like (phase 20 [PV-4])
	 * @param filiere its trades
	 * @param mezzo   how one goes from Trapani (bus, train, ferry, hydrofoil, cableway; empty for Trapani itself), and in how many minutes
	 */
	public record Profilo(String id, String nome, String istat, String abitante, String abitantiNome, int abitanti, double kmq, int quota, String taglia, String zona, boolean costa, boolean isola, Patrono patrono, String stile,
						  List<String> filiere, Map<Problema, Integer> problemi, String mezzo, int minuti, List<String> fonti) {
		public int problema(Problema p) {
			return problemi.getOrDefault(p, 0);
		}

		/** The members of its council: the brackets of the regional law cut by a fifth (L.R. 11/2015 on L.R. 16/1963); the highest has a source, the others are to be verified. */
		public int consiglieri() {
			return abitanti <= 3_000 ? 10 : abitanti <= 10_000 ? 12 : abitanti <= 30_000 ? 16 : 24;
		}
	}

	public static final List<String> IDS = List.of("trapani", "erice", "valderice", "paceco", "misiliscemi", "custonaci", "buseto_palizzolo", "san_vito_lo_capo", "favignana", "marsala", "petrosino", "mazara_del_vallo",
			"campobello_di_mazara", "castelvetrano", "pantelleria", "alcamo", "castellammare_del_golfo", "calatafimi_segesta", "vita", "salemi", "gibellina", "santa_ninfa", "partanna", "poggioreale", "salaparuta");
	private static volatile Map<String, Profilo> all;

	private Comuni() {
	}

	/** Every comune, in the order of the studies, Trapani first. */
	public static List<Profilo> all() {
		return List.copyOf(map().values());
	}

	public static Profilo of(String id) {
		return map().get(id);
	}

	public static Profilo byIstat(String istat) {
		for (Profilo p : map().values()) {
			if (p.istat().equals(istat)) {
				return p;
			}
		}
		return null;
	}

	/** The comune a point of the province is in, by its real borders; null at sea or beyond them. In blocks of the city. */
	public static Profilo at(double x, double z) {
		String istat = Mappa.get().comuneAt(x, z);
		return istat == null ? null : byIstat(istat);
	}

	private static Map<String, Profilo> map() {
		Map<String, Profilo> m = all;
		if (m == null) {
			synchronized (Comuni.class) {
				m = all;
				if (m == null) {
					m = new LinkedHashMap<>();
					for (String id : IDS) {
						m.put(id, read(id));
					}
					all = m;
				}
			}
		}
		return m;
	}

	public static JsonObject json(String name) {
		try (InputStream in = Comuni.class.getResourceAsStream("/data/trapani_mafia/comuni/" + name + ".json")) {
			if (in == null) {
				throw new IllegalStateException("missing data: comuni/" + name + ".json");
			}
			try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(r).getAsJsonObject();
			}
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: comuni/" + name + ".json", e);
		}
	}

	private static List<String> strings(JsonArray a) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : a) {
			out.add(e.getAsString());
		}
		return List.copyOf(out);
	}

	private static Profilo read(String id) {
		JsonObject o = json(id), s = o.getAsJsonObject("patrono"), w = o.getAsJsonObject("problemi"), v = o.getAsJsonObject("viaggio");
		Map<Problema, Integer> problems = new java.util.EnumMap<>(Problema.class);
		for (Problema p : Problema.values()) {
			problems.put(p, w.get(p.name().toLowerCase(java.util.Locale.ROOT)).getAsInt());
		}
		List<String> people = strings(o.getAsJsonArray("abitante"));
		return new Profilo(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("istat").getAsString(), people.getFirst(), people.getLast(), o.get("abitanti").getAsInt(), o.get("kmq").getAsDouble(),
				o.get("quota").getAsInt(), o.get("taglia").getAsString(), o.get("zona").getAsString(), o.get("costa").getAsBoolean(), o.get("isola").getAsBoolean(),
				new Patrono(s.get("nome").getAsString(), s.get("giorno").getAsInt(), s.get("mese").getAsInt(), s.get("ciclo").getAsInt(), s.has("nota") ? s.get("nota").getAsString() : ""),
				o.get("stile").getAsString(), strings(o.getAsJsonArray("filiere")), java.util.Collections.unmodifiableMap(problems), v.get("mezzo").getAsString(), v.get("minuti").getAsInt(), strings(o.getAsJsonArray("fonti")));
	}
}
