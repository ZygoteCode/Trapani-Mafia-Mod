package it.trapanimafia.quotidiano.sport;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The real pitches of the province, one by one (phase 32 [NC3-101]), as {@code campi.json} has them: what is played there, which way they lie, how large they are. Where the ground is not level, or a house stands on it, nobody plays: the mod
 * does not flatten anything. Both sides read them, so that a screen draws the same lines on which the server reckons. Server thread, and the one of the screen, each with its own.
 */
public final class Campi {
	/** One as the map has it. */
	public record Voce(String id, Sport sport, double x, double z, double ax, double az, double mezzo, double largo, boolean luce, String nome) {
	}

	private static final int CELLA = 256;
	/** How much higher the ground may be at one end than at the other. */
	private static final int DISLIVELLO = 1;

	private static List<Voce> tutti;
	private static Map<Long, List<Voce>> celle;
	/** Those that another part of the mod has put there: the net on the beach, the court of the bowls. */
	private static final Map<String, Voce> NOSTRI = new java.util.concurrent.ConcurrentHashMap<>();
	private static final Map<String, Optional<Campo>> GIUDICATI = new java.util.concurrent.ConcurrentHashMap<>();

	private Campi() {
	}

	/** All those of the map on which we know how to play. */
	public static synchronized List<Voce> tutti() {
		if (tutti == null) {
			List<Voce> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("campi").getAsJsonArray("campi")) {
				JsonObject o = e.getAsJsonObject();
				Sport s = Sport.di(o.get("sport").getAsString());
				if (s != null && o.get("pieno").getAsDouble() > 0.86) {
					out.add(new Voce(o.get("id").getAsString(), s, o.get("x").getAsDouble(), o.get("z").getAsDouble(), o.get("ax").getAsDouble(), o.get("az").getAsDouble(), o.get("mezzo").getAsDouble(), o.get("largo").getAsDouble(),
							o.has("luce"), o.has("nome") ? o.get("nome").getAsString() : ""));
				}
			}
			for (JsonElement e : Dati.leggi("campi_nostri").getAsJsonArray("campi")) { // those that are only of this town: the court of the bowls in a garden
				JsonObject o = e.getAsJsonObject();
				out.add(new Voce(o.get("id").getAsString(), Sport.di(o.get("sport").getAsString()), o.get("x").getAsDouble(), o.get("z").getAsDouble(), o.get("ax").getAsDouble(), o.get("az").getAsDouble(), o.get("mezzo").getAsDouble(),
						o.get("largo").getAsDouble(), o.has("luce"), o.get("nome").getAsString()));
			}
			Map<Long, List<Voce>> cells = new HashMap<>();
			for (Voce v : out) {
				cells.computeIfAbsent(cella((int) Math.floor(v.x), (int) Math.floor(v.z)), k -> new ArrayList<>()).add(v);
			}
			tutti = List.copyOf(out);
			celle = cells;
		}
		return tutti;
	}

	private static long cella(int x, int z) {
		return (long) Math.floorDiv(x, CELLA) << 32 | Math.floorDiv(z, CELLA) & 0xFFFFFFFFL;
	}

	/** One that is not on the map: said again as often as one likes. */
	public static void nostro(Voce v) {
		if (!v.equals(NOSTRI.put(v.id, v))) {
			GIUDICATI.remove(v.id);
		}
	}

	public static void toglie(String id) {
		NOSTRI.remove(id);
	}

	/** The net of a beach as a pitch: as large as the sand lets one play, whichever way the net goes. */
	public static Voce lido(it.trapanimafia.world.live.Lidi.Rete net) {
		return new Voce("lido/" + net.id(), Sport.BEACH, net.x(), net.z(), net.uz(), net.ux(), 6, 3.3, false, "");
	}

	/** Those near a point. */
	public static List<Voce> vicini(double x, double z, double reach) {
		tutti();
		List<Voce> out = new ArrayList<>();
		int r = (int) Math.ceil(reach / CELLA);
		for (int i = -r; i <= r; i++) {
			for (int j = -r; j <= r; j++) {
				for (Voce v : celle.getOrDefault(cella((int) Math.floor(x) + i * CELLA, (int) Math.floor(z) + j * CELLA), List.of())) {
					if (Math.hypot(v.x - x, v.z - z) < reach) {
						out.add(v);
					}
				}
			}
		}
		for (Voce v : NOSTRI.values()) {
			if (Math.hypot(v.x - x, v.z - z) < reach) {
				out.add(v);
			}
		}
		return out;
	}

	public static Voce di(String id) {
		Voce mine = NOSTRI.get(id);
		return mine != null ? mine : tutti().stream().filter(v -> v.id.equals(id)).findFirst().orElse(null);
	}

	/** The pitch as one plays on it: where the ground is, how far its lines are. Null when nobody can play there; {@code null} too, and asked again later, while the map of that place is not read. */
	public static Campo campo(Voce v) {
		Optional<Campo> known = GIUDICATI.get(v.id);
		if (known != null) {
			return known.orElse(null);
		}
		CityRepository.Loaded city = CityRepository.ready((int) Math.floor(v.x), (int) Math.floor(v.z));
		if (city == null) {
			return null;
		}
		Campo c = giudica(v, (x, z) -> casa(city, x, z), CityTerrain::standY);
		GIUDICATI.put(v.id, Optional.ofNullable(c));
		return c;
	}

	private static boolean casa(CityRepository.Loaded city, int x, int z) {
		for (int b : city.index().buildings(x, z, x, z)) {
			if (city.data().buildings().get(b).shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** Something that says yes or no of a column. */
	@FunctionalInterface
	interface Colonna {
		boolean ha(int x, int z);
	}

	/** Large enough, level, with nothing standing on it. Pure. */
	static Campo giudica(Voce v, Colonna built, java.util.function.IntBinaryOperator ground) {
		double[] lines = Disegno.misure(v.sport, v.mezzo, v.largo);
		if (lines == null) {
			return null;
		}
		Campo flat = new Campo(v.id, v.x, v.z, v.ax, v.az, lines[0], lines[1], 0);
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		Map<Integer, Integer> count = new HashMap<>();
		for (double u = -lines[0]; u <= lines[0] + 0.01; u += lines[0] / Math.ceil(lines[0] / 2)) {
			for (double w = -lines[1]; w <= lines[1] + 0.01; w += lines[1] / Math.ceil(lines[1] / 2)) {
				double[] at = flat.mondo(u, w);
				int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
				if (built.ha(x, z)) {
					return null;
				}
				int y = ground.applyAsInt(x, z);
				low = Math.min(low, y);
				high = Math.max(high, y);
				count.merge(y, 1, Integer::sum);
			}
		}
		if (high - low > DISLIVELLO) {
			return null;
		}
		int most = count.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
		return new Campo(v.id, v.x, v.z, v.ax, v.az, lines[0], lines[1], most);
	}

	static void clear() {
		GIUDICATI.clear();
		NOSTRI.clear();
	}
}
