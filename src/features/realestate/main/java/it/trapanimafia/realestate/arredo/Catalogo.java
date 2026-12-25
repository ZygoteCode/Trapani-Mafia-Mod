package it.trapanimafia.realestate.arredo;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The furniture one can order for a home (phase 21 [CI-12]), room by room, from {@code arredo/catalogo.json}; and whether it goes in. Pure. */
public final class Catalogo {
	/** Something in it: the block, what it costs in cents, the floor it takes in hundredths of a square metre. */
	public record Mobile(String id, String stanza, long cent, int posto) {
	}

	/** How much of a home is floor where something can stand, in hundredths: the rest is walls, doors, the way from a room to the other. */
	static final int ARREDABILE = 45;

	private static volatile Map<String, List<Mobile>> stanze;
	private static final Map<String, Mobile> PER_NOME = new java.util.concurrent.ConcurrentHashMap<>();

	private Catalogo() {
	}

	/** The rooms in their order, each with its furniture. */
	public static Map<String, List<Mobile>> stanze() {
		Map<String, List<Mobile>> known = stanze;
		if (known != null) {
			return known;
		}
		try (var in = new InputStreamReader(Catalogo.class.getResourceAsStream("/data/trapani_mafia/arredo/catalogo.json"), StandardCharsets.UTF_8)) {
			Map<String, List<Mobile>> out = new LinkedHashMap<>();
			for (var room : JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("stanze").entrySet()) {
				List<Mobile> all = new ArrayList<>();
				for (JsonElement e : room.getValue().getAsJsonArray()) {
					JsonObject o = e.getAsJsonObject();
					List<String> names = new ArrayList<>();
					o.getAsJsonArray("tinte").forEach(c -> names.add(o.get("pezzo").getAsString() + "_" + c.getAsString()));
					for (String name : names.isEmpty() ? List.of(o.get("pezzo").getAsString()) : names) {
						Mobile m = new Mobile(name, room.getKey(), o.get("cent").getAsLong(), o.get("posto").getAsInt());
						all.add(m);
						PER_NOME.put(name, m);
					}
				}
				out.put(room.getKey(), List.copyOf(all));
			}
			return stanze = java.util.Collections.unmodifiableMap(out);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Mobile di(String id) {
		stanze();
		return PER_NOME.get(id);
	}

	public static long costa(List<String> all) {
		return all.stream().mapToLong(id -> di(id).cent).sum();
	}

	/** The floor a list of things takes, in hundredths of a square metre. */
	public static int posto(List<String> all) {
		return all.stream().mapToInt(id -> di(id).posto).sum();
	}

	/** How much floor of a home of so many metres is still free, in hundredths of a square metre, with what has been brought already. */
	public static int libero(int metres, int taken) {
		return metres * ARREDABILE - taken;
	}
}
