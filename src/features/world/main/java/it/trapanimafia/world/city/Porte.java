package it.trapanimafia.world.city;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The doors of the data that opened on a yard nobody can come into (phase 14 [NC-9, NC-10]): every one of them has been walked to (AccessibilitaTest); where the same house gives on a street its door is there
 * now, and where it does not it is a room of the yard, with no door and nobody at home. Whoever already lived behind a door that has moved goes in by the new one.
 */
public final class Porte {
	private static Map<String, int[]> spostate;
	private static Map<Long, int[]> daPrima;
	private static Set<String> tolte;

	private Porte() {
	}

	private static synchronized void leggi() {
		if (spostate != null) {
			return;
		}
		Map<String, int[]> moved = new HashMap<>();
		Map<Long, int[]> from = new HashMap<>();
		Set<String> walled = new HashSet<>();
		try (InputStream in = Porte.class.getResourceAsStream("/data/trapani_mafia/city/porte.json")) {
			if (in != null) {
				JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				for (JsonElement e : all.getAsJsonArray("spostate")) {
					var v = e.getAsJsonArray();
					int[] to = {v.get(4).getAsInt(), v.get(5).getAsInt()};
					moved.put(v.get(0).getAsLong() + "/" + v.get(1).getAsInt(), to);
					from.put(chiave(v.get(2).getAsInt(), v.get(3).getAsInt()), to);
				}
				for (JsonElement e : all.getAsJsonArray("tolte")) {
					walled.addAll(java.util.List.of(e.getAsString().split(" "))); // ten to a line: building/lot
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		daPrima = from;
		tolte = walled;
		spostate = moved;
	}

	private static long chiave(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** A lot as it is today. */
	static CityFeatures.Lot oggi(long building, int number, CityFeatures.Lot l) {
		leggi();
		String key = building + "/" + number;
		int[] to = spostate.get(key);
		if (to == null && !tolte.contains(key)) {
			return l;
		}
		return new CityFeatures.Lot(l.seedXDm(), l.seedZDm(), to == null ? Integer.MIN_VALUE : to[0], to == null ? Integer.MIN_VALUE : to[1], l.street(), l.houseNumber(), l.levelsDelta(), l.style(), l.synthetic(), l.heightDm());
	}

	/** Where a door is that was at (x, z) when somebody's home was written down, or null when it has not moved. */
	public static int[] adesso(int x, int z) {
		leggi();
		return daPrima.get(chiave(x, z));
	}
}
