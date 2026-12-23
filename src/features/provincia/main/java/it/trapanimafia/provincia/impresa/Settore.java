package it.trapanimafia.provincia.impresa;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What an enterprise lives on (phase 25 [IT-42 to IT-47]): the preserves everywhere, and in some towns the salt, the coral, the fish, the marble, the boats. What goes in, what comes out, how it is asked for month
 * by month; from {@code impresa/regole.json}. The coral is only the kind that comes with its papers, and paste. Pure.
 */
public enum Settore {
	CONSERVE, SALE, CORALLO, PESCE, MARMO, BARCHE;

	/** The most a workshop holds of what it works: so many lots. */
	private static final int LOTTI = 4;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Settore di(String id) {
		for (Settore s : values()) {
			if (s.id().equals(id)) {
				return s;
			}
		}
		return null;
	}

	private JsonObject dati() {
		return Forma.Dati.TUTTI.getAsJsonObject("settori").getAsJsonObject(id());
	}

	private double mio(String name) {
		return dati().getAsJsonObject(name).get("valore").getAsDouble();
	}

	/** In cents: a unit of what goes in, a piece of what comes out, the rent of a day, what it takes to open. */
	public long materia() {
		return Math.round(mio("materia") * 100);
	}

	public long prezzo() {
		return Math.round(mio("prezzo") * 100);
	}

	public long affitto() {
		return Math.round(mio("affitto") * 100);
	}

	public long apertura() {
		return Math.round(mio("apertura") * 100);
	}

	/** How many units one works in a day, how many make a piece, how many are bought at a time, how many can be kept. */
	public int aPersona() {
		return (int) mio("a_persona");
	}

	public int perPezzo() {
		return (int) mio("per_pezzo");
	}

	public int lotto() {
		return (int) mio("lotto");
	}

	public int magazzino() {
		return LOTTI * lotto();
	}

	/** How much of what is in store goes bad in a night, of a hundred. */
	public int scarto() {
		return (int) mio("scarto_percento");
	}

	public double domanda(int month) {
		return mio("domanda") * dati().getAsJsonObject("stagione").getAsJsonArray("valore").get(month - 1).getAsDouble();
	}

	/** Those that can be opened in a town. */
	public static List<Settore> del(String town) {
		List<Settore> out = new ArrayList<>();
		for (Settore s : values()) {
			var where = s.dati().getAsJsonArray("comuni");
			boolean here = where.isEmpty();
			for (var one : where) {
				here |= one.getAsString().equals(town);
			}
			if (here) {
				out.add(s);
			}
		}
		return out;
	}
}
