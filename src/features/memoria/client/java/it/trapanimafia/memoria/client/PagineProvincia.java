package it.trapanimafia.memoria.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The pages of the comuni of the province of Trapani (phase 12), one each, as the studies tell them: history, landscape, work, food, feasts, the words of the
 * place, its people, how to get there, «Lo sapevi?», and the documented history of the mafia and of the response to it, always after everything else and always
 * with the response. From the files assets/trapani_mafia/memoria/provincia_*.json. The «Provincia» app of the province feature shows them after what happens today.
 */
public final class PagineProvincia {
	public static final List<String> FILES = List.of("memoria/provincia_ae.json", "memoria/provincia_so.json", "memoria/provincia_eb.json");
	public static final List<String> SECTIONS = List.of("storia", "paesaggio", "lavoro", "cibo", "feste", "dialetto", "persone", "trasporti", "lo_sapevi", "mafia_antimafia");

	/** A comune: its names, its area, how many live there, how one goes, its hamlets, its pages in Italian and English, its sources. */
	public record Comune(String id, String name, String nameScn, String area, String inhabitants, String travel, int minutes, List<String> frazioni,
						 Map<String, String[]> sections, List<MemoriaClient.Source> sources) {
		public String text(String section, boolean english) {
			String[] t = sections.get(section);
			return t == null ? "" : english && !t[1].isEmpty() ? t[1] : t[0];
		}
	}

	private static List<Comune> all;

	private PagineProvincia() {
	}

	/** Every comune of the province, read once. */
	public static synchronized List<Comune> all() {
		if (all == null) {
			List<Comune> out = new ArrayList<>();
			for (String file : FILES) {
				try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(TrapaniIds.id(file))) {
					JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
					for (JsonElement e : o.getAsJsonArray("comuni")) {
						out.add(read(e.getAsJsonObject()));
					}
				} catch (Exception e) {
					TrapaniMafiaMod.LOGGER.warn("Provincia: {} non leggibile", file, e);
				}
			}
			all = List.copyOf(out);
		}
		return all;
	}

	/** One comune by its id, or null. */
	public static Comune of(String id) {
		for (Comune c : all()) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}

	static Comune read(JsonObject x) {
		Map<String, String[]> sections = new LinkedHashMap<>();
		JsonObject s = x.getAsJsonObject("sections");
		for (String k : SECTIONS) {
			if (s != null && s.has(k)) {
				JsonObject t = s.getAsJsonObject(k);
				sections.put(k, new String[] {t.has("it") ? t.get("it").getAsString() : "", t.has("en") ? t.get("en").getAsString() : ""});
			}
		}
		List<String> frazioni = new ArrayList<>();
		if (x.has("frazioni")) {
			x.getAsJsonArray("frazioni").forEach(f -> frazioni.add(f.getAsString()));
		}
		List<MemoriaClient.Source> sources = new ArrayList<>();
		if (x.has("sources")) {
			for (JsonElement e : x.getAsJsonArray("sources")) {
				sources.add(new MemoriaClient.Source(e.getAsJsonObject().get("title").getAsString(), e.getAsJsonObject().get("url").getAsString()));
			}
		}
		return new Comune(x.get("id").getAsString(), x.get("name").getAsString(), x.has("name_scn") ? x.get("name_scn").getAsString() : x.get("name").getAsString(),
				x.get("area").getAsString(), x.has("inhabitants") ? x.get("inhabitants").getAsString() : "", x.has("travel") ? x.get("travel").getAsString() : "bus",
				x.has("minutes") ? x.get("minutes").getAsInt() : 0, List.copyOf(frazioni), Map.copyOf(sections), List.copyOf(sources));
	}
}
