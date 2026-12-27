package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The things of the game that do not exist (phase 30 [DD-2]): three families made up for it, that are the classification of nothing real. Of each there is a name, how long it lasts on the screen, how long one falls afterwards, how much one
 * misses it, what it is wrapped in. There is no room here for anything else: a file with one word more is refused. Pure.
 */
final class Catalogo {
	enum Famiglia {
		CALMA, SVEGLIA, VISIONE;

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		static Famiglia di(String id) {
			return valueOf(id.toUpperCase(Locale.ROOT));
		}
	}

	/** What it is wrapped in: a tin box with nothing written on it, a paper bag, a folded handkerchief. */
	enum Involucro {
		LATTA, BUSTA, FAZZOLETTO;

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** {@code effetto} and {@code crollo} in seconds of who plays, {@code bisogno} out of a hundred. */
	record Sostanza(String id, String nome, Famiglia famiglia, int effetto, int crollo, int bisogno, Involucro involucro) {
		/** In ticks. */
		int dura() {
			return effetto * 20;
		}

		int cade() {
			return crollo * 20;
		}
	}

	/** The only words the file may have. */
	static final Set<String> CAMPI = Set.of("id", "nome", "famiglia", "effetto", "crollo", "bisogno", "involucro");
	private static Map<String, Sostanza> tutte;

	private Catalogo() {
	}

	/** All of them; none without the second file of the mod. */
	static synchronized List<Sostanza> tutte() {
		if (tutte == null) {
			JsonObject file = Dati.cerca("modulo/catalogo");
			tutte = file == null ? Map.of() : leggi(file);
		}
		return List.copyOf(tutte.values());
	}

	static Sostanza di(String id) {
		tutte();
		return tutte.get(id);
	}

	/** Reads a file, and refuses it when it says more than it may. */
	static Map<String, Sostanza> leggi(JsonObject file) {
		Map<String, Sostanza> out = new LinkedHashMap<>();
		for (JsonElement e : file.getAsJsonArray("sostanze")) {
			JsonObject o = e.getAsJsonObject();
			if (!o.keySet().equals(CAMPI)) {
				throw new IllegalArgumentException("the catalogue has no room for this: " + o.keySet());
			}
			Sostanza s = new Sostanza(o.get("id").getAsString(), o.get("nome").getAsString(), Famiglia.di(o.get("famiglia").getAsString()), o.get("effetto").getAsInt(), o.get("crollo").getAsInt(), o.get("bisogno").getAsInt(),
					Involucro.valueOf(o.get("involucro").getAsString().toUpperCase(Locale.ROOT)));
			if (s.crollo <= s.effetto || s.bisogno < 1 || s.bisogno > 100) {
				throw new IllegalArgumentException(s.id + ": one always falls for longer than one flies");
			}
			if (out.put(s.id, s) != null) {
				throw new IllegalArgumentException("twice: " + s.id);
			}
		}
		return out;
	}
}
