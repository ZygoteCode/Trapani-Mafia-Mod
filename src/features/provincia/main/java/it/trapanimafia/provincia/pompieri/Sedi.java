package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The stations of the fire brigade (phase 26 [VF-1, VF-32]): the headquarters in contrada Milo, Marsala and Castelvetrano, the boats of the harbour, the airport, where the map has them; Alcamo, Mazara, Pantelleria and
 * the volunteers of Salemi, that the map does not show, in a free yard of their town: where they really are is still to be verified. Beside each the board and a pumper that waits; {@code data/trapani_mafia/pompieri/sedi.json} is written by PompieriTest from the map. Pure.
 */
public final class Sedi {
	/**
	 * One of them.
	 *
	 * @param x  the building on the map, or the yard; {@code mappa} whether the map has it; {@code territorio} whether it goes to the towns: the airport and the boats have their own work; {@code mx, mz, yaw} where the pumper waits, {@code bx, bz, way} the board and where it looks
	 */
	public record Sede(String id, String comune, int x, int z, double mx, double mz, float yaw, int bx, int bz, int way, boolean mappa, boolean territorio) {
		public double km(double px, double pz) {
			return Math.hypot(px - x, pz - z) / 1000;
		}
	}

	private static List<Sede> fixed;
	/** The posts that are on duty in these days, besides the stations of always; and all of them together. Told by the server, day by day. */
	private static volatile List<Sede> all;

	private Sedi() {
	}

	/** Those of a file: the stations, or the yards where a post may be. */
	static List<Sede> leggi(String file) {
		List<Sede> out = new ArrayList<>();
		try (InputStream in = Sedi.class.getResourceAsStream("/data/trapani_mafia/pompieri/" + file)) {
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
				JsonArray v = e.getAsJsonArray();
				out.add(new Sede(v.get(0).getAsString(), v.get(1).getAsString(), v.get(2).getAsInt(), v.get(3).getAsInt(), v.get(4).getAsDouble(), v.get(5).getAsDouble(), v.get(6).getAsFloat(), v.get(7).getAsInt(),
						v.get(8).getAsInt(), v.get(9).getAsInt(), v.get(10).getAsBoolean(), v.get(11).getAsBoolean()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return List.copyOf(out);
	}

	/** The nine of always. */
	public static synchronized List<Sede> fisse() {
		if (fixed == null) {
			fixed = leggi("sedi.json");
		}
		return fixed;
	}

	/** Those that are on duty now: the stations, and the posts of the summer or of all the year ({@link Presidi}). */
	public static List<Sede> all() {
		List<Sede> now = all;
		return now == null ? fisse() : now;
	}

	/** With some posts besides. */
	static List<Sede> con(List<Sede> posts) {
		List<Sede> out = new ArrayList<>(fisse());
		out.addAll(posts);
		return List.copyOf(out);
	}

	/** Which posts are on duty from now on. */
	static void presidi(List<Sede> posts) {
		all = posts.isEmpty() ? null : con(posts);
	}

	public static Sede di(String id) {
		return fisse().stream().filter(s -> s.id().equals(id)).findFirst().orElseGet(() -> Presidi.tutti().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null));
	}

	/** The one that comes to a place: the nearest of those that go to the towns. Favignana waits for a boat, but in the game nobody waits that long. */
	public static Sede vicina(double x, double z) {
		return vicina(all(), x, z);
	}

	/** The one among some. */
	static Sede vicina(List<Sede> some, double x, double z) {
		Sede best = some.getFirst();
		for (Sede s : some) {
			best = s.territorio() && s.km(x, z) < best.km(x, z) ? s : best;
		}
		return best;
	}

	/** After how many minutes of the board they are there: a kilometre and a bit a minute with the siren on, and two to get off. */
	public static int minuti(double km) {
		return Math.max(3, (int) Math.round(2 + km * 1.25));
	}

	/** The towns a station goes to: those it is the nearest one to. */
	public static List<Comuni.Profilo> zona(Sede s) {
		List<Comuni.Profilo> out = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			int[] at = Piazze.centro(c.id());
			if (vicina(at[0], at[1]) == s) {
				out.add(c);
			}
		}
		return out;
	}
}
