package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityTerrain;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The eight bodies that have young people of the civil service (phase 28 [FA-27, FA-28]), each with its desk in a square: all invented, with invented names; and what the call says, from {@code data/trapani_mafia/forze/servizio_civile.json}.
 * Pure.
 */
final class Enti {
	private static final int[][] AVANTI = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	/** One: where the middle of its desk is and which way who sits behind it looks (0 north, on clockwise), how many places it has and for how many months, what it has one do. */
	record Ente(int numero, String id, int x, int z, int way, int posti, int mesi, List<Incarico> incarichi) {
		/** A column by how far to the right of who sits there it is, and how far ahead. */
		int x(int right, int ahead) {
			return x - AVANTI[way][1] * right + AVANTI[way][0] * ahead;
		}

		int z(int right, int ahead) {
			return z + AVANTI[way][0] * right + AVANTI[way][1] * ahead;
		}

		int way(int turn) {
			return way + turn & 3;
		}

		int y() {
			return CityTerrain.standY(x, z);
		}

		/** How many weeks of the game it lasts: one for every three months. */
		int settimane() {
			return mesi / 3;
		}
	}

	/** A place tourists ask for. */
	record Meta(String id, int x, int z) {
	}

	/** The numbers of the call: the days of the year it opens, should close and closes, of the talks, of the list, of the start, of who comes in for who has given up; the ages, the allowance in cents, the hours. */
	record Bando(int apre, int chiude, int proroga, int colloquiDal, int colloquiAl, int lista, int inizio, int subentro, int[] eta, long assegno, int ore, int turno, int alGiorno, double dalle, double alle, int formazione, int giuste, boolean verificato) {
	}

	private static List<Ente> all;
	private static List<Meta> mete;
	private static Bando bando;

	private Enti() {
	}

	private static synchronized void leggi() {
		if (all != null) {
			return;
		}
		try (InputStream in = Enti.class.getResourceAsStream("/data/trapani_mafia/forze/servizio_civile.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<Ente> out = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("enti")) {
				JsonObject n = e.getAsJsonObject();
				JsonArray at = n.getAsJsonArray("banco");
				out.add(new Ente(out.size(), n.get("id").getAsString(), at.get(0).getAsInt(), at.get(1).getAsInt(), at.get(2).getAsInt(), n.get("posti").getAsInt(), n.get("mesi").getAsInt(),
						n.getAsJsonArray("incarichi").asList().stream().map(i -> Incarico.valueOf(i.getAsString())).toList()));
			}
			List<Meta> to = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("mete")) {
				JsonArray at = e.getAsJsonObject().getAsJsonArray("dove");
				to.add(new Meta(e.getAsJsonObject().get("id").getAsString(), at.get(0).getAsInt(), at.get(1).getAsInt()));
			}
			JsonArray talks = o.getAsJsonArray("colloqui"), ages = o.getAsJsonArray("eta");
			bando = new Bando(o.get("apre").getAsInt(), o.get("chiude").getAsInt(), o.get("proroga").getAsInt(), talks.get(0).getAsInt(), talks.get(1).getAsInt(), o.get("lista").getAsInt(), o.get("inizio").getAsInt(), o.get("subentro").getAsInt(),
					new int[] {ages.get(0).getAsInt(), ages.get(1).getAsInt()}, o.get("assegno").getAsLong(), o.get("ore").getAsInt(), o.get("turno").getAsInt(), o.get("turni_al_giorno").getAsInt(), o.get("dalle").getAsDouble(), o.get("alle").getAsDouble(),
					o.get("formazione_entro").getAsInt(), o.get("giuste").getAsInt(), o.get("verificato").getAsBoolean());
			mete = List.copyOf(to);
			all = List.copyOf(out);
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("servizio_civile.json", e);
		}
	}

	static List<Ente> tutti() {
		leggi();
		return all;
	}

	static List<Meta> mete() {
		leggi();
		return mete;
	}

	static Bando bando() {
		leggi();
		return bando;
	}

	static Ente di(int number) {
		return tutti().get(Math.clamp(number, 0, tutti().size() - 1));
	}

	/** The one that has something done. */
	static Ente di(Incarico what) {
		return tutti().stream().filter(e -> e.incarichi.contains(what)).findFirst().orElseThrow();
	}
}
