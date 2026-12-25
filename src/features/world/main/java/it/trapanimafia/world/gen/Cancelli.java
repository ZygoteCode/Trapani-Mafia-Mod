package it.trapanimafia.world.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The gates of the walls and of the fences, the bars of the car parks and the entrances of the buildings that are on the map (phase 14 [NC-9, NC-10]). The gates open the wall they stand in, three blocks
 * wide, with their pillars and their leaves; the entrances get a door of their own, beside the one every house has: nobody's home moves.
 */
public final class Cancelli {
	/** Half the opening of a gate, and how far from its middle its pillars are, in blocks. */
	static final double VARCO = 1.6, PILASTRI = 2.7;
	private static final int CELLA = 32;

	/** A point of the map. */
	public record Punto(double x, double z, String tipo) {
	}

	private static Map<Long, List<Punto>> cancelli, ingressi;

	private Cancelli() {
	}

	private static synchronized void leggi() {
		if (cancelli != null) {
			return;
		}
		Map<Long, List<Punto>> gates = new HashMap<>(), doors = new HashMap<>();
		try (InputStream in = Cancelli.class.getResourceAsStream("/data/trapani_mafia/city/cancelli.json")) {
			JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (String kind : new String[] {"cancelli", "ingressi"}) {
				for (JsonElement e : all.getAsJsonArray(kind)) {
					JsonArray v = e.getAsJsonArray();
					Punto p = new Punto(v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsString());
					(kind.equals("cancelli") ? gates : doors).computeIfAbsent(cella((int) Math.floor(p.x), (int) Math.floor(p.z)), k -> new ArrayList<>()).add(p);
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		ingressi = doors;
		cancelli = gates;
	}

	private static long cella(int x, int z) {
		return (long) Math.floorDiv(x, CELLA) << 32 | Math.floorDiv(z, CELLA) & 0xFFFFFFFFL;
	}

	private static List<Punto> intorno(Map<Long, List<Punto>> all, int x, int z, int far) {
		List<Punto> out = List.of();
		for (int cx = Math.floorDiv(x - far, CELLA); cx <= Math.floorDiv(x + far, CELLA); cx++) {
			for (int cz = Math.floorDiv(z - far, CELLA); cz <= Math.floorDiv(z + far, CELLA); cz++) {
				List<Punto> here = all.get((long) cx << 32 | cz & 0xFFFFFFFFL);
				if (here != null) {
					out = out.isEmpty() ? new ArrayList<>() : out;
					out.addAll(here);
				}
			}
		}
		return out;
	}

	/** The gate nearest to a column within {@link #PILASTRI}, or null. */
	static Punto cancello(int x, int z) {
		leggi();
		Punto best = null;
		double least = PILASTRI;
		for (Punto p : intorno(cancelli, x, z, 4)) {
			double d = Math.hypot(p.x - x - 0.5, p.z - z - 0.5);
			if (p.tipo.equals("cancello") && d <= least) {
				least = d;
				best = p;
			}
		}
		return best;
	}

	/** The bars of the car parks within so many blocks of a rectangle. */
	static List<Punto> sbarre(int x0, int z0, int x1, int z1) {
		leggi();
		List<Punto> out = new ArrayList<>();
		for (Punto p : intorno(cancelli, (x0 + x1) / 2, (z0 + z1) / 2, Math.max(x1 - x0, z1 - z0) / 2 + 1)) {
			if (p.tipo.equals("sbarra") && p.x >= x0 && p.x < x1 + 1 && p.z >= z0 && p.z < z1 + 1) {
				out.add(p);
			}
		}
		return out;
	}

	/** Whether an entrance of the map is in the wall cell (x, z), or before it. */
	static boolean ingresso(int x, int z, Fronts.Side side) {
		leggi();
		for (Punto p : intorno(ingressi, x, z, 3)) {
			double along = side.alongX() ? p.x - x - 0.5 : p.z - z - 0.5, across = side.alongX() ? (p.z - z - 0.5) * side.dz : (p.x - x - 0.5) * side.dx;
			if (Math.abs(along) <= 0.5 && across > -1.6 && across < 2.1) {
				return true;
			}
		}
		return false;
	}

	/** The gates of walls and fences within so many blocks of a point, the nearest first. */
	public static List<Punto> vicini(int x, int z, int far) {
		leggi();
		return intorno(cancelli, x, z, far).stream().filter(p -> p.tipo.equals("cancello") && Math.hypot(p.x - x, p.z - z) <= far)
				.sorted(java.util.Comparator.comparingDouble(p -> Math.hypot(p.x - x, p.z - z))).toList();
	}

	/** All the gates, for the tests. */
	static List<Punto> tutti() {
		leggi();
		return cancelli.values().stream().flatMap(List::stream).toList();
	}

	static List<Punto> porte() {
		leggi();
		return ingressi.values().stream().flatMap(List::stream).toList();
	}
}
